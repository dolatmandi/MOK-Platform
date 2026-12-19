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
import com.example.ui.components.CompactTwoIconMembershipRow
import com.example.ui.components.LocalPortalSession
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
import androidx.compose.ui.graphics.SolidColor
import com.example.ui.theme.LocalMokScreenComponentId
import com.example.ui.theme.MokThemeSections
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.rememberMokResolvedColors

private data class SplashQuickTileSpec(
    val routeKey: String,
    val label: String,
    val icon: ImageVector,
    val badgeColor: Color,
    val iconTint: Color = WarmWhite,
    val subtitle: String = "",
    val showSubtitle: Boolean = false
)

@Composable
fun SplashScreen(
    onEnterApp: () -> Unit = {},
    onRegisterClick: () -> Unit = onEnterApp,
    onGuestEnterClick: () -> Unit = onEnterApp,
    onNavigateQuickTarget: (String) -> Unit = { onEnterApp() },
    appStructure: com.example.data.model.AppStructurePayload = com.example.data.model.AppStructureDefaults.defaultPayload(),
    onOpenDynamicNode: (com.example.data.model.AppStructureNode) -> Unit = {},
    portalSession: com.example.data.model.PortalAuthSession = LocalPortalSession.current,
    unifiedMembershipOverview: com.example.data.model.UnifiedMembershipUserOverview = com.example.data.model.UnifiedMembershipUserOverview(),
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

    // RTL ordering: Row 1 = گروه‌نوازی, نمایشگاه موسیقی, تشکل‌ها, پای‌کارها
    //               Row 2 = برنامه‌ها, CLINIC MUSIC, ARC MUSIC, انتقادات، پیشنهادات و پشتیبانی
    val quickRow1 = remember {
        listOf(
            SplashQuickTileSpec("BAND", "گروه‌نوازی", Icons.Default.LibraryMusic, MokNavySlate, GoldLight),
            SplashQuickTileSpec("STORES", "نمایشگاه موسیقی", Icons.Default.Storefront, DeepGold, WarmWhite),
            SplashQuickTileSpec("COMMUNITY", "تشکل‌ها", Icons.Default.Groups, TraditionalJade, WarmWhite),
            SplashQuickTileSpec("PAYKARHA", "پای‌کارها", Icons.Default.VerifiedUser, StageBurgundy, GoldLight)
        )
    }
    val quickRow2 = remember {
        listOf(
            SplashQuickTileSpec("PROGRAMS", "برنامه‌ها", Icons.Default.Event, FestivalAmber, WarmWhite),
            SplashQuickTileSpec("CLINIC_MUSIC", "CLINIC MUSIC", Icons.Default.Healing, ContemporaryTeal, WarmWhite),
            SplashQuickTileSpec("ARC_MUSIC", "ARC MUSIC", Icons.Default.GraphicEq, GoldAccent, MokMidnight),
            SplashQuickTileSpec("SUGGESTIONS", "انتقادات، پیشنهادات و پشتیبانی", Icons.Default.SupportAgent, ClassicalNavy, GoldLight)
        )
    }
    val extraPerformanceTiles = remember {
        listOf(
            SplashQuickTileSpec("ABOUT_BTMO", "BTMO", Icons.Default.Hub, MokNavySlate, GoldLight, "آموزش موسیقی", showSubtitle = true),
            SplashQuickTileSpec("PERFORMANCES_CLUB", "کلوب", Icons.Default.Groups, ClassicalNavy, GoldLight, "ارتباط هنرمندان"),
            SplashQuickTileSpec("PERFORMANCES_HOUSE", "سرای نوازنده‌ها", Icons.Default.MusicNote, TraditionalJade, WarmWhite, "خانه‌های تخصصی سازها"),
            SplashQuickTileSpec("PERFORMANCES_HALL", "تالار", Icons.Default.Stadium, DeepGold, WarmWhite, "مکان‌های اجرای موسیقی")
        )
    }

    val splashScreenColors = rememberMokResolvedColors(
        componentId = "screen_splash",
        sectionId = MokThemeSections.ACCESS,
        defaultContainerColor = MokDeepNavy,
        defaultBackgroundColor = MokMidnight,
        defaultTitleColor = GoldLight,
        defaultTextColor = WarmWhite,
        defaultBorderColor = GoldAccent
    )
    val splashClubsColors = rememberMokResolvedColors(
        componentId = "splash_clubs_card",
        sectionId = MokThemeSections.ACCESS,
        defaultContainerColor = MokDeepNavy,
        defaultTitleColor = GoldLight,
        defaultTextColor = WarmWhite,
        defaultIconColor = MokMidnight,
        defaultBorderColor = GoldAccent
    )
    val splashTileColors = rememberMokResolvedColors(
        componentId = "splash_quick_tiles",
        sectionId = MokThemeSections.ACCESS,
        defaultContainerColor = MokDeepNavy,
        defaultTextColor = WarmWhite,
        defaultSubtitleColor = GoldLight,
        defaultBorderColor = GoldAccent
    )
    val effectiveScrimBrush = when {
        splashScreenColors.hasCustomGradient -> splashScreenColors.surfaceGradientBrush() ?: Brush.verticalGradient(
            listOf(MokMidnight.copy(alpha = 0.62f), MokDeepNavy.copy(alpha = 0.54f), MokMidnight.copy(alpha = 0.90f))
        )
        splashScreenColors.hasBackgroundOverride || splashScreenColors.hasSurfaceOverride -> Brush.verticalGradient(
            listOf(
                splashScreenColors.backgroundColor.copy(alpha = 0.72f),
                splashScreenColors.containerColor.copy(alpha = 0.66f),
                splashScreenColors.backgroundColor.copy(alpha = 0.90f)
            )
        )
        else -> Brush.verticalGradient(
            0.0f to MokMidnight.copy(alpha = 0.62f),
            0.48f to MokDeepNavy.copy(alpha = 0.54f),
            1.0f to MokMidnight.copy(alpha = 0.90f)
        )
    }

    LoopingVideoBackground(
        videoResId = R.raw.bg_piano_mok,
        fallbackImageRes = R.drawable.bg_piano_mok_poster,
        contentDescription = "نمای پیانو و فضای موسیقی MOK",
        testTagName = "splash_piano_video_bg",
        scrimBrush = effectiveScrimBrush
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
                        .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 540.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MokDeepNavy,
                            border = BorderStroke(1.6.dp, MetallicGoldBrush),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(60.dp)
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
                                    .padding(3.dp)
                                    .clip(RoundedCornerShape(17.dp))
                            )
                        }

                        Text(
                            text = "MOK",
                            fontFamily = CinzelFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = androidx.compose.ui.unit.TextUnit(3.5f, androidx.compose.ui.unit.TextUnitType.Sp)
                        )

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MokDeepNavy.copy(alpha = 0.92f),
                            border = BorderStroke(1.3.dp, MetallicGoldBrush),
                            shadowElevation = 5.dp,
                            modifier = Modifier.goldShimmerSweep(durationMillis = 4000)
                        ) {
                            Text(
                                text = stringResource(R.string.btmo_persian_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmWhite,
                                fontWeight = FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }

                        Text(
                            text = com.example.ui.cms.mokCmsText(
                                "home.hero.subtitle",
                                "تشکل‌ها، گروه‌نوازی، اجراها، آموزش و فعالیت‌های موسیقی استان کرمانشاه"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmWhite.copy(alpha = 0.94f),
                            fontWeight = FontWeight.Normal,
                            textAlign = TextAlign.Center
                        )

                        // Featured independent Clubs Card matching reference screenshot
                        val clubsBg = if (splashClubsColors.hasSurfaceOverride || splashClubsColors.hasBackgroundOverride) {
                            splashClubsColors.containerColor
                        } else {
                            MokDeepNavy.copy(alpha = 0.90f)
                        }
                        val clubsBorder = if (splashClubsColors.hasBorderOverride) {
                            SolidColor(splashClubsColors.borderColor)
                        } else {
                            MetallicGoldBrush
                        }
                        val clubsGrad = splashClubsColors.surfaceGradientBrush()
                        com.example.ui.cms.MokCmsVisibilityBox(
                            componentId = "home_hero_card",
                            titleFa = "کارت باشگاه‌ها در صفحه اصلی"
                        ) {
                        Surface(
                            onClick = { onNavigateQuickTarget("CLUBS") },
                            shape = RoundedCornerShape(16.dp),
                            color = clubsBg,
                            border = BorderStroke(1.3.dp, clubsBorder),
                            shadowElevation = 7.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("splash_clubs_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (clubsGrad != null) Modifier.background(clubsGrad) else Modifier)
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (splashClubsColors.hasButtonOverride) splashClubsColors.buttonColor else GoldAccent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VideoLibrary,
                                        contentDescription = "باشگاه‌های MOK",
                                        tint = if (splashClubsColors.hasIconOverride) splashClubsColors.iconTintColor else MokMidnight,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = com.example.ui.cms.mokCmsText("home.hero.title", "باشگاه‌ها"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (splashClubsColors.hasTitleOverride || splashClubsColors.hasSurfaceOverride) splashClubsColors.titleColor else GoldLight,
                                        fontWeight = FontWeight.Normal
                                    )
                                    Text(
                                        text = com.example.ui.cms.mokCmsText("home.hero.desc", "به تولیدات موسیقی کرمانشاه گوش بسپارید."),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (splashClubsColors.hasTextOverride || splashClubsColors.hasSurfaceOverride) splashClubsColors.primaryTextColor else WarmWhite.copy(alpha = 0.90f)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "ورود به باشگاه‌ها",
                                    tint = if (splashClubsColors.hasIconOverride || splashClubsColors.hasSurfaceOverride) splashClubsColors.iconTintColor else WarmWhite.copy(alpha = 0.92f)
                                )
                            }
                        }
                        }

                        // Featured Active Ensembles Card directly below Clubs Card (matching visual design & dimensions)
                        com.example.ui.cms.MokCmsVisibilityBox(
                            componentId = "home_active_ensembles_card",
                            titleFa = "کارت گروه‌نوازی‌های فعال در صفحه اصلی"
                        ) {
                        Surface(
                            onClick = { onNavigateQuickTarget("ACTIVE_ENSEMBLES") },
                            shape = RoundedCornerShape(16.dp),
                            color = clubsBg,
                            border = BorderStroke(1.3.dp, clubsBorder),
                            shadowElevation = 7.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("splash_active_ensembles_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (clubsGrad != null) Modifier.background(clubsGrad) else Modifier)
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (splashClubsColors.hasButtonOverride) splashClubsColors.buttonColor else GoldAccent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LibraryMusic,
                                        contentDescription = "گروه‌نوازی‌های فعال",
                                        tint = if (splashClubsColors.hasIconOverride) splashClubsColors.iconTintColor else MokMidnight,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = com.example.ui.cms.mokCmsText("home.active_ensembles.title", "گروه‌نوازی‌های فعال"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (splashClubsColors.hasTitleOverride || splashClubsColors.hasSurfaceOverride) splashClubsColors.titleColor else GoldLight,
                                        fontWeight = FontWeight.Normal
                                    )
                                    Text(
                                        text = com.example.ui.cms.mokCmsText("home.active_ensembles.desc", "دسترسی سریع به گروه‌نوازی‌ها و ارکسترهای فعال MOK"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (splashClubsColors.hasTextOverride || splashClubsColors.hasSurfaceOverride) splashClubsColors.primaryTextColor else WarmWhite.copy(alpha = 0.90f)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "ورود به گروه‌نوازی‌های فعال",
                                    tint = if (splashClubsColors.hasIconOverride || splashClubsColors.hasSurfaceOverride) splashClubsColors.iconTintColor else WarmWhite.copy(alpha = 0.92f)
                                )
                            }
                        }
                        CompactTwoIconMembershipRow(
                            entitlementKey = "ENSEMBLE_SUBSCRIPTION",
                            sectionTitleFa = "گروه‌نوازی‌ها و ارکسترهای فعال MOK",
                            overview = unifiedMembershipOverview,
                            portalSession = portalSession,
                            onRequireAuth = onRequireAuthForMembership,
                            onSubmitRequest = onSubmitEnsembleMembership,
                            tagPrefix = "splash_ensemble",
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        }

                        // Server-Driven custom menu cards published via Admin Panel ("مدیریت ساختار برنامه")
                        if (appStructure.featureFlags.dynamicMenusEnabled) {
                            val customHomeNodes = remember(appStructure.nodes) {
                                appStructure.nodes
                                    .filter { it.enabled && !it.isSystem && it.parentId.isBlank() && it.placement in setOf("HOME_FEATURED", "HOME_GRID", "HOME_EXTRA") }
                                    .sortedWith(compareBy<com.example.data.model.AppStructureNode> { it.sortOrder }.thenBy { it.id })
                            }
                            customHomeNodes.forEach { dynNode ->
                                Surface(
                                    onClick = { onOpenDynamicNode(dynNode) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = clubsBg,
                                    border = BorderStroke(1.3.dp, clubsBorder),
                                    shadowElevation = 5.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp)
                                        .testTag("splash_dynamic_node_${dynNode.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(if (clubsGrad != null) Modifier.background(clubsGrad) else Modifier)
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(GoldAccent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = com.example.data.model.AppStructureDefaults.resolveIcon(dynNode.iconKey),
                                                contentDescription = dynNode.title,
                                                tint = MokMidnight,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = dynNode.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = GoldLight,
                                                fontWeight = FontWeight.Normal
                                            )
                                            if (dynNode.subtitle.isNotBlank()) {
                                                Text(
                                                    text = dynNode.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = WarmWhite.copy(alpha = 0.90f)
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "ورود به ${dynNode.title}",
                                            tint = WarmWhite.copy(alpha = 0.92f)
                                        )
                                    }
                                }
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
                            text = com.example.ui.cms.mokCmsText("home.section.quick_access_title", "دسترسی سریع بخش‌های MOK"),
                            style = MaterialTheme.typography.titleSmall,
                            color = WarmWhite,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("splash_quick_access_title"),
                            textAlign = TextAlign.Start
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("splash_quick_grid"),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            SplashQuickRow(tiles = quickRow1, tileColors = splashTileColors, onTileClick = onNavigateQuickTarget)
                            SplashQuickRow(tiles = quickRow2, tileColors = splashTileColors, onTileClick = onNavigateQuickTarget)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("splash_extra_tiles_grid")
                            ) {
                                SplashQuickRow(tiles = extraPerformanceTiles, tileColors = splashTileColors, onTileClick = onNavigateQuickTarget)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 540.dp)
                            .padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onGuestEnterClick,
                            border = BorderStroke(1.5.dp, GoldLight),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MokDeepNavy.copy(alpha = 0.92f),
                                contentColor = GoldLight
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("splash_enter_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "ورود به عنوان مهمان",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Normal,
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
    tileColors: com.example.ui.theme.ResolvedMokCardColors,
    onTileClick: (String) -> Unit
) {
    val tileSurfaceColor = if (tileColors.hasSurfaceOverride || tileColors.hasBackgroundOverride) {
        tileColors.containerColor
    } else {
        MokDeepNavy.copy(alpha = 0.88f)
    }
    val tileBorderColor = if (tileColors.hasBorderOverride) {
        tileColors.borderColor
    } else {
        GoldAccent.copy(alpha = 0.58f)
    }
    val tileTextColor = if (tileColors.hasTextOverride || tileColors.hasSurfaceOverride) {
        tileColors.primaryTextColor
    } else {
        WarmWhite
    }
    val tileSubtitleColor = if (tileColors.hasSubtitleOverride || tileColors.hasSurfaceOverride) {
        tileColors.subtitleColor
    } else {
        GoldLight.copy(alpha = 0.92f)
    }
    val tileGrad = tileColors.surfaceGradientBrush()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        tiles.forEach { tile ->
            Surface(
                onClick = { onTileClick(tile.routeKey) },
                shape = RoundedCornerShape(14.dp),
                color = tileSurfaceColor,
                border = BorderStroke(1.dp, tileBorderColor),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 92.dp)
                    .testTag("splash_quick_${tile.routeKey}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (tileGrad != null) Modifier.background(tileGrad) else Modifier)
                        .padding(
                            horizontal = 4.dp,
                            vertical = if (tile.showSubtitle && tile.subtitle.isNotBlank()) 6.dp else 8.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (tile.showSubtitle && tile.subtitle.isNotBlank()) 34.dp else 38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (tileColors.hasButtonOverride) tileColors.buttonColor else tile.badgeColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tile.icon,
                            contentDescription = if (tile.subtitle.isNotBlank()) {
                                "${tile.label} - ${tile.subtitle}"
                            } else {
                                tile.label
                            },
                            tint = if (tileColors.hasIconOverride) tileColors.iconTintColor else tile.iconTint,
                            modifier = Modifier.size(if (tile.showSubtitle && tile.subtitle.isNotBlank()) 18.dp else 20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(if (tile.showSubtitle && tile.subtitle.isNotBlank()) 4.dp else 6.dp))
                    Text(
                        text = tile.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = tileTextColor,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = if (tile.showSubtitle && tile.subtitle.isNotBlank()) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tile.showSubtitle && tile.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tile.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = tileSubtitleColor,
                            fontWeight = FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
