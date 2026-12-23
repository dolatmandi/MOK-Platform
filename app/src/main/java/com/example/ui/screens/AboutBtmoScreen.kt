package com.example.ui.screens

import com.example.ui.cms.MokText

import android.net.Uri
import android.provider.OpenableColumns
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BtmoPublicOverview
import com.example.data.model.BtmoServiceType
import com.example.data.model.BtmoShowcaseConfig
import com.example.data.model.BtmoTrackType
import com.example.data.model.BtmoUserStatusBundle
import com.example.data.model.ContactSettings
import com.example.data.model.SeedData
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.InlineNativeVideoPlayer
import com.example.ui.components.LocalPortalSession
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.MokFormActionFooter
import com.example.ui.components.MokSafeFormDialog
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.UrlUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Suppress("UNUSED_PARAMETER")
@Composable
fun AboutBtmoScreen(
    contactSettings: ContactSettings,
    onOpenOrgTracks: () -> Unit,
    onOpenPositions: () -> Unit = {},
    onOpenHouses: () -> Unit = {},
    onOpenClubs: () -> Unit = {},
    onOpenAmbassadorPortal: () -> Unit = {},
    onOpenChatHub: () -> Unit = {},
    onOpenContact: () -> Unit,
    onOpenBtmoSubPage: (String) -> Unit = {},
    onOpenOunBaMan: () -> Unit = {},
    showcaseConfig: BtmoShowcaseConfig = SeedData.defaultBtmoShowcaseConfig,
    onOpenInAppUrl: (String, String) -> Unit = { _, _ -> },
    isEditor: Boolean = false,
    isAuthenticated: Boolean = true,
    currentUserName: String = "",
    defaultPhone: String = "",
    onSaveShowcase: (BtmoShowcaseConfig) -> Unit = {},
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onSubmitJoinBtmoRequest: (
        centerName: String,
        applicantName: String,
        phone: String,
        cityOrAddress: String,
        details: String
    ) -> Unit = { _, _, _, _, _ -> },
    btmoPublicOverview: BtmoPublicOverview = BtmoPublicOverview(),
    btmoUserStatus: BtmoUserStatusBundle = BtmoUserStatusBundle(),
    btmoSubmitting: Boolean = false,
    currentFirstName: String = "",
    currentLastName: String = "",
    onRefreshBtmo: () -> Unit = {},
    onSubmitBtmoRequest: ((
        trackType: BtmoTrackType,
        serviceType: BtmoServiceType,
        centerName: String,
        applicantName: String,
        firstName: String,
        lastName: String,
        phone: String,
        centerId: String,
        city: String,
        address: String,
        roleTitle: String,
        instrumentOrField: String,
        details: String
    ) -> Unit)? = null,
    onRequestBtmoIndividualDelete: (individualId: String, reason: String) -> Unit = { _, _ -> },
    onOpenNews: () -> Unit = onOpenContact,
    returnEventTitle: String? = null,
    onReturnToEvent: (() -> Unit)? = null
) {
    var activeVideoPlayer by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showIntroVideoManager by remember { mutableStateOf(false) }
    val portalSession = LocalPortalSession.current
    val canManageIntroVideo = isEditor || (
        portalSession.isAdminSession && (
            portalSession.isPrimaryOwner ||
                portalSession.role == com.example.data.model.UserRole.OWNER ||
                portalSession.role == com.example.data.model.UserRole.ADMIN ||
                portalSession.hasPermission("PAGES") ||
                portalSession.hasPermission("BTMO") ||
                portalSession.hasPermission("BTMO_CONTENT") ||
                portalSession.hasPermission("MEDIA") ||
                portalSession.hasPermission("CONTENT")
            )
        )
    var showJoinBtmoDialog by remember { mutableStateOf(false) }
    var showIndividualPortal by remember { mutableStateOf(false) }
    var selectedTrack by remember { mutableStateOf<BtmoTrackType?>(null) }
    var showIndividualJoinDialog by remember { mutableStateOf(false) }
    var activeRenewalTrack by remember { mutableStateOf<BtmoTrackType?>(null) }
    var activeConsultTrack by remember { mutableStateOf<BtmoTrackType?>(null) }
    var joinRequestSubmittedBanner by remember { mutableStateOf(false) }
    var btmoFeedbackBanner by remember { mutableStateOf("") }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        onRefreshBtmo()
    }

    val coveredCenters = remember(btmoPublicOverview.centers) {
        btmoPublicOverview.centers.filter { !it.hidden && !it.deleted }.sortedBy { it.sortOrder }
    }

    val certGrantingCenters = remember {
        listOf(
            "دانشگاه آزاد اسلامی",
            "دانشگاه علمی کاربردی",
            "مرکز مهارت‌آموزی"
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (showIndividualPortal) {
            BtmoIndividualPortalSection(
                displayConfig = btmoPublicOverview.displayConfig,
                userStatus = btmoUserStatus,
                isAuthenticated = isAuthenticated,
                isSubmitting = btmoSubmitting,
                feedbackBanner = btmoFeedbackBanner,
                onBack = { showIndividualPortal = false },
                onSelectService = { svc ->
                    when (svc) {
                        BtmoServiceType.JOIN -> showIndividualJoinDialog = true
                        BtmoServiceType.RENEW -> activeRenewalTrack = BtmoTrackType.INDIVIDUAL
                        BtmoServiceType.CONSULTATION -> activeConsultTrack = BtmoTrackType.INDIVIDUAL
                    }
                },
                onRequestDeleteIndividual = onRequestBtmoIndividualDelete
            )
        } else {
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
                    .testTag("about_btmo_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            // Return-to-event banner when navigated from a BTMO-gated event
            if (!returnEventTitle.isNullOrBlank() && onReturnToEvent != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ClassicalNavy.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_return_to_event_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MokText(
                                text = "پس از تکمیل عضویت BTMO می‌توانید به «$returnEventTitle» بازگردید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            androidx.compose.material3.OutlinedButton(
                                onClick = onReturnToEvent,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btmo_return_to_event_btn")
                            ) {
                                MokText("بازگشت")
                            }
                        }
                    }
                }
            }
            // Preserved Hero Banner
            item {
                BetmoSectionHeroCard(
                    accentColor = ClassicalNavy,
                    backgroundImageRes = R.drawable.img_btmo_lobby
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.6.dp, MetallicGoldBrush),
                            color = LuxuryBlack
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.mok_logo),
                                contentDescription = "نشان رسمی مرکز MOK",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(58.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            BetmoAccentBadge(
                                text = "مرکز سازماندهی، مراکز همکار و مدارک موسیقی",
                                accentColor = ClassicalNavy
                            )
                            Spacer(Modifier.height(4.dp))
                            MokText(
                                text = "آشنایی با BTMO و مراکز تخصصی MOK",
                                style = MaterialTheme.typography.titleLarge,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.testTag("about_btmo_title")
                            )
                        }
                    }
                    MokText(
                        text = "بتمو / MOK ساختار پشتیبان، راهنما و پیونددهنده میان تشکل‌های مستقل موسیقی کرمانشاه است و بدون دخالت در هویت مستقل تشکل‌ها، خدمات تخصصی و مسیرهای مهارتی را در اختیار اعضا می‌گذارد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmWhite.copy(alpha = 0.94f),
                        textAlign = TextAlign.Justify
                    )
                }
            }

            // 1. Top of BTMO content: Membership Tracks (Academy -> direct form; Individual -> dedicated portal)
            item {
                BtmoMembershipTracksSection(
                    displayConfig = btmoPublicOverview.displayConfig,
                    userStatus = btmoUserStatus,
                    isAuthenticated = isAuthenticated,
                    selectedTrack = selectedTrack,
                    onSelectAcademy = {
                        selectedTrack = BtmoTrackType.ACADEMY
                        showJoinBtmoDialog = true
                    },
                    onSelectIndividual = {
                        selectedTrack = BtmoTrackType.INDIVIDUAL
                        showIndividualPortal = true
                    }
                )
            }

            if (joinRequestSubmittedBanner || btmoFeedbackBanner.isNotBlank()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (joinRequestSubmittedBanner) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = WarmWhite,
                                border = BorderStroke(1.2.dp, TraditionalJade),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("join_btmo_submitted_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = TraditionalJade
                                    )
                                    MokText(
                                        text = "درخواست پیوستن مرکز شما به شبکه BTMO ثبت شد و به مدیریت ارسال گردید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }

                        if (btmoFeedbackBanner.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = WarmWhite,
                                border = BorderStroke(1.2.dp, ClassicalNavy),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btmo_feedback_banner")
                            ) {
                                MokText(
                                    text = btmoFeedbackBanner,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Preserved Official BTMO Intro Video Card + Goals and Structure Card
            item {
                val videoUrl = showcaseConfig.introVideoUrl.trim()
                val hasVideo = videoUrl.isNotBlank() && UrlUtils.isSafeWebUrl(videoUrl)
                val videoTitle = showcaseConfig.introVideoTitle.ifBlank { "ویدیوی معرفی رسمی BTMO" }
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_btmo_video_card"),
                    borderStroke = BorderStroke(1.2.dp, MetallicGoldBrush)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MokText(
                            text = videoTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(LuxuryBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            if (showcaseConfig.introVideoCoverUrl.isNotBlank()) {
                                AsyncImage(
                                    model = showcaseConfig.introVideoCoverUrl,
                                    contentDescription = videoTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_btmo_lobby),
                                    contentDescription = videoTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (hasVideo) {
                                Surface(
                                    shape = CircleShape,
                                    color = LuxuryBlack.copy(alpha = 0.78f),
                                    border = BorderStroke(1.2.dp, GoldLight)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayCircle,
                                        contentDescription = "پخش ویدیوی معرفی رسمی BTMO",
                                        tint = GoldLight,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(42.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = LuxuryBlack.copy(alpha = 0.82f),
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.VideocamOff, contentDescription = null, tint = GoldLight)
                                        MokText(
                                            text = "در انتظار انتشار ویدئو توسط مدیریت",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = GoldLight,
                                            fontWeight = FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                        if (hasVideo) {
                            LuxuryGoldButton(
                                onClick = {
                                    val lower = videoUrl.lowercase()
                                    if (lower.contains(".mp4") || lower.contains(".webm") || lower.contains("/object/public/")) {
                                        activeVideoPlayer = videoTitle to videoUrl
                                    } else {
                                        onOpenInAppUrl(videoTitle, videoUrl)
                                    }
                                },
                                darkStyle = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("about_btmo_play_video_btn")
                            ) {
                                Icon(Icons.Default.PlayCircle, contentDescription = null, tint = LuxuryBlack)
                                Spacer(Modifier.width(8.dp))
                                MokText("پخش ویدئوی معرفی BTMO", fontWeight = FontWeight.Normal)
                            }
                        }
                        if (canManageIntroVideo) {
                            OutlinedButton(
                                onClick = { showIntroVideoManager = true },
                                border = BorderStroke(1.dp, DeepGold),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("about_btmo_manage_intro_video_btn")
                            ) {
                                Icon(
                                    imageVector = if (hasVideo) Icons.Default.Edit else Icons.Default.UploadFile,
                                    contentDescription = null,
                                    tint = DeepGold
                                )
                                Spacer(Modifier.width(8.dp))
                                MokText(
                                    text = if (hasVideo) "مدیریت / جایگزینی ویدیوی معرفی رسمی BTMO" else "بارگذاری ویدیوی معرفی رسمی BTMO",
                                    color = DeepGold,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                        val goalsText = showcaseConfig.goalsAndStructureText.ifBlank {
                            SeedData.defaultBtmoShowcaseConfig.goalsAndStructureText
                        }
                        if (goalsText.isNotBlank()) {
                            HorizontalDivider(color = DeepGold.copy(alpha = 0.25f))
                            MokText(
                                text = "اهداف و ساختار تکمیلی BTMO",
                                style = MaterialTheme.typography.titleSmall,
                                color = DeepGold,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = goalsText,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // 1. Four Separate Video Cards
            item {
                BtmoDedicatedVideoCard(
                    slotKey = "intro",
                    title = "آشنایی با BTMO",
                    videoUrl = showcaseConfig.introCardVideoUrl,
                    coverUrl = showcaseConfig.introCardCoverUrl,
                    isEditor = isEditor,
                    onPlayVideo = { title, url ->
                        val lower = url.lowercase()
                        if (lower.contains(".mp4") || lower.contains(".webm") || lower.contains("/object/public/")) {
                            activeVideoPlayer = title to url
                        } else {
                            onOpenInAppUrl(title, url)
                        }
                    },
                    onUploadMediaFile = onUploadMediaFile,
                    onSaveVideoSlot = { newVideoUrl, newCoverUrl ->
                        onSaveShowcase(
                            showcaseConfig.copy(
                                introCardVideoUrl = newVideoUrl,
                                introCardCoverUrl = newCoverUrl
                            )
                        )
                    }
                )
            }

            item {
                BtmoDedicatedVideoCard(
                    slotKey = "hybrid_education",
                    title = "آموزش هیبریدی",
                    videoUrl = showcaseConfig.hybridEducationVideoUrl,
                    coverUrl = showcaseConfig.hybridEducationCoverUrl,
                    isEditor = isEditor,
                    onPlayVideo = { title, url ->
                        val lower = url.lowercase()
                        if (lower.contains(".mp4") || lower.contains(".webm") || lower.contains("/object/public/")) {
                            activeVideoPlayer = title to url
                        } else {
                            onOpenInAppUrl(title, url)
                        }
                    },
                    onUploadMediaFile = onUploadMediaFile,
                    onSaveVideoSlot = { newVideoUrl, newCoverUrl ->
                        onSaveShowcase(
                            showcaseConfig.copy(
                                hybridEducationVideoUrl = newVideoUrl,
                                hybridEducationCoverUrl = newCoverUrl
                            )
                        )
                    }
                )
            }

            item {
                BtmoDedicatedVideoCard(
                    slotKey = "colorful_angels",
                    title = "COLORFUL ANGELS",
                    isTitleLtr = true,
                    videoUrl = showcaseConfig.colorfulAngelsVideoUrl,
                    coverUrl = showcaseConfig.colorfulAngelsCoverUrl,
                    isEditor = isEditor,
                    onPlayVideo = { title, url ->
                        val lower = url.lowercase()
                        if (lower.contains(".mp4") || lower.contains(".webm") || lower.contains("/object/public/")) {
                            activeVideoPlayer = title to url
                        } else {
                            onOpenInAppUrl(title, url)
                        }
                    },
                    onUploadMediaFile = onUploadMediaFile,
                    onSaveVideoSlot = { newVideoUrl, newCoverUrl ->
                        onSaveShowcase(
                            showcaseConfig.copy(
                                colorfulAngelsVideoUrl = newVideoUrl,
                                colorfulAngelsCoverUrl = newCoverUrl
                            )
                        )
                    }
                )
            }

            item {
                BtmoDedicatedVideoCard(
                    slotKey = "departure",
                    title = "عزیمت",
                    videoUrl = showcaseConfig.departureVideoUrl,
                    coverUrl = showcaseConfig.departureCoverUrl,
                    isEditor = isEditor,
                    onPlayVideo = { title, url ->
                        val lower = url.lowercase()
                        if (lower.contains(".mp4") || lower.contains(".webm") || lower.contains("/object/public/")) {
                            activeVideoPlayer = title to url
                        } else {
                            onOpenInAppUrl(title, url)
                        }
                    },
                    onUploadMediaFile = onUploadMediaFile,
                    onSaveVideoSlot = { newVideoUrl, newCoverUrl ->
                        onSaveShowcase(
                            showcaseConfig.copy(
                                departureVideoUrl = newVideoUrl,
                                departureCoverUrl = newCoverUrl
                            )
                        )
                    }
                )
            }

            // 2 & 6. Partner Centers Restructured: مراکز تحت پوشش BTMO + Join Option
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_partner_centers_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BetmoAccentBadge(text = "مراکز همکار و خدمات تخصصی", accentColor = ClassicalNavy)
                        MokText(
                            text = "مراکز تحت پوشش BTMO",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.testTag("btmo_covered_centers_title")
                        )

                        coveredCenters.forEach { center ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ParchmentCream,
                                border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btmo_covered_center_${center.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (center.logoUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = center.logoUrl,
                                            contentDescription = center.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.School,
                                            contentDescription = null,
                                            tint = ClassicalNavy,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = buildAnnotatedString {
                                                withStyle(
                                                    SpanStyle(
                                                        color = DarkBrown,
                                                        fontWeight = FontWeight.Normal
                                                    )
                                                ) {
                                                    append(center.name)
                                                }
                                                if (center.certNote.isNotBlank()) {
                                                    append(" ")
                                                    withStyle(
                                                        SpanStyle(
                                                            color = if (center.noteIsDiploma) TraditionalJade else StageBurgundy,
                                                            fontWeight = FontWeight.Normal
                                                        )
                                                    ) {
                                                        append(center.certNote)
                                                    }
                                                }
                                            },
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (center.description.isNotBlank()) {
                                            MokText(
                                                text = center.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = DarkBrown.copy(alpha = 0.78f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                    }
                }
            }

            // 4. Certificate Issuing Centers (ONLY the 3 specified institutions, no duplicates)
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_cert_centers_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BetmoAccentBadge(text = "مراکز صادرکننده مدارک موسیقی", accentColor = DeepGold)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = DeepGold)
                            MokText(
                                text = "مراکزی که مدرک اعطا می‌کنند",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.testTag("btmo_cert_granting_title")
                            )
                        }
                        certGrantingCenters.forEachIndexed { idx, institution ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = WarmWhite,
                                border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("cert_center_$idx")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = DeepGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    MokText(
                                        text = institution,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isAuthenticated) {
                item {
                    BtmoMyStatusCard(
                        userStatus = btmoUserStatus,
                        onRequestDeleteIndividual = onRequestBtmoIndividualDelete
                    )
                }
            }

            // 4. Empty Card Titled «گروه‌نوازی BTMO»
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_btmo_ensemble_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        MokText(
                            text = "گروه‌نوازی BTMO",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }

            // 7. Single Bottom Card: اخبار MOK (connected to existing MOK news section, no phone/contact cards)
            item {
                BetmoContactFooter(
                    contactSettings = contactSettings,
                    onOpenContactPage = onOpenContact,
                    onOpenNewsPage = onOpenNews
                )
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
            }
        }
    }

    if (showIntroVideoManager) {
        BtmoIntroVideoManagerDialog(
            initialConfig = showcaseConfig,
            onDismiss = { showIntroVideoManager = false },
            onUploadMediaFile = onUploadMediaFile,
            onSaveShowcase = onSaveShowcase,
            onPreviewVideo = { t, u ->
                val lower = u.lowercase()
                if (lower.contains(".mp4") || lower.contains(".webm") || lower.contains("/object/public/")) {
                    activeVideoPlayer = t to u
                } else {
                    onOpenInAppUrl(t, u)
                }
            }
        )
    }

    if (showJoinBtmoDialog) {
        JoinBtmoCenterDialog(
            initialApplicantName = currentUserName,
            initialPhone = defaultPhone,
            isAuthenticated = isAuthenticated,
            onDismiss = { showJoinBtmoDialog = false },
            onSubmit = { centerName, applicantName, phone, cityOrAddress, details ->
                if (onSubmitBtmoRequest != null) {
                    onSubmitBtmoRequest(
                        BtmoTrackType.ACADEMY,
                        BtmoServiceType.JOIN,
                        centerName,
                        applicantName,
                        "",
                        "",
                        phone,
                        "",
                        cityOrAddress,
                        cityOrAddress,
                        "مدیر آموزشگاه",
                        "",
                        details
                    )
                } else {
                    onSubmitJoinBtmoRequest(centerName, applicantName, phone, cityOrAddress, details)
                }
                if (isAuthenticated) {
                    joinRequestSubmittedBanner = true
                    btmoFeedbackBanner = "درخواست عضویت آموزشگاه «$centerName» ثبت شد و پس از بررسی کارشناس BTMO اشتراک ۳۰ روزه فعال می‌شود."
                    showJoinBtmoDialog = false
                }
            }
        )
    }

    if (showIndividualJoinDialog) {
        val fallbackParts = currentUserName.trim().split(" ").filter { it.isNotBlank() }
        JoinBtmoIndividualDialog(
            initialFirstName = currentFirstName.ifBlank { fallbackParts.firstOrNull().orEmpty() },
            initialLastName = currentLastName.ifBlank { fallbackParts.drop(1).joinToString(" ") },
            initialPhone = defaultPhone,
            isAuthenticated = isAuthenticated,
            isSubmitting = btmoSubmitting,
            onDismiss = { showIndividualJoinDialog = false },
            onSubmit = { firstName, lastName, phone, instrumentOrField, city, details ->
                onSubmitBtmoRequest?.invoke(
                    BtmoTrackType.INDIVIDUAL,
                    BtmoServiceType.JOIN,
                    "",
                    "$firstName $lastName".trim(),
                    firstName,
                    lastName,
                    phone,
                    "",
                    city,
                    "",
                    "",
                    instrumentOrField,
                    details
                )
                if (isAuthenticated) {
                    btmoFeedbackBanner = "درخواست عضویت هنرجو و متقاضی «$firstName $lastName» ثبت شد و برای تأیید کارشناس ارسال گردید."
                    showIndividualJoinDialog = false
                }
            }
        )
    }

    val renewTrack = activeRenewalTrack
    if (renewTrack != null) {
        val currentSub = if (renewTrack == BtmoTrackType.ACADEMY) {
            btmoUserStatus.academySubscription
        } else {
            btmoUserStatus.individualSubscription
        }
        BtmoRenewalDialog(
            trackType = renewTrack,
            currentSubscription = currentSub,
            initialName = currentUserName,
            initialPhone = defaultPhone,
            centers = coveredCenters,
            isAuthenticated = isAuthenticated,
            isSubmitting = btmoSubmitting,
            onDismiss = { activeRenewalTrack = null },
            onSubmit = { centerId, centerName, applicantName, phone, details ->
                onSubmitBtmoRequest?.invoke(
                    renewTrack,
                    BtmoServiceType.RENEW,
                    centerName,
                    applicantName,
                    currentFirstName,
                    currentLastName,
                    phone,
                    centerId,
                    "",
                    "",
                    if (renewTrack == BtmoTrackType.ACADEMY) "مدیر آموزشگاه" else "هنرجو",
                    "",
                    details
                )
                if (isAuthenticated) {
                    btmoFeedbackBanner = "درخواست تمدید ۳۰ روزه در مسیر «${renewTrack.titleFa}» ثبت شد."
                    activeRenewalTrack = null
                }
            }
        )
    }

    val consultTrack = activeConsultTrack
    if (consultTrack != null) {
        val fallbackParts = currentUserName.trim().split(" ").filter { it.isNotBlank() }
        BtmoConsultationDialog(
            trackType = consultTrack,
            initialFirstName = currentFirstName.ifBlank { fallbackParts.firstOrNull().orEmpty() },
            initialLastName = currentLastName.ifBlank { fallbackParts.drop(1).joinToString(" ") },
            initialPhone = defaultPhone,
            isAuthenticated = isAuthenticated,
            isSubmitting = btmoSubmitting,
            onDismiss = { activeConsultTrack = null },
            onSubmit = { firstName, lastName, phone ->
                onSubmitBtmoRequest?.invoke(
                    consultTrack,
                    BtmoServiceType.CONSULTATION,
                    "",
                    "$firstName $lastName".trim(),
                    firstName,
                    lastName,
                    phone,
                    "",
                    "",
                    "",
                    if (consultTrack == BtmoTrackType.ACADEMY) "آموزشگاه" else "هنرجو و متقاضی",
                    "",
                    ""
                )
                if (isAuthenticated) {
                    btmoFeedbackBanner = "درخواست مشاوره شما ثبت شد و به کارشناسان BTMO ارجاع گردید."
                    activeConsultTrack = null
                }
            }
        )
    }

    val playerEntry = activeVideoPlayer
    if (playerEntry != null) {
        Dialog(onDismissRequest = { activeVideoPlayer = null }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            com.example.ui.components.MokSafeDialogInsetsFrame(
                scrimAlpha = 0.50f,
                onDismissRequest = { activeVideoPlayer = null },
                outerHorizontalPadding = 16.dp,
                outerVerticalPadding = 12.dp
            ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = LuxuryBlack,
                border = BorderStroke(1.2.dp, MetallicGoldBrush),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MokText(
                        text = playerEntry.first,
                        style = MaterialTheme.typography.titleSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )
                    InlineNativeVideoPlayer(
                        videoUrl = playerEntry.second,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    )
                    OutlinedButton(
                        onClick = { activeVideoPlayer = null },
                        border = BorderStroke(1.dp, GoldLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText("بستن پخش‌کننده", color = GoldLight)
                    }
                }
            }
    }
        }
    }
}

@Composable
private fun BtmoDedicatedVideoCard(
    slotKey: String,
    title: String,
    videoUrl: String,
    coverUrl: String,
    isEditor: Boolean,
    isTitleLtr: Boolean = false,
    onPlayVideo: (title: String, url: String) -> Unit,
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit,
    onSaveVideoSlot: (newVideoUrl: String, newCoverUrl: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editableVideoUrl by remember(videoUrl) { mutableStateOf(videoUrl) }
    var editableCoverUrl by remember(coverUrl) { mutableStateOf(coverUrl) }
    var uploadStatus by remember { mutableStateOf("") }

    fun readUriBytes(uri: Uri, defaultExt: String, defaultMime: String): Triple<String, ByteArray, String>? {
        val mime = context.contentResolver.getType(uri) ?: defaultMime
        val name = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull().orEmpty().ifBlank { "btmo_${slotKey}_${System.currentTimeMillis()}.$defaultExt" }
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        return Triple(name, bytes, mime)
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { readUriBytes(uri, "mp4", "video/mp4") }
                if (loaded != null) {
                    val (fname, bytes, mime) = loaded
                    if (bytes.size > 50 * 1024 * 1024) {
                        uploadStatus = "حجم ویدئو نباید بیشتر از ۵۰ مگابایت باشد."
                    } else {
                        uploadStatus = "در حال بارگذاری ویدئو..."
                        onUploadMediaFile("btmo", fname, bytes, mime) { uploadedUrl ->
                            if (uploadedUrl.isNotBlank()) {
                                editableVideoUrl = uploadedUrl
                                onSaveVideoSlot(uploadedUrl, editableCoverUrl.trim())
                                uploadStatus = "ویدئو با موفقیت بارگذاری و ثبت شد."
                            } else {
                                uploadStatus = "بارگذاری ویدئو ناموفق بود؛ لطفاً دوباره تلاش کنید."
                            }
                        }
                    }
                } else {
                    uploadStatus = "خواندن فایل ویدئو ناموفق بود."
                }
            }
        }
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { readUriBytes(uri, "jpg", "image/jpeg") }
                if (loaded != null) {
                    val (fname, bytes, mime) = loaded
                    if (bytes.size > 10 * 1024 * 1024) {
                        uploadStatus = "حجم تصویر کاور نباید بیشتر از ۱۰ مگابایت باشد."
                    } else {
                        uploadStatus = "در حال بارگذاری تصویر کاور..."
                        onUploadMediaFile("btmo", fname, bytes, mime) { uploadedUrl ->
                            if (uploadedUrl.isNotBlank()) {
                                editableCoverUrl = uploadedUrl
                                onSaveVideoSlot(editableVideoUrl.trim(), uploadedUrl)
                                uploadStatus = "کاور با موفقیت بارگذاری و ثبت شد."
                            } else {
                                uploadStatus = "بارگذاری تصویر کاور ناموفق بود؛ لطفاً دوباره تلاش کنید."
                            }
                        }
                    }
                } else {
                    uploadStatus = "خواندن تصویر کاور ناموفق بود."
                }
            }
        }
    }

    val cleanUrl = videoUrl.trim()
    val hasPlayableVideo = cleanUrl.isNotBlank() && UrlUtils.isSafeWebUrl(cleanUrl)

    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("btmo_video_card_$slotKey"),
        borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MokText(
                text = title,
                fontFamily = if (isTitleLtr) CinzelFontFamily else null,
                style = if (isTitleLtr) {
                    MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr)
                } else {
                    MaterialTheme.typography.titleMedium
                },
                color = TextPrimary,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.testTag("btmo_video_title_$slotKey")
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(LuxuryBlack)
                    .testTag("btmo_video_display_$slotKey"),
                contentAlignment = Alignment.Center
            ) {
                if (coverUrl.isNotBlank()) {
                    AsyncImage(
                        model = coverUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_btmo_lobby),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (hasPlayableVideo) {
                    Surface(
                        onClick = { onPlayVideo(title, cleanUrl) },
                        shape = CircleShape,
                        color = LuxuryBlack.copy(alpha = 0.8f),
                        border = BorderStroke(1.4.dp, GoldLight)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayCircle,
                            contentDescription = "پخش ویدئوی $title",
                            tint = GoldLight,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(44.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LuxuryBlack.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Videocam, contentDescription = null, tint = GoldLight)
                            MokText(
                                text = "جایگاه اختصاصی ویدئوی $title",
                                style = MaterialTheme.typography.labelLarge,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
            }

            if (hasPlayableVideo) {
                LuxuryGoldButton(
                    onClick = { onPlayVideo(title, cleanUrl) },
                    darkStyle = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btmo_video_play_btn_$slotKey")
                ) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = LuxuryBlack)
                    Spacer(Modifier.width(8.dp))
                    MokText("پخش ویدئو", fontWeight = FontWeight.Normal)
                }
            }

            if (isEditor) {
                HorizontalDivider(color = DeepGold.copy(alpha = 0.25f))
                MokText(
                    text = "بخش آپلود و مدیریت ویدئوی $title",
                    style = MaterialTheme.typography.labelMedium,
                    color = ClassicalNavy,
                    fontWeight = FontWeight.Normal
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { videoPicker.launch("video/*") },
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btmo_video_upload_btn_$slotKey")
                    ) {
                        Icon(Icons.Default.VideoFile, contentDescription = null, tint = DarkBrown)
                        Spacer(Modifier.width(6.dp))
                        MokText("آپلود ویدئو", color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                    OutlinedButton(
                        onClick = {
                            coverPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btmo_cover_upload_btn_$slotKey")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = DarkBrown)
                        Spacer(Modifier.width(6.dp))
                        MokText("آپلود کاور", color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                }
                OutlinedTextField(
                    value = editableVideoUrl,
                    onValueChange = { editableVideoUrl = it },
                    label = { MokText("نشانی ویدئو ($title)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = editableCoverUrl,
                    onValueChange = { editableCoverUrl = it },
                    label = { MokText("نشانی تصویر کاور ($title)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onSaveVideoSlot(editableVideoUrl.trim(), editableCoverUrl.trim())
                        uploadStatus = "تغییرات ویدئوی $title ذخیره شد."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btmo_video_save_btn_$slotKey")
                ) {
                    MokText("ذخیره ویدئو", fontWeight = FontWeight.Normal)
                }
                if (uploadStatus.isNotBlank()) {
                    MokText(
                        text = uploadStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = TraditionalJade
                    )
                }
            }
        }
    }
}

@Composable
private fun JoinBtmoCenterDialog(
    initialApplicantName: String,
    initialPhone: String,
    isAuthenticated: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        centerName: String,
        applicantName: String,
        phone: String,
        cityOrAddress: String,
        details: String
    ) -> Unit
) {
    val sessionProfile = com.example.ui.components.LocalPortalSession.current
    val resolvedApplicantName = initialApplicantName.ifBlank { sessionProfile.displayName }
    val resolvedPhone = initialPhone.ifBlank { sessionProfile.phone }
    var centerName by remember { mutableStateOf("") }
    var applicantName by remember(resolvedApplicantName) { mutableStateOf(resolvedApplicantName) }
    var phone by remember(resolvedPhone) { mutableStateOf(resolvedPhone) }
    var cityOrAddress by remember(sessionProfile.resolvedCity) { mutableStateOf(sessionProfile.resolvedCity) }
    var details by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    MokSafeFormDialog(
        title = "درخواست پیوستن آموزشگاه یا مرکز به BTMO",
        headerColor = ClassicalNavy,
        onDismiss = onDismiss,
        dialogTestTag = "join_btmo_center_dialog",
        bodyTestTag = "join_btmo_center_body",
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = if (isAuthenticated) "ثبت درخواست پیوستن" else "ورود و ثبت درخواست",
                accentColor = ClassicalNavy,
                isSubmitting = false,
                onCancel = onDismiss,
                onSubmit = {
                    when {
                        centerName.trim().length < 2 -> errorMsg = "نام آموزشگاه یا مرکز معتبر وارد کنید."
                        applicantName.trim().length < 2 -> errorMsg = "نام مدیر یا متقاضی معتبر وارد کنید."
                        phone.trim().length < 7 -> errorMsg = "شماره تماس معتبر وارد کنید."
                        else -> {
                            onSubmit(
                                centerName.trim(),
                                applicantName.trim(),
                                phone.trim(),
                                cityOrAddress.trim(),
                                details.trim()
                            )
                        }
                    }
                },
                cancelTestTag = "join_btmo_cancel_btn",
                submitTestTag = "join_btmo_submit_btn"
            )
        }
    ) {
        MokText(
            text = "مشخصات آموزشگاه موسیقی یا مرکز آموزشی خود را برای بررسی و الحاق به شبکه BTMO ثبت کنید. اطلاعات پروفایل به‌صورت خودکار پر شده و تغییرات فقط در همین درخواست ذخیره می‌شوند.",
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary
        )
        OutlinedTextField(
            value = centerName,
            onValueChange = { centerName = it; errorMsg = null },
            label = { MokText("نام آموزشگاه یا مرکز آموزشی") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("join_btmo_center_name_input")
        )
        OutlinedTextField(
            value = applicantName,
            onValueChange = { applicantName = it; errorMsg = null },
            label = { MokText("نام و نام خانوادگی مدیر / متقاضی") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("join_btmo_applicant_name_input")
        )
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it; errorMsg = null },
            label = { MokText("شماره تماس") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("join_btmo_phone_input")
        )
        OutlinedTextField(
            value = cityOrAddress,
            onValueChange = { cityOrAddress = it },
            label = { MokText("شهر و نشانی مرکز") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("join_btmo_address_input")
        )
        OutlinedTextField(
            value = details,
            onValueChange = { details = it },
            label = { MokText("شرح فعالیت و مجوزها (اختیاری)") },
            minLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("join_btmo_details_input")
        )
        if (!isAuthenticated) {
            MokText(
                text = "برای ارسال نهایی درخواست، پس از زدن دکمه ثبت به صفحه ورود هدایت می‌شوید.",
                style = MaterialTheme.typography.labelSmall,
                color = ClassicalNavy
            )
        }
        if (errorMsg != null) {
            MokText(
                text = errorMsg!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun BtmoIntroVideoManagerDialog(
    initialConfig: BtmoShowcaseConfig,
    onDismiss: () -> Unit,
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit,
    onSaveShowcase: (BtmoShowcaseConfig) -> Unit,
    onPreviewVideo: (title: String, url: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember(initialConfig) {
        mutableStateOf(initialConfig.introVideoTitle.ifBlank { "ویدیوی معرفی رسمی BTMO" })
    }
    var videoUrl by remember(initialConfig) { mutableStateOf(initialConfig.introVideoUrl) }
    var coverUrl by remember(initialConfig) { mutableStateOf(initialConfig.introVideoCoverUrl) }
    var goalsText by remember(initialConfig) { mutableStateOf(initialConfig.goalsAndStructureText) }
    var isUploadingVideo by remember { mutableStateOf(false) }
    var isUploadingCover by remember { mutableStateOf(false) }
    var isPublished by remember(initialConfig) { mutableStateOf(initialConfig.introVideoUrl.isNotBlank()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    fun readUriBytes(uri: Uri): Triple<String, ByteArray, String>? {
        return try {
            val cr = context.contentResolver
            val mime = cr.getType(uri) ?: "application/octet-stream"
            var fileName = "btmo_media_${System.currentTimeMillis()}"
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) fileName = c.getString(idx) ?: fileName
                }
            }
            val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: return null
            Triple(fileName, bytes, mime)
        } catch (_: Exception) {
            null
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isUploadingVideo = true
        statusMessage = "در حال آپلود ویدیو..."
        scope.launch {
            val fileData = withContext(Dispatchers.IO) { readUriBytes(uri) }
            if (fileData == null || fileData.second.isEmpty()) {
                isUploadingVideo = false
                statusMessage = "خواندن فایل ویدیو ناموفق بود."
            } else {
                onUploadMediaFile("btmo", fileData.first, fileData.second, fileData.third) { uploadedUrl ->
                    isUploadingVideo = false
                    if (uploadedUrl.isNotBlank()) {
                        videoUrl = uploadedUrl
                        isPublished = true
                        statusMessage = "ویدیو با موفقیت آپلود شد."
                    } else {
                        statusMessage = "آپلود ویدیو ناموفق بود."
                    }
                }
            }
        }
    }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isUploadingCover = true
        statusMessage = "در حال آپلود تصویر کاور..."
        scope.launch {
            val fileData = withContext(Dispatchers.IO) { readUriBytes(uri) }
            if (fileData == null || fileData.second.isEmpty()) {
                isUploadingCover = false
                statusMessage = "خواندن تصویر کاور ناموفق بود."
            } else {
                onUploadMediaFile("btmo", fileData.first, fileData.second, fileData.third) { uploadedUrl ->
                    isUploadingCover = false
                    if (uploadedUrl.isNotBlank()) {
                        coverUrl = uploadedUrl
                        statusMessage = "تصویر کاور با موفقیت آپلود شد."
                    } else {
                        statusMessage = "آپلود تصویر کاور ناموفق بود."
                    }
                }
            }
        }
    }

    val busy = isUploadingVideo || isUploadingCover

    MokSafeFormDialog(
        title = "مدیریت ویدیوی معرفی رسمی BTMO",
        headerColor = ClassicalNavy,
        onDismiss = onDismiss,
        dismissEnabled = !busy,
        dialogTestTag = "btmo_intro_video_manager_dialog",
        bodyTestTag = "btmo_intro_video_manager_body",
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = "ذخیره و اعمال",
                accentColor = TraditionalJade,
                isSubmitting = busy,
                onCancel = onDismiss,
                onSubmit = {
                    val effectiveVideoUrl = if (isPublished) videoUrl.trim() else ""
                    onSaveShowcase(
                        initialConfig.copy(
                            introVideoTitle = title.trim(),
                            introVideoUrl = effectiveVideoUrl,
                            introVideoCoverUrl = coverUrl.trim(),
                            goalsAndStructureText = goalsText.trim()
                        )
                    )
                    onDismiss()
                },
                cancelTestTag = "btmo_intro_video_cancel_btn",
                submitTestTag = "btmo_intro_video_save_btn"
            )
        }
    ) {
        statusMessage?.let { msg ->
            val isErrorMsg = msg.contains("ناموفق") || msg.contains("خطا")
            val bannerAccent = if (isErrorMsg) MaterialTheme.colorScheme.error else TraditionalJade
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bannerAccent.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, bannerAccent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                MokText(msg, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.padding(10.dp))
            }
        }

        if (coverUrl.isNotBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = "پیش‌نمایش کاور",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { videoPicker.launch("video/*") },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = ClassicalNavy, contentColor = GoldLight),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btmo_pick_intro_video_btn")
            ) {
                Icon(Icons.Default.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                MokText(if (videoUrl.isBlank()) "انتخاب ویدیو" else "جایگزینی ویدیو", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                enabled = !busy,
                border = BorderStroke(1.dp, DeepGold),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btmo_pick_intro_cover_btn")
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                MokText("تصویر کاور", color = DeepGold, style = MaterialTheme.typography.labelMedium)
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { MokText("عنوان ویدیوی معرفی") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("btmo_intro_video_title_input")
        )
        OutlinedTextField(
            value = videoUrl,
            onValueChange = {
                videoUrl = it
                if (it.isNotBlank()) isPublished = true
            },
            label = { MokText("نشانی ویدیو (پس از آپلود یا لینک مستقیم)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("btmo_intro_video_url_input")
        )
        OutlinedTextField(
            value = coverUrl,
            onValueChange = { coverUrl = it },
            label = { MokText("نشانی کاور (اختیاری)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = goalsText,
            onValueChange = { goalsText = it },
            label = { MokText("توضیحات / اهداف و ساختار تکمیلی BTMO") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MokText("وضعیت انتشار ویدیو", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            androidx.compose.material3.Switch(
                checked = isPublished,
                onCheckedChange = { isPublished = it },
                modifier = Modifier.testTag("btmo_intro_video_publish_switch")
            )
        }

        if (videoUrl.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onPreviewVideo(title.ifBlank { "ویدیوی معرفی رسمی BTMO" }, videoUrl.trim()) },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = TraditionalJade)
                    Spacer(Modifier.width(4.dp))
                    MokText("پیش‌نمایش", color = TraditionalJade)
                }
                OutlinedButton(
                    onClick = {
                        videoUrl = ""
                        isPublished = false
                        statusMessage = "ویدیو پاک شد؛ برای اعمال نهایی «ذخیره و اعمال» را بزنید."
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("btmo_intro_video_delete_btn")
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(4.dp))
                    MokText("حذف ویدیو", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
