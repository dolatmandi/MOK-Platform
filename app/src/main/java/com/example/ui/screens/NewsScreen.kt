package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ContactSettings
import com.example.data.model.NewsCategory
import com.example.data.model.NewsComment
import com.example.data.model.NewsPost
import com.example.data.model.PortalAuthSession
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.UrlUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewsScreen(
    newsPosts: List<NewsPost>,
    comments: List<NewsComment>,
    likedNewsIds: Set<String>,
    bookmarkedNewsIds: Set<String>,
    session: PortalAuthSession,
    isEditor: Boolean,
    contactSettings: ContactSettings,
    onToggleLike: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onAddComment: (newsId: String, body: String) -> Unit,
    onRequireAuth: () -> Unit,
    onOpenInAppUrl: (title: String, url: String) -> Unit,
    onOpenAdminNews: () -> Unit,
    onOpenContact: () -> Unit,
    onSaveNewsPost: ((NewsPost) -> Unit)? = null,
    onDeleteNewsPost: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    var visibleLimit by rememberSaveable { mutableIntStateOf(10) }
    var activeCommentNewsId by remember { mutableStateOf<String?>(null) }
    var showNewsEditDialog by remember { mutableStateOf(false) }
    var editingNewsPost by remember { mutableStateOf<NewsPost?>(null) }
    var deletingNewsPost by remember { mutableStateOf<NewsPost?>(null) }

    val canManageNews = isEditor && (session.hasPermission("NEWS") || session.hasPermission("CMS"))
    val visiblePosts = remember(newsPosts.toList(), visibleLimit) {
        newsPosts.take(visibleLimit)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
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
                    .testTag("news_feed_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    BetmoSectionHeroCard(
                        accentColor = ClassicalNavy,
                        backgroundImageRes = R.drawable.img_btmo_lobby
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BetmoAccentBadge(text = "اخبار و اطلاعیه‌های رسمی", accentColor = ClassicalNavy)
                            if (canManageNews) {
                                TextButton(
                                    onClick = {
                                        if (onSaveNewsPost != null) {
                                            editingNewsPost = null
                                            showNewsEditDialog = true
                                        } else {
                                            onOpenAdminNews()
                                        }
                                    },
                                    modifier = Modifier.testTag("news_admin_add_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (onSaveNewsPost != null) "افزودن خبر" else "مدیریت اخبار",
                                        color = GoldLight,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                        Text(
                            text = com.example.ui.cms.mokCmsText("news.hub.title", "اخبار جامعه موسیقی کرمانشاه"),
                            style = MaterialTheme.typography.headlineSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.testTag("news_screen_title")
                        )
                        Text(
                            text = com.example.ui.cms.mokCmsText(
                                "news.hub.subtitle",
                                "تازه‌ترین اطلاعیه‌ها، فراخوان‌های اجرا، رویدادهای آموزشی، گزارش‌های تصویری و ویدئوهای تشکل‌های موسیقی."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmWhite.copy(alpha = 0.92f)
                        )
                    }
                }

                if (visiblePosts.isEmpty()) {
                    item {
                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("news_empty_state")
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Newspaper,
                                    contentDescription = null,
                                    tint = DeepGold,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "هنوز خبری منتشر نشده است.",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                Text(
                                    text = "با انتشار اطلاعیه‌ها و گزارش‌های جدید توسط تشکل‌ها و روابط عمومی MOK، اخبار این بخش به‌صورت خودکار به‌روزرسانی می‌شود.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(visiblePosts, key = { it.id }) { post ->
                        val isLiked = post.id in likedNewsIds
                        val isSaved = post.id in bookmarkedNewsIds
                        val postCommentsCount = maxOf(
                            post.commentsCount,
                            comments.count { it.newsId == post.id }
                        )
                        val categoryObj = NewsCategory.fromKey(post.category)
                        val downloadableUrl = post.downloadUrl.ifBlank { post.imageUrl }

                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("news_card_${post.id}"),
                            shape = RoundedCornerShape(20.dp),
                            cardId = if (post.pinned) "news_featured_card" else "news_card_${post.id}",
                            borderStroke = BorderStroke(
                                width = if (post.pinned) 1.4.dp else 1.dp,
                                color = if (post.pinned) GoldAccent else GoldHairline
                            )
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
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = ClassicalNavy.copy(alpha = 0.10f)
                                        ) {
                                            Text(
                                                text = categoryObj.titleFa,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ClassicalNavy,
                                                fontWeight = FontWeight.Normal,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        if (post.pinned) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = GoldLight.copy(alpha = 0.55f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Default.PushPin, contentDescription = null, tint = DarkBrown, modifier = Modifier.size(14.dp))
                                                    Text("برگزیده", style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = post.publishedAtText.ifBlank { "MOK" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }

                                if (post.imageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = post.imageUrl,
                                        contentDescription = post.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                } else {
                                    val fallbackCoverRes = when (categoryObj) {
                                        NewsCategory.EVENTS, NewsCategory.PERFORMANCES -> R.drawable.img_venue_hall_stage
                                        NewsCategory.EDUCATION -> R.drawable.img_workshop_studio_1796895864516
                                        else -> R.drawable.img_rehearsal_ensemble_1796895866399
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(112.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    ) {
                                        Image(
                                            painter = painterResource(id = fallbackCoverRes),
                                            contentDescription = post.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            Color.Transparent,
                                                            MokMidnight.copy(alpha = 0.68f)
                                                        )
                                                    )
                                                )
                                        )
                                    }
                                }

                                Text(
                                    text = post.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )

                                if (post.summary.isNotBlank()) {
                                    Text(
                                        text = post.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                }

                                if (post.body.isNotBlank() && post.body != post.summary) {
                                    Text(
                                        text = post.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }

                                Text(
                                    text = "منتشرکننده: ${post.publisherName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepGold,
                                    fontWeight = FontWeight.Normal
                                )

                                if (post.videoUrl.isNotBlank() || post.externalLink.isNotBlank()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (post.videoUrl.isNotBlank()) {
                                            Button(
                                                onClick = { onOpenInAppUrl(post.title, UrlUtils.toAparatEmbedUrl(post.videoUrl)) },
                                                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                                                modifier = Modifier.height(44.dp)
                                            ) {
                                                Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("پخش ویدئو")
                                            }
                                        }
                                        if (post.externalLink.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = { onOpenInAppUrl(post.title, post.externalLink) },
                                                border = BorderStroke(1.dp, DeepGold),
                                                modifier = Modifier.height(44.dp)
                                            ) {
                                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("مشاهده لینک خبر", color = TextPrimary)
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = GoldHairline)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onToggleLike(post.id) },
                                            modifier = Modifier.testTag("news_like_btn_${post.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                contentDescription = "پسندیدن خبر",
                                                tint = if (isLiked) ErrorRed else DarkBrown
                                            )
                                        }
                                        Text(
                                            text = "${post.likesCount}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            modifier = Modifier.testTag("news_like_count_${post.id}")
                                        )

                                        Spacer(Modifier.width(6.dp))

                                        IconButton(
                                            onClick = { activeCommentNewsId = post.id },
                                            modifier = Modifier.testTag("news_comment_btn_${post.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ChatBubbleOutline,
                                                contentDescription = "دیدگاه‌ها",
                                                tint = DarkBrown
                                            )
                                        }
                                        Text(
                                            text = "$postCommentsCount",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onToggleBookmark(post.id) },
                                            modifier = Modifier.testTag("news_bookmark_btn_${post.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                contentDescription = "نشان کردن خبر",
                                                tint = if (isSaved) DeepGold else DarkBrown
                                            )
                                        }
                                        if (UrlUtils.isSafeWebUrl(downloadableUrl)) {
                                            IconButton(
                                                onClick = { UrlUtils.downloadMediaUrl(context, downloadableUrl, post.title) },
                                                modifier = Modifier.testTag("news_download_btn_${post.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Download,
                                                    contentDescription = "دانلود فایل",
                                                    tint = DarkBrown
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                UrlUtils.shareContent(
                                                    context = context,
                                                    title = post.title,
                                                    description = buildString {
                                                        append(post.summary.ifBlank { post.body })
                                                        if (post.externalLink.isNotBlank()) {
                                                            append("\n")
                                                            append(post.externalLink)
                                                        }
                                                    }
                                                )
                                            },
                                            modifier = Modifier.testTag("news_share_btn_${post.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = "اشتراک‌گذاری خبر",
                                                tint = DarkBrown
                                            )
                                        }
                                    }
                                }

                                if (canManageNews && (onSaveNewsPost != null || onDeleteNewsPost != null)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (onSaveNewsPost != null) {
                                            TextButton(
                                                onClick = {
                                                    editingNewsPost = post
                                                    showNewsEditDialog = true
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("news_admin_edit_${post.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "ویرایش خبر",
                                                    tint = DeepGold,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("ویرایش", color = TextPrimary, fontWeight = FontWeight.Normal)
                                            }
                                        }
                                        if (onDeleteNewsPost != null) {
                                            TextButton(
                                                onClick = { deletingNewsPost = post },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("news_admin_delete_${post.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "حذف خبر",
                                                    tint = ErrorRed,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("حذف", color = ErrorRed, fontWeight = FontWeight.Normal)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (newsPosts.size > visiblePosts.size) {
                        item {
                            OutlinedButton(
                                onClick = { visibleLimit += 6 },
                                border = BorderStroke(1.2.dp, DeepGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("news_load_more_btn")
                            ) {
                                Text(
                                    text = "نمایش بیشتر (${newsPosts.size - visiblePosts.size} خبر دیگر)",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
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
    }

    val activePost = activeCommentNewsId?.let { id -> newsPosts.firstOrNull { it.id == id } }
    if (activePost != null) {
        val postComments = comments.filter { it.newsId == activePost.id }
        var draftComment by remember(activePost.id) { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { activeCommentNewsId = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = WarmWhite
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("news_comments_sheet"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "دیدگاه‌ها درباره: ${activePost.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (postComments.isEmpty()) {
                        Text(
                            text = "هنوز دیدگاهی ثبت نشده است. اولین نفر باشید!",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    } else {
                        postComments.take(20).forEach { c ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CreamBg,
                                border = BorderStroke(1.dp, GoldHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(c.userName, style = MaterialTheme.typography.labelMedium, color = DeepGold, fontWeight = FontWeight.Normal)
                                        Text(c.createdAtText, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                    Text(c.body, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = GoldHairline)

                    if (session.authenticated) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = draftComment,
                                onValueChange = { draftComment = it },
                                placeholder = { Text("دیدگاه خود را بنویسید...") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("news_comment_input"),
                                maxLines = 3
                            )
                            Button(
                                onClick = {
                                    val body = draftComment.trim()
                                    if (body.isNotEmpty()) {
                                        onAddComment(activePost.id, body)
                                        draftComment = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("news_comment_submit_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "ارسال دیدگاه")
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                activeCommentNewsId = null
                                onRequireAuth()
                            },
                            border = BorderStroke(1.dp, DeepGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("news_comment_auth_btn")
                        ) {
                            Text("برای ثبت دیدگاه وارد حساب کاربری شوید", color = TextPrimary, fontWeight = FontWeight.Normal)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (showNewsEditDialog && canManageNews && onSaveNewsPost != null) {
        NewsPostEditDialog(
            initial = editingNewsPost,
            onDismiss = {
                showNewsEditDialog = false
                editingNewsPost = null
            },
            onSave = { saved ->
                onSaveNewsPost(saved)
                showNewsEditDialog = false
                editingNewsPost = null
            }
        )
    }

    val deleteTarget = deletingNewsPost
    if (deleteTarget != null && canManageNews && onDeleteNewsPost != null) {
        AlertDialog(
            onDismissRequest = { deletingNewsPost = null },
            containerColor = WarmWhite,
            title = { Text("حذف خبر", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = { Text("آیا از حذف خبر «${deleteTarget.title}» اطمینان دارید؟", color = TextPrimary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteNewsPost(deleteTarget.id)
                        deletingNewsPost = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = WarmWhite)
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingNewsPost = null }) {
                    Text("انصراف", color = TextPrimary)
                }
            }
        )
    }
}
