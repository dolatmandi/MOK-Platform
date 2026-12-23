package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AudioRoomAccessLevel
import com.example.data.model.AudioRoomItem
import com.example.data.model.ContactSettings
import com.example.data.model.ElevatorFloor
import com.example.data.model.MediaItem
import com.example.data.model.MusicEvent
import com.example.data.model.NotableMember
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.ui.components.AcousticWaveBannerOverlay
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.FloatingMusicalAtmosphere
import com.example.ui.components.LiveAudioRoomsSection
import com.example.ui.components.LoopingVideoBackground
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.OrganizationAtlasAngelsSection
import com.example.ui.components.RequestSubmissionDialog
import com.example.ui.components.SectionMembershipUserCard
import com.example.ui.components.StageSpotlightBackdrop
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.components.goldShimmerSweep
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar

/**
 * 1. Kermanshah Music Community Landing Page
 * STRICT RULE: Zero artists and zero featured Barg Rizan works on Landing!
 * Action-first conversion funnel: Banner -> Enter Community CTA -> Login/Register -> Guide/Band -> Collapsible Intro -> Support Guidance & Phone.
 */
@Composable
fun KermanshahLandingScreen(
    contactSettings: ContactSettings,
    onEnterCommunity: () -> Unit,
    onOpenWhereIsMyGuide: () -> Unit,
    onOpenSupport: () -> Unit,
    session: PortalAuthSession = PortalAuthSession(),
    onOpenRegister: (() -> Unit)? = null,
    onOpenLogin: (() -> Unit)? = null,
    onOpenOrgTracks: (() -> Unit)? = null,
    onOpenAboutBtmo: (() -> Unit)? = null,
    onOpenBand: (() -> Unit)? = null,
    onOpenHomeGuest: (() -> Unit)? = null
) {
    var expandedIntro by remember { mutableStateOf(false) }

    LoopingVideoBackground(
        videoResId = R.raw.bg_piano_mok,
        fallbackImageRes = R.drawable.bg_piano_mok_poster,
        contentDescription = "پس‌زمینه پیانو لابی تشکل‌های موسیقی کرمانشاه",
        testTagName = "landing_piano_video_bg",
        scrimBrush = Brush.verticalGradient(
            listOf(
                MokMidnight.copy(alpha = 0.64f),
                MokDeepNavy.copy(alpha = 0.56f),
                MokMidnight.copy(alpha = 0.88f)
            )
        )
    ) {
        FloatingMusicalAtmosphere(darkTheme = true)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Grand Concert Hall Poster Hero (Zero duplicate title inside top chip)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 780.dp)
                    .height(250.dp),
                shape = RoundedCornerShape(26.dp),
                color = MokMidnight,
                border = BorderStroke(1.6.dp, MetallicGoldBrush),
                shadowElevation = 10.dp
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_music_world),
                        contentDescription = "جهان زنده تشکل‌های موسیقی کرمانشاه",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    StageSpotlightBackdrop(
                        modifier = Modifier.fillMaxSize(),
                        primarySpotlight = GoldLight,
                        secondarySpotlight = StageBurgundy
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MokMidnight.copy(alpha = 0.25f),
                                        MokDeepNavy.copy(alpha = 0.50f),
                                        MokMidnight.copy(alpha = 0.94f)
                                    )
                                )
                            )
                    )
                    AcousticWaveBannerOverlay(
                        modifier = Modifier.matchParentSize(),
                        accentColor = GoldLight
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = GoldAccent,
                                modifier = Modifier.goldShimmerSweep()
                            ) {
                                MokText(
                                    text = "موسیقی کرمانشاه",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MokDeepNavy.copy(alpha = 0.92f),
                                border = BorderStroke(1.2.dp, MetallicGoldBrush)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.mok_logo),
                                        contentDescription = "لوگوی MOK",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                    )
                                    MokText(
                                        text = "MOK",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldLight,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MokText(
                                text = "به تشکلهای موسیقی کرمانشاه خوش آمدید",
                                style = MaterialTheme.typography.headlineSmall,
                                color = WarmWhite,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.testTag("landing_title")
                            )
                            MokText(
                                text = "«اینجا موسیقی فقط شنیده نمی‌شود؛ زندگی می‌شود.»",
                                style = MaterialTheme.typography.titleSmall,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.testTag("landing_living_quote")
                            )
                        }
                    }
                }
            }

            // Clean Primary Action under banner (Guest entry to Home)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LuxuryGoldButton(
                    onClick = onOpenHomeGuest ?: onEnterCommunity,
                    darkStyle = true,
                    height = 56.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .goldShimmerSweep()
                        .testTag("landing_go_home_btn")
                ) {
                    Icon(Icons.Default.GridView, contentDescription = null, tint = GoldAccent)
                    Spacer(Modifier.width(10.dp))
                    MokText("ورود آزاد به صفحه دسترسی‌ها (مهمان)", fontWeight = FontWeight.Normal)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = GoldAccent)
                }

                if (session.authenticated) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MokDeepNavy.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText(
                            text = "حساب فعال: ${session.displayName.ifBlank { session.username }} (${session.roleLabel})",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Collapsible Intro Card (concise by default, full details via expand toggle)
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 780.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MokText(
                        text = "شبکه‌ای از تشکل‌های مستقل موسیقی کرمانشاه برای ارتباط، معرفی و مشارکت آزاد.",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.testTag("landing_subtitle")
                    )
                    AnimatedVisibility(visible = expandedIntro) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MusicalRhythmDivider(accentColor = DeepGold)
                            MokText(
                                text = "در MOK هر تشکل، انجمن، دانشگاه و آموزشگاه هویت مستقل خود را حفظ می‌کند. می‌توانید آزادانه فعالیت‌ها، اجراها و رویدادها را مرور کنید و هر زمان خواستید عضو شوید.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DarkBrown.copy(alpha = 0.9f),
                                textAlign = TextAlign.Justify
                            )
                            if (onOpenAboutBtmo != null) {
                                OutlinedButton(
                                    onClick = onOpenAboutBtmo,
                                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("landing_about_btmo_btn")
                                ) {
                                    MokText("آشنایی با مرکز تخصصی و خدمات MOK", color = TextPrimary, fontWeight = FontWeight.Normal)
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { expandedIntro = !expandedIntro },
                            modifier = Modifier.testTag("landing_intro_toggle")
                        ) {
                            MokText(
                                text = if (expandedIntro) "بستن توضیحات" else "بیشتر / مطالعه کامل",
                                color = DeepGold,
                                fontWeight = FontWeight.Normal
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = if (expandedIntro) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = DeepGold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.testTag("landing_scroll_cue")
                        ) {
                            MokText(
                                text = "ادامه و پشتیبانی",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = DeepGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Reordered Support Block: Guidance First, Phone Action at Bottom
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                shape = RoundedCornerShape(20.dp),
                containerColor = MokDeepNavy.copy(alpha = 0.90f),
                borderStroke = BorderStroke(1.2.dp, MetallicGoldBrush)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MokText(
                        text = "پشتیبانی و راهنمایی",
                        style = MaterialTheme.typography.titleSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = contactSettings.supportText.ifBlank {
                            "برای راهنمایی مسیر عضویت یا طرح پرسش ابتدا وارد بخش پشتیبانی شوید و در صورت نیاز مستقیم تماس بگیرید."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmWhite.copy(alpha = 0.88f)
                    )
                    OutlinedButton(
                        onClick = onOpenSupport,
                        border = BorderStroke(1.4.dp, GoldLight),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = LuxuryBlack.copy(alpha = 0.72f),
                            contentColor = WarmWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("landing_contact_support_btn")
                    ) {
                        Icon(Icons.Default.SupportAgent, contentDescription = null, tint = GoldLight)
                        Spacer(Modifier.width(10.dp))
                        MokText(
                            text = "تماس با پشتیبانی (${contactSettings.primaryPhone})",
                            color = WarmWhite,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(Modifier.height(72.dp))
        }
    }
}

/**
 * 2. Community Onboarding Screen: 4 Direct Org Cards first, 2-step role clarity, and dynamic dropdown
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityOnboardingScreen(
    organizations: List<OrganizationItem>,
    selectedOrganizationId: String,
    onSelectOrganization: (OrganizationItem) -> Unit,
    onContinueWithoutOrg: () -> Unit,
    onOpenPositions: () -> Unit,
    onOpenOrgTracks: (() -> Unit)? = null,
    onSelectSectorTrack: ((String) -> Unit)? = null,
    onOpenBand: (() -> Unit)? = null,
    onGoHome: () -> Unit = onContinueWithoutOrg
) {
    var expanded by remember { mutableStateOf(false) }
    var expandedGuide by remember { mutableStateOf(false) }
    val selectedOrg = organizations.firstOrNull { it.id == selectedOrganizationId }
    var selectedText by remember(selectedOrg) {
        mutableStateOf(selectedOrg?.name ?: "تشکل موردنظر خود را انتخاب کنید")
    }

    val directSectors = remember {
        listOf(
            Triple("STUDENT_SCHOOL", "تشکل دانش‌آموزی", TraditionalJade),
            Triple("UNIVERSITY", "تشکل‌های دانشجویی", ClassicalNavy),
            Triple("CIVIC", "تشکل شهروندی", DeepGold),
            Triple("MUSICIANS", "تشکل نوازندگان و موزیسین‌های خارج از مجموعه", StageBurgundy)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(WarmWhite, CreamBg)))
    ) {
        FloatingMusicalAtmosphere(darkTheme = false)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Direct 4 Organization Category Cards FIRST
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MokText(
                        text = "خوش آمدید؛ بدون نیاز به عضویت وارد صفحه دسترسی‌ها شوید یا تشکل خود را برگزینید",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.testTag("onboarding_title")
                    )
                    MokText(
                        text = "حالت مهمان / مشاهده‌کننده: مرور آزاد اجراها و بخش‌ها بدون ثبت‌نام • حالت عضو: پیگیری خدمات تخصصی و تشکل‌ها",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepGold
                    )
                    LuxuryGoldButton(
                        onClick = onGoHome,
                        darkStyle = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_go_home_btn")
                    ) {
                        Icon(Icons.Default.GridView, contentDescription = null, tint = GoldAccent)
                        Spacer(Modifier.width(8.dp))
                        MokText("بازگشت مستقیم به صفحه دسترسی‌ها (مهمان)", fontWeight = FontWeight.Normal)
                    }
                    directSectors.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { (key, title, accent) ->
                                Surface(
                                    onClick = {
                                        if (onSelectSectorTrack != null) onSelectSectorTrack(key)
                                        else onOpenOrgTracks?.invoke() ?: onOpenPositions()
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = accent.copy(alpha = 0.12f),
                                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(64.dp)
                                        .testTag("onboarding_sector_$key")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        MokText(
                                            text = title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Normal,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Simple 2-Step Role Clarity ("شنونده و علاقه‌مند" vs "فعال در موسیقی")
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MokText(
                        text = "انتخاب سریع بر اساس نقش شما",
                        style = MaterialTheme.typography.titleSmall,
                        color = DeepGold,
                        fontWeight = FontWeight.Normal
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenPositions,
                            border = BorderStroke(1.2.dp, TraditionalJade),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("onboarding_role_listener_btn")
                        ) {
                            MokText("علاقه‌مند و شنونده", color = TraditionalJade, fontWeight = FontWeight.Normal, maxLines = 1)
                        }
                        Button(
                            onClick = { onOpenBand?.invoke() ?: onOpenPositions() },
                            colors = ButtonDefaults.buttonColors(containerColor = ClassicalNavy, contentColor = WarmWhite),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("onboarding_role_active_btn")
                        ) {
                            MokText("فعال در موسیقی", fontWeight = FontWeight.Normal, maxLines = 1)
                        }
                    }
                }
            }

            // 3. Direct Dynamic Organization Picker
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MokText(
                        text = "ورود مستقیم به صفحه یک تشکل یا ادامه آزاد",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_org_dropdown")
                    ) {
                        OutlinedTextField(
                            value = selectedText,
                            onValueChange = {},
                            readOnly = true,
                            label = { MokText("تشکل موردنظر خود را انتخاب کنید") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            organizations.filter { it.active }.forEach { org ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            MokText(org.name, fontWeight = FontWeight.Normal, color = TextPrimary)
                                            MokText(org.categoryType, style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                        }
                                    },
                                    onClick = {
                                        selectedText = org.name
                                        expanded = false
                                        onSelectOrganization(org)
                                    },
                                    modifier = Modifier.testTag("onboarding_org_option_${org.id}")
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    MokText(
                                        text = "هنوز عضو هیچ تشکلی نیستم",
                                        fontWeight = FontWeight.Normal,
                                        color = DeepGold
                                    )
                                },
                                onClick = {
                                    selectedText = "هنوز عضو هیچ تشکلی نیستم"
                                    expanded = false
                                    onContinueWithoutOrg()
                                },
                                modifier = Modifier.testTag("onboarding_no_org_option")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LuxuryGoldButton(
                            onClick = {
                                if (selectedOrg != null) onSelectOrganization(selectedOrg)
                                else onOpenPositions()
                            },
                            darkStyle = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_continue_btn")
                        ) {
                            MokText(
                                text = if (selectedOrg != null) "ورود به صفحه تشکل" else "مشاهده جایگاه‌ها",
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    if (onOpenOrgTracks != null) {
                        LuxuryGoldButton(
                            onClick = onOpenOrgTracks,
                            darkStyle = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_org_tracks_btn")
                        ) {
                            MokText("جزئیات کامل ۴ گروه تشکل‌ها", fontWeight = FontWeight.Normal)
                        }
                    }

                    OutlinedButton(
                        onClick = onContinueWithoutOrg,
                        border = BorderStroke(1.2.dp, DeepGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("onboarding_not_member_btn")
                    ) {
                        MokText("هنوز عضو هیچ تشکلی نیستم — ورود آزاد به خانه", color = TextPrimary, fontWeight = FontWeight.Normal)
                    }

                    AnimatedVisibility(visible = expandedGuide) {
                        MokText(
                            text = "اگر عضو یکی از انجمن‌ها، دانشگاه‌ها یا آموزشگاه‌های موسیقی کرمانشاه هستید، تشکل خود را انتخاب کنید؛ در غیر این صورت می‌توانید آزادانه بخش‌ها و جایگاه‌ها را ببینید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { expandedGuide = !expandedGuide },
                        modifier = Modifier.testTag("onboarding_intro_toggle")
                    ) {
                        MokText(
                            text = if (expandedGuide) "بستن توضیحات" else "بیشتر / مطالعه کامل",
                            color = DeepGold,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
            Spacer(Modifier.height(72.dp))
        }
    }
}

/**
 * 3. Dedicated Independent Organization Detail Screen (supports Multi-Membership + Guest Guard)
 */
@Composable
fun OrganizationDetailScreen(
    organization: OrganizationItem?,
    session: PortalAuthSession,
    onSubmitMembershipRequest: (userName: String, phone: String, requestType: String, targetTitle: String, description: String, orgId: String) -> Unit,
    onBackToOnboarding: () -> Unit,
    memberships: List<OrganizationMembershipItem> = emptyList(),
    events: List<MusicEvent> = emptyList(),
    mediaItems: List<MediaItem> = emptyList(),
    onRequestDirectMembership: ((trackKey: String, subUnit: String) -> Unit)? = null,
    onRequireAuth: (() -> Unit)? = null,
    onOpenPrograms: (() -> Unit)? = null,
    onOpenMedia: ((String) -> Unit)? = null,
    onBackToOrgTracks: (() -> Unit)? = null,
    products: List<com.example.data.model.ProductItem> = emptyList(),
    onOpenProduct: (String) -> Unit = {},
    notableMembers: List<NotableMember> = emptyList(),
    onUploadMemberPhoto: (
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit,
        onFallbackLocal: () -> Unit
    ) -> Unit = { _, _, _, _, onFallback -> onFallback() },
    onRegisterOrgMemberInGazette: (
        firstName: String,
        lastName: String,
        instrument: String,
        description: String,
        organizationName: String,
        trackType: String,
        photoUrl: String,
        onSuccess: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, onDone -> onDone() },
    sectionMembership: SectionMembershipItem? = null,
    audioRooms: List<AudioRoomItem> = emptyList(),
    onRequestSectionMembership: (note: String) -> Unit = {},
    onJoinAudioRoom: (roomId: String) -> Unit = {},
    onCreateAudioRoom: (title: String, description: String, accessLevel: AudioRoomAccessLevel) -> Unit = { _, _, _ -> },
    onSaveNotableMember: ((NotableMember) -> Unit)? = null,
    onDeleteNotableMember: ((String) -> Unit)? = null
) {
    var showMembershipDialog by remember { mutableStateOf(false) }

    if (organization == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            LuxuryGoldButton(onClick = onBackToOnboarding, darkStyle = true) {
                MokText("بازگشت به انتخاب تشکل")
            }
        }
        return
    }

    val orgMemberships = memberships.filter { it.organizationId == organization.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(com.example.ui.theme.mokScreenBackgroundFallback()),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = TraditionalJade,
                backgroundImageRes = R.drawable.img_btmo_corridor
            ) {
                Surface(shape = RoundedCornerShape(12.dp), color = GoldAccent) {
                    MokText(
                        text = "${organization.categoryType} مستقل در شبکه MOK",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                MokText(
                    text = organization.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = WarmWhite,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = organization.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.90f)
                )
                if (orgMemberships.isNotEmpty()) {
                    orgMemberships.forEach { m ->
                        val statusFa = com.example.data.model.OrganizationMembershipStatus.labelFa(m.status)
                        val codePart = if (m.status.equals("APPROVED", ignoreCase = true) && m.oneTimeCode.isNotBlank()) {
                            " • کد تأیید: ${m.oneTimeCode}"
                        } else ""
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = TraditionalJade.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, GoldLight)
                        ) {
                            MokText(
                                text = "عضویت شما: ${m.trackKey}${if (m.subUnit.isNotBlank()) " (${m.subUnit})" else ""} • $statusFa$codePart",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText("آشنایی کامل با ${organization.shortTitle}", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText("• مناسب چه افرادی؟ علاقه‌مندان، هنرجویان و فعالان مرتبط با ${organization.categoryType}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    MokText("• چه کسانی می‌توانند وارد شوند؟ عضویت عمومی برای علاقه‌مندان و مسیر تخصصی برای اعضای واجد شرایط (با امکان عضویت هم‌زمان در چند تشکل)", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    MusicalRhythmDivider(accentColor = TraditionalJade)
                    MokText("فعالیت‌ها و امکانات", style = MaterialTheme.typography.titleSmall, color = DeepGold, fontWeight = FontWeight.Normal)
                    MokText(organization.activities.ifBlank { "اجراهای دوره‌ای، هم‌نوازی تخصصی و برنامه‌های مشترک" }, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    MokText(organization.services.ifBlank { "هماهنگی تمرین، معرفی اعضا و ارتباط با شبکه تشکل‌های کرمانشاه" }, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    MusicalRhythmDivider(accentColor = DeepGold)
                    MokText("تفاوت و نحوه عضویت", style = MaterialTheme.typography.titleSmall, color = DeepGold, fontWeight = FontWeight.Normal)
                    MokText("این تشکل هویت مستقل خود را حفظ می‌کند و عضویت از طریق دکمه‌های همین صفحه ثبت و پیگیری می‌شود.", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    MokText(organization.contactInfo.ifBlank { "دبیرخانه تشکل و پشتیبانی MOK" }, style = MaterialTheme.typography.bodySmall, color = DeepGold)
                }
            }
        }

        if (events.isNotEmpty() || mediaItems.isNotEmpty()) {
            item {
                BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MokText("رویدادها و آثار مرتبط", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                        events.take(2).forEach { ev ->
                            MokText("• ${ev.title} (${ev.dateText})", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                        if (onOpenPrograms != null && events.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onOpenPrograms,
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { MokText("مشاهده رویدادها و برنامه‌ها", color = TextPrimary) }
                        }
                        if (onOpenMedia != null && mediaItems.isNotEmpty()) {
                            val firstMedia = mediaItems.first()
                            OutlinedButton(
                                onClick = { onOpenMedia(firstMedia.id) },
                                border = BorderStroke(1.dp, TraditionalJade),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { MokText("تماشای نمونه اثر: ${firstMedia.title}", color = TraditionalJade) }
                        }
                    }
                }
            }
        }

        val orgProducts = products.filter {
            it.active && it.published && it.ownerType.equals("ORG", true) && it.ownerId == organization.id
        }
        if (orgProducts.isNotEmpty()) {
            item {
                MokText(
                    text = "محصولات و خدمات ${organization.shortTitle}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
            items(orgProducts, key = { it.id }) { prod ->
                ProductPreviewCard(product = prod, onOpenProduct = onOpenProduct)
            }
        }

        item {
            OrganizationAtlasAngelsSection(
                organizationName = organization.name,
                notableMembers = notableMembers,
                currentUserName = session.displayName,
                canManageCards = session.canManageNotableMemberCards,
                onUploadPhoto = onUploadMemberPhoto,
                onRegisterMember = onRegisterOrgMemberInGazette,
                onSaveMember = onSaveNotableMember,
                onDeleteMember = onDeleteNotableMember
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LuxuryGoldButton(
                    onClick = {
                        if (!session.authenticated && onRequireAuth != null) {
                            onRequireAuth()
                        } else {
                            if (onRequestDirectMembership != null) {
                                onRequestDirectMembership(session.position.key, "")
                            } else {
                                showMembershipDialog = true
                            }
                        }
                    },
                    darkStyle = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("org_membership_request_btn")
                ) {
                    Icon(Icons.Default.HowToReg, contentDescription = null, tint = GoldAccent)
                    Spacer(Modifier.width(8.dp))
                    MokText(
                        text = if (orgMemberships.isNotEmpty()) {
                            "افزودن یا به‌روزرسانی عضویت در ${organization.shortTitle}"
                        } else {
                            "عضویت یا درخواست عضویت در ${organization.shortTitle}"
                        },
                        fontWeight = FontWeight.Normal
                    )
                }

                if (onRequestDirectMembership != null) {
                    OutlinedButton(
                        onClick = {
                            if (!session.authenticated && onRequireAuth != null) {
                                onRequireAuth()
                            } else {
                                showMembershipDialog = true
                            }
                        },
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        MokText("ارسال معرفی‌نامه و توضیحات عضویت", color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                }

                OutlinedButton(
                    onClick = { onBackToOrgTracks?.invoke() ?: onBackToOnboarding() },
                    border = BorderStroke(1.dp, TraditionalJade),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("org_detail_back_to_tracks_btn")
                ) {
                    MokText("بازگشت به صفحه انتخاب تشکل", color = TraditionalJade, fontWeight = FontWeight.Normal)
                }
            }
        }

        item {
            SectionMembershipUserCard(
                sectionType = SectionType.ORGANIZATION,
                sectionId = organization.id,
                sectionTitle = organization.name,
                portalSession = session,
                membership = sectionMembership,
                onRequireAuth = { onRequireAuth?.invoke() },
                onRequestMembership = onRequestSectionMembership
            )
        }

        item {
            LiveAudioRoomsSection(
                sectionType = SectionType.ORGANIZATION,
                sectionId = organization.id,
                sectionTitle = organization.name,
                portalSession = session,
                rooms = audioRooms,
                currentSectionStatus = sectionMembership?.status,
                legacySectionActive = orgMemberships.any { it.status.equals("APPROVED", ignoreCase = true) },
                onRequireAuth = { onRequireAuth?.invoke() },
                onJoinRoom = onJoinAudioRoom,
                onCreateRoom = onCreateAudioRoom
            )
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showMembershipDialog) {
        RequestSubmissionDialog(
            title = "درخواست عضویت در ${organization.name}",
            requestType = "MEMBERSHIP",
            targetTitle = organization.name,
            defaultName = session.displayName,
            onDismiss = { showMembershipDialog = false },
            onSubmit = { name, phone, type, target, desc ->
                onSubmitMembershipRequest(name, phone, type, target, desc, organization.id)
            }
        )
    }
}


