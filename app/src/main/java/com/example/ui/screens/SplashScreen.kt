package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.FloatingMusicalAtmosphere
import com.example.ui.components.LoopingVideoBackground
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.goldShimmerSweep
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.MokNavySlate
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

private data class SplashQuickTileSpec(
    val routeKey: String,
    val label: String,
    val icon: ImageVector,
    val badgeColor: Color,
    val iconTint: Color = WarmWhite
)

private data class SplashMainEntrySpec(
    val routeKey: String,
    val testTagKey: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badgeColor: Color
)

@Composable
fun SplashScreen(
    onEnterApp: () -> Unit = {},
    onRegisterClick: () -> Unit = onEnterApp,
    onGuestEnterClick: () -> Unit = onEnterApp,
    onNavigateQuickTarget: (String) -> Unit = { onEnterApp() }
) {
    val reduceMotion = LocalReduceMotion.current
    val logoScale = remember { Animatable(if (reduceMotion) 1f else 0.88f) }
    val logoAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            logoAlpha.snapTo(1f)
            logoScale.snapTo(1f)
        } else {
            logoAlpha.animateTo(1f, animationSpec = tween(650, easing = FastOutSlowInEasing))
            logoScale.animateTo(1f, animationSpec = tween(650, easing = FastOutSlowInEasing))
        }
    }

    // RTL ordering: Row 1 = گروه‌نوازی, فروشگاه‌ها, تشکل‌ها, پای‌کارها
    //               Row 2 = برنامه‌ها, CLINIC MUSIC, ARC MUSIC, انتقادات، پیشنهادات و پشتیبانی
    val quickRow1 = remember {
        listOf(
            SplashQuickTileSpec("BAND", "گروه‌نوازی", Icons.Default.LibraryMusic, MokNavySlate, GoldLight),
            SplashQuickTileSpec("STORES", "فروشگاه‌ها", Icons.Default.Storefront, DeepGold, WarmWhite),
            SplashQuickTileSpec("COMMUNITY", "تشکل‌ها", Icons.Default.Groups, TraditionalJade, WarmWhite),
            SplashQuickTileSpec("PAYKARHA", "پای‌کارها", Icons.Default.VerifiedUser, StageBurgundy, GoldLight)
        )
    }
    val quickRow2 = remember {
        listOf(
            SplashQuickTileSpec("PROGRAMS", "برنامه‌ها", Icons.Default.Event, FestivalAmber, WarmWhite),
            SplashQuickTileSpec("CLINIC_MUSIC", "CLINIC MUSIC", Icons.Default.Healing, ContemporaryTeal, WarmWhite),
            SplashQuickTileSpec("ARC_MUSIC", "ARC MUSIC", Icons.Default.GraphicEq, GoldAccent, MokMidnight),
            SplashQuickTileSpec("FEEDBACK_SUPPORT", "انتقادات، پیشنهادات و پشتیبانی", Icons.Default.SupportAgent, ClassicalNavy, GoldLight)
        )
    }
    val featuredEntries = remember {
        listOf(
            SplashMainEntrySpec("ABOUT_BTMO", "btmo", "BTMO", "آشنایی با بتمو", Icons.Default.Hub, ClassicalNavy),
            SplashMainEntrySpec("PERFORMANCES_CLUBS", "club", "کلوب", "ارتباط هنرمندان", Icons.Default.Groups, ContemporaryTeal),
            SplashMainEntrySpec("PERFORMANCES_HOUSES", "saraye", "سرای نوازنده‌ها", "خانه‌های تخصصی سازها", Icons.Default.MusicNote, TraditionalJade),
            SplashMainEntrySpec("PERFORMANCES_HALLS", "hall", "تالار", "مکان‌های اجرای موسیقی", Icons.Default.Stadium, StageBurgundy)
        )
    }

    LoopingVideoBackground(
        videoResId = R.raw.bg_piano_mok,
        fallbackImageRes = R.drawable.bg_piano_mok_poster,
        contentDescription = "نمای پیانو و فضای موسیقی MOK",
        testTagName = "splash_piano_video_bg",
        scrimBrush = Brush.verticalGradient(
            0.0f to MokMidnight.copy(alpha = 0.62f),
            0.48f to MokDeepNavy.copy(alpha = 0.54f),
            1.0f to MokMidnight.copy(alpha = 0.90f)
        )
    ) {
        FloatingMusicalAtmosphere(darkTheme = true)

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val minViewportHeight = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = minViewportHeight)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 540.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MokDeepNavy,
                            border = BorderStroke(2.dp, MetallicGoldBrush),
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .size(92.dp)
                                .graphicsLayer {
                                    scaleX = logoScale.value
                                    scaleY = logoScale.value
                                    alpha = logoAlpha.value
                                }
                                .goldShimmerSweep(durationMillis = 3200)
                                .testTag("splash_logo")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.mok_logo),
                                contentDescription = "لوگوی رسمی MOK",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(20.dp))
                            )
                        }

                        Text(
                            text = "MOK",
                            fontFamily = CinzelFontFamily,
                            style = MaterialTheme.typography.headlineSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = androidx.compose.ui.unit.TextUnit(4f, androidx.compose.ui.unit.TextUnitType.Sp)
                        )

                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MokDeepNavy.copy(alpha = 0.92f),
                            border = BorderStroke(1.5.dp, MetallicGoldBrush),
                            shadowElevation = 6.dp,
                            modifier = Modifier.goldShimmerSweep(durationMillis = 4000)
                        ) {
                            Text(
                                text = stringResource(R.string.btmo_persian_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = WarmWhite,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 9.dp)
                            )
                        }

                        Text(
                            text = "تشکل‌ها، گروه‌نوازی، اجراها، آموزش و فعالیت‌های موسیقی استان کرمانشاه",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmWhite.copy(alpha = 0.94f),
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )

                        // Featured independent Clubs Card matching reference screenshot
                        Surface(
                            onClick = { onNavigateQuickTarget("CLUBS") },
                            shape = RoundedCornerShape(18.dp),
                            color = MokDeepNavy.copy(alpha = 0.90f),
                            border = BorderStroke(1.4.dp, MetallicGoldBrush),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 76.dp)
                                .testTag("splash_clubs_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(GoldAccent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VideoLibrary,
                                        contentDescription = "باشگاه‌های MOK",
                                        tint = MokMidnight,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "باشگاه‌ها",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = GoldLight,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "به تولیدات موسیقی کرمانشاه گوش بسپارید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarmWhite.copy(alpha = 0.90f)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "ورود به باشگاه‌ها",
                                    tint = WarmWhite.copy(alpha = 0.92f)
                                )
                            }
                        }

                        // Musical divider with centered yellow MusicNote icon
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            HorizontalDivider(
                                color = GoldAccent.copy(alpha = 0.55f),
                                thickness = 1.dp
                            )
                            Surface(
                                shape = CircleShape,
                                color = GoldLight,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = MokMidnight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "دسترسی سریع بخش‌های MOK",
                            style = MaterialTheme.typography.titleSmall,
                            color = WarmWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("splash_quick_access_title"),
                            textAlign = TextAlign.Start
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("splash_quick_grid"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SplashQuickRow(tiles = quickRow1, onTileClick = onNavigateQuickTarget)
                            SplashQuickRow(tiles = quickRow2, onTileClick = onNavigateQuickTarget)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 540.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("splash_featured_entries_grid"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            featuredEntries.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { entry ->
                                        SplashMainEntryCard(
                                            entry = entry,
                                            onClick = { onNavigateQuickTarget(entry.routeKey) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onGuestEnterClick,
                            border = BorderStroke(1.5.dp, GoldLight),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MokDeepNavy.copy(alpha = 0.88f),
                                contentColor = GoldLight
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("splash_enter_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "ورود به عنوان مهمان",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldLight
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = GoldLight
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplashQuickRow(
    tiles: List<SplashQuickTileSpec>,
    onTileClick: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tiles.forEach { tile ->
            Surface(
                onClick = { onTileClick(tile.routeKey) },
                shape = RoundedCornerShape(16.dp),
                color = MokDeepNavy.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.58f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(92.dp)
                    .testTag("splash_quick_${tile.routeKey}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(tile.badgeColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tile.icon,
                            contentDescription = tile.label,
                            tint = tile.iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tile.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
                        color = WarmWhite,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SplashMainEntryCard(
    entry: SplashMainEntrySpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MokDeepNavy.copy(alpha = 0.92f),
        border = BorderStroke(1.2.dp, MetallicGoldBrush),
        shadowElevation = 5.dp,
        modifier = modifier
            .heightIn(min = 68.dp)
            .testTag("splash_entry_${entry.testTagKey}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(entry.badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = entry.title,
                    tint = GoldLight,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = WarmWhite.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
