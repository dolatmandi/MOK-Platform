package com.example.ui.components.social

import com.example.ui.cms.MokText

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.WarmWhite

/**
 * Instagram-style multi-image carousel using Foundation HorizontalPager.
 * - Hides page counter & indicator dots completely when imageUrls.size <= 1.
 * - Natural RTL swipe direction, smooth fling, memory-safe Coil loading, ContentScale.Crop.
 * - Supports double-tap like burst and tap-to-open fullscreen viewer while preserving feed scroll.
 */
@Composable
fun AlbumCarousel(
    imageUrls: List<String>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 4f / 3f,
    cornerRadius: Dp = 14.dp,
    enableFullscreenOnTap: Boolean = true,
    onDoubleTapLike: (() -> Unit)? = null,
    testTagPrefix: String = "album_carousel"
) {
    val cleanUrls = remember(imageUrls) { imageUrls.map { it.trim() }.filter { it.isNotBlank() }.distinct() }
    if (cleanUrls.isEmpty()) return

    var viewerOpen by remember { mutableStateOf(false) }
    var viewerStartPage by remember { mutableIntStateOf(0) }
    val isMulti = cleanUrls.size > 1
    val context = LocalContext.current

    if (!isMulti) {
        val singleUrl = cleanUrls.first()
        Box(
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(RoundedCornerShape(cornerRadius))
                .background(MokMidnight)
                .testTag("${testTagPrefix}_single")
        ) {
            val imageContent: @Composable () -> Unit = {
                AsyncImage(
                    model = remember(singleUrl) {
                        ImageRequest.Builder(context)
                            .data(singleUrl)
                            .crossfade(true)
                            .build()
                    },
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (onDoubleTapLike != null || enableFullscreenOnTap) {
                DoubleTapLikeSurface(
                    onDoubleTapLike = { onDoubleTapLike?.invoke() },
                    onSingleTap = if (enableFullscreenOnTap) ({
                        viewerStartPage = 0
                        viewerOpen = true
                    }) else null,
                    modifier = Modifier.fillMaxSize(),
                    content = imageContent
                )
            } else {
                imageContent()
            }
        }
    } else {
        val pagerState = rememberPagerState(initialPage = 0, pageCount = { cleanUrls.size })
        Box(
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(RoundedCornerShape(cornerRadius))
                .background(MokMidnight)
                .testTag(testTagPrefix)
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val url = cleanUrls[page]
                DoubleTapLikeSurface(
                    onDoubleTapLike = { onDoubleTapLike?.invoke() },
                    onSingleTap = if (enableFullscreenOnTap) ({
                        viewerStartPage = page
                        viewerOpen = true
                    }) else null,
                    modifier = Modifier.fillMaxSize()
                ) {
                    AsyncImage(
                        model = remember(url) {
                            ImageRequest.Builder(context)
                                .data(url)
                                .crossfade(true)
                                .build()
                        },
                        contentDescription = "$contentDescription — تصویر ${toPersianDigits((page + 1).toString())}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Corner Persian counter badge (e.g. ۱/۴)
            Surface(
                color = Color.Black.copy(alpha = 0.62f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .testTag("${testTagPrefix}_counter")
            ) {
                MokText(
                    text = "${toPersianDigits((pagerState.currentPage + 1).toString())}/${toPersianDigits(cleanUrls.size.toString())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmWhite,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            // Bottom subtle pagination dots
            AlbumPageIndicator(
                pageCount = cleanUrls.size,
                currentPage = pagerState.currentPage,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            )
        }
    }

    if (viewerOpen) {
        AlbumFullscreenViewerDialog(
            imageUrls = cleanUrls,
            initialPage = viewerStartPage.coerceIn(0, cleanUrls.lastIndex),
            title = contentDescription,
            onDismiss = { viewerOpen = false }
        )
    }
}

@Composable
fun AlbumPageIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier
) {
    if (pageCount <= 1) return
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.34f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val selected = index == currentPage
            Box(
                modifier = Modifier
                    .size(if (selected) 7.dp else 5.dp)
                    .clip(CircleShape)
                    .background(if (selected) GoldLight else WarmWhite.copy(alpha = 0.55f))
            )
        }
    }
}

@Composable
fun AlbumFullscreenViewerDialog(
    imageUrls: List<String>,
    initialPage: Int = 0,
    title: String = "",
    onDismiss: () -> Unit
) {
    if (imageUrls.isEmpty()) return
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, imageUrls.lastIndex),
        pageCount = { imageUrls.size }
    )
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(scrimAlpha = 0f, backdropColor = Color.Black) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .testTag("album_fullscreen_viewer")
            ) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val url = imageUrls[page]
                    AsyncImage(
                        model = remember(url) {
                            ImageRequest.Builder(context)
                                .data(url)
                                .crossfade(true)
                                .build()
                        },
                        contentDescription = "$title — تصویر ${toPersianDigits((page + 1).toString())}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Top bar with close + counter
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(MokDeepNavy.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن نمایش تمام‌صفحه",
                            tint = WarmWhite
                        )
                    }
                    if (imageUrls.size > 1) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(50)
                        ) {
                            MokText(
                                text = "${toPersianDigits((pagerState.currentPage + 1).toString())}/${toPersianDigits(imageUrls.size.toString())}",
                                style = MaterialTheme.typography.labelLarge,
                                color = WarmWhite,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (imageUrls.size > 1) {
                    AlbumPageIndicator(
                        pageCount = imageUrls.size,
                        currentPage = pagerState.currentPage,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 28.dp)
                    )
                }
            }
        }
        }
    }
}
