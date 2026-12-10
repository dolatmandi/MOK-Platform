package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Artist
import com.example.data.model.ChatMessage
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubSubscriptionConfig
import com.example.data.model.ContactSettings
import com.example.data.model.GenreClub
import com.example.data.model.InstrumentHouse
import com.example.data.model.MediaItem
import com.example.data.model.MokSpaceMappings
import com.example.data.model.MusicEvent
import com.example.data.model.PortalAuthSession
import com.example.data.model.SpaceArchiveComment
import com.example.data.model.SpacePieceProposal
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.Venue
import com.example.ui.components.ArtistDirectoryAndProfileSection
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.ClubNineStageRequestCard
import com.example.ui.components.ClubTrainingAndLogisticsCards
import com.example.ui.components.clubVideoArchiveAndCommentsSection
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.SpaceDiscussionPreviewCard
import com.example.ui.components.SpacePieceProposalsSection
import com.example.ui.components.SubmitPieceProposalDialog
import com.example.ui.components.buildUnifiedSpaceProfiles
import com.example.ui.components.clubAccentForGenre
import com.example.ui.components.clubHeroDrawableForKey
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar

@Composable
fun ClubSubscriptionDetailScreen(
    venue: Venue,
    events: List<MusicEvent> = emptyList(),
    portalSession: PortalAuthSession = PortalAuthSession(),
    clubConfig: ClubSubscriptionConfig? = null,
    currentMembership: SpaceSubscriptionMember? = null,
    userRequests: List<ClubExecutiveRequest> = emptyList(),
    contactSettings: ContactSettings,
    onRequireAuth: () -> Unit = {},
    onOpenClubChat: (Venue) -> Unit = {},
    onSubmitSubscriptionRequest: (paymentReference: String, notes: String) -> Unit = { _, _ -> },
    onSubmitExecutiveRequest: (
        requestKind: String,
        title: String,
        preferredVenueCity: String,
        equipmentNeeds: String,
        needsFilming: Boolean,
        description: String
    ) -> Unit = { _, _, _, _, _, _ -> },
    onOpenEvent: (String) -> Unit = {},
    onOpenContact: () -> Unit = {},
    chatPreviewMessages: List<ChatMessage> = emptyList(),
    clubMediaPreview: List<MediaItem> = emptyList(),
    onOpenVideo: (String) -> Unit = {},
    artists: List<Artist> = emptyList(),
    houses: List<InstrumentHouse> = emptyList(),
    clubs: List<GenreClub> = emptyList(),
    activeMembers: List<SpaceSubscriptionMember> = emptyList(),
    pieceProposals: List<SpacePieceProposal> = emptyList(),
    archiveComments: List<SpaceArchiveComment> = emptyList(),
    onSubmitPieceProposal: (title: String, style: String, needed: List<String>, sheetUrl: String, desc: String) -> Unit = { _, _, _, _, _ -> },
    onToggleProposalInterest: (String) -> Unit = {},
    onFormProposalGroup: (SpacePieceProposal) -> Unit = {},
    onSubmitGroupExecutiveRequest: ((
        requestKind: String,
        title: String,
        ensembleName: String,
        groupMembersSummary: String,
        neededInstruments: String,
        preferredVenueCity: String,
        equipmentNeeds: String,
        needsFilming: Boolean,
        description: String,
        linkedProposalId: String
    ) -> Unit)? = null,
    onAddArchiveComment: (mediaId: String, body: String, parentCommentId: String) -> Unit = { _, _, _ -> },
    onToggleArchiveCommentLike: (String) -> Unit = {},
    onDeleteArchiveComment: (String) -> Unit = {},
    onOpenArtistPage: (String) -> Unit = {},
    onOpenLinkedHouse: (String) -> Unit = {},
    onOpenLinkedClub: (String) -> Unit = {},
    onOpenInAppUrl: (String, String) -> Unit = { _, _ -> }
) {
    var showPaymentDialog by remember { mutableStateOf(false) }
    var requestDialogKind by remember { mutableStateOf<String?>(null) }
    var showProposalDialog by remember { mutableStateOf(false) }
    var prefillProposal by remember { mutableStateOf<SpacePieceProposal?>(null) }

    val effectiveStatus = currentMembership?.effectiveStatus() ?: "NONE"
    val isActiveMember = currentMembership?.isSubscriptionActive() == true
    val isPending = effectiveStatus == "PENDING_APPROVAL" || effectiveStatus == "PENDING_PAYMENT"
    val isExpired = effectiveStatus == "EXPIRED"
    val canAccessChat = isActiveMember || portalSession.isAdminSession || portalSession.isAngelsApproved

    val stageAccent = clubAccentForGenre(venue.genreKey.ifBlank { venue.id })
    val heroDrawableRes = clubHeroDrawableForKey(venue.genreKey.ifBlank { venue.id })
    val capacityCount = clubConfig?.capacityCount ?: 0
    val capacityDisplay = if (capacityCount > 0) {
        "${JalaliCalendar.toPersianDigits(capacityCount.toString())} نفر"
    } else {
        "— نفر"
    }
    val durationDays = (clubConfig?.durationDays ?: 30).coerceIn(1, 365)
    val feeDisplay = clubConfig?.monthlyFeeText?.trim()?.ifBlank { "در انتظار اعلام توسط مدیریت" }
        ?: "در انتظار اعلام توسط مدیریت"
    val cardDisplay = clubConfig?.cardNumber?.trim()?.ifBlank { "شماره کارت توسط مدیریت تنظیم می‌شود" }
        ?: "شماره کارت توسط مدیریت تنظیم می‌شود"
    val accountHolderDisplay = clubConfig?.accountHolderName?.trim()?.ifBlank { "تعیین‌شده توسط مدیریت" }
        ?: "تعیین‌شده توسط مدیریت"
    val contactDisplay = clubConfig?.contactMethod?.trim()?.ifBlank {
        contactSettings.primaryPhone.ifBlank { "پشتیبانی سامانه MOK" }
    } ?: contactSettings.primaryPhone.ifBlank { "پشتیبانی سامانه MOK" }

    val clubWelcomeSummary = clubWelcomeForGenre(venue)
    val clubRequests = userRequests.filter {
        MokSpaceMappings.matchesSameClub(it.clubId, venue.id) || it.clubTitle == venue.name
    }
    val clubProposals = pieceProposals.filter {
        it.spaceType.equals("CLUB", ignoreCase = true) &&
            MokSpaceMappings.matchesSameClub(it.spaceId, venue.id)
    }
    val clubProfiles = buildUnifiedSpaceProfiles(
        artists = artists,
        activeMembers = activeMembers,
        houses = houses,
        clubs = clubs,
        mediaItems = clubMediaPreview,
        filterClubId = venue.id
    )

    val publishedFromRequests = clubRequests.mapNotNull { it.publishedVideoMediaId.takeIf { id -> id.isNotBlank() } }.toSet()
    val clubArchiveVideos = clubMediaPreview.filter { media ->
        media.approved && media.active && (
            media.id in publishedFromRequests ||
                MokSpaceMappings.matchesSameClub(media.categoryId, venue.id) ||
                MokSpaceMappings.matchesSameClub(media.genreTag, venue.id) ||
                (venue.name.isNotBlank() && media.genreTag.contains(venue.name, ignoreCase = true))
            )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .testTag("club_subscription_detail_${venue.id}"),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. تصویر شاخص و معرفی کوتاه کلوب
        item {
            BetmoSectionHeroCard(
                modifier = Modifier.widthIn(max = 760.dp),
                accentColor = stageAccent,
                backgroundImageRes = heroDrawableRes
            ) {
                if (venue.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = venue.imageUrl,
                        contentDescription = venue.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Image(
                        painter = painterResource(id = heroDrawableRes),
                        contentDescription = venue.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                BetmoAccentBadge(
                    text = venue.styles.ifBlank { "جامعه تخصصی موسیقی MOK" },
                    accentColor = stageAccent
                )
                Text(
                    text = venue.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = clubWelcomeSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite
                )
            }
        }

        // ظرفیت و هدف کلوب
        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .testTag("club_capacity_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.dp, stageAccent.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Groups, contentDescription = null, tint = stageAccent)
                            Text(
                                text = "ظرفیت پذیرش ${venue.name}",
                                style = MaterialTheme.typography.titleSmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "شبکه‌سازی هم‌سبکان، پیشنهاد قطعه و تشکیل گروه‌های اجرایی",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown.copy(alpha = 0.78f)
                        )
                    }
                    Surface(
                        color = stageAccent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, stageAccent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = capacityDisplay,
                            style = MaterialTheme.typography.titleMedium,
                            color = stageAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // خلاصه چرخه حمایتی MOK (بدون متن‌های تکراری و تبلیغاتی)
        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .testTag("club_mission_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.dp, DeepGold.copy(alpha = 0.42f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "۱. معرفی جامعه تخصصی ${venue.name}",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "هنرمندان این سبک در این کلوب یکدیگر را پیدا می‌کنند، روی نت و قطعه هم‌فکری می‌کنند، گروه می‌سازند و اجرای خود را با پشتیبانی MOK روی صحنه می‌برند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.88f)
                    )
                    Surface(
                        color = FestivalAmber.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "هماهنگی تالار، تجهیزات صوتی و فیلم‌برداری پس از بررسی مدیریت کلوب، آماده‌سازی و تأیید ظرفیت انجام می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // 2. نمایش هنرمندان و اعضا با جستجو و فیلتر ساز/تخصص و پروفایل اختصاصی
        item {
            Box(Modifier.widthIn(max = 760.dp)) {
                ArtistDirectoryAndProfileSection(
                    title = "۲. هنرمندان و اعضای ${venue.name}",
                    profiles = clubProfiles,
                    emptyMessage = "هنوز هنرمند یا عضو تأییدشده‌ای برای این کلوب ثبت نشده است.",
                    accentColor = stageAccent,
                    testTagPrefix = "club_${venue.id}",
                    onOpenFullArtistPage = onOpenArtistPage,
                    onOpenLinkedHouse = onOpenLinkedHouse,
                    onOpenLinkedClub = onOpenLinkedClub
                )
            }
        }

        // 3. فضای گفت‌وگو و چت + پیش‌نمایش محدود / پنل اعضای فعال + ۶. درخواست اجرا
        if (!isActiveMember) {
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .testTag("club_limited_preview_card"),
                    shape = RoundedCornerShape(18.dp),
                    borderStroke = BorderStroke(1.dp, Color(0xFF9C2B2E).copy(alpha = 0.35f))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "۳. گفت‌وگو و پیش‌نمایش کلوب",
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF9C2B2E))
                        }
                        Text(
                            text = "برای ارسال پیام، اشتراک‌گذاری نت و ارسال درخواست اجرای گروهی، عضویت کلوب را از بخش پایین فعال کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown.copy(alpha = 0.85f)
                        )
                        SpaceDiscussionPreviewCard(
                            title = "بریده گفت‌وگوی ${venue.name}",
                            subtitle = "تبادل نت، فایل‌های تمرین و هماهنگی گروه‌ها",
                            recentMessages = chatPreviewMessages,
                            canEnterChat = canAccessChat,
                            lockedReason = if (canAccessChat) "" else "ارسال پیام و فایل پس از فعال‌سازی عضویت باز می‌شود.",
                            buttonLabel = if (portalSession.isAdminSession) "ورود مدیریتی به گفت‌وگوی کلوب" else "ورود به گفت‌وگوی کلوب",
                            accentColor = stageAccent,
                            testTagPrefix = "club_preview_${venue.id}",
                            onOpenChat = { onOpenClubChat(venue) }
                        )
                        if (events.isNotEmpty()) {
                            events.take(2).forEach { ev ->
                                OutlinedButton(
                                    onClick = { onOpenEvent(ev.id) },
                                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("${ev.title} • ${ev.dateText}", color = DarkBrown)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .testTag("club_active_member_card"),
                    shape = RoundedCornerShape(18.dp),
                    borderStroke = BorderStroke(1.2.dp, TraditionalJade.copy(alpha = 0.55f))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = TraditionalJade)
                            Text(
                                text = "۳ و ۶. گفت‌وگوی فعال و درخواست اجرای گروهی ${venue.name}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TraditionalJade,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (chatPreviewMessages.isNotEmpty()) {
                            val lastMsg = chatPreviewMessages.last()
                            Surface(
                                color = WarmWhite,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "آخرین پیام (${lastMsg.senderName}): ${lastMsg.text.ifBlank { lastMsg.attachmentName }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Button(
                            onClick = { onOpenClubChat(venue) },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("club_enter_chat_btn")
                        ) {
                            Icon(Icons.Default.Forum, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("ورود به گفت‌وگوی اختصاصی و ارسال نت (${venue.name})", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LuxuryGoldButton(
                                onClick = {
                                    prefillProposal = null
                                    requestDialogKind = "EXECUTION"
                                },
                                darkStyle = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("club_submit_exec_btn")
                            ) {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("درخواست اجرای گروهی", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    prefillProposal = null
                                    requestDialogKind = "MUSIC_IDEA"
                                },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("club_submit_idea_btn")
                            ) {
                                Icon(Icons.Default.Lightbulb, contentDescription = null, tint = DeepGold)
                                Spacer(Modifier.width(4.dp))
                                Text("ثبت ایده موسیقی", color = DarkBrown, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (clubRequests.isNotEmpty()) {
                            HorizontalDivider(color = DeepGold.copy(alpha = 0.25f))
                            Text(
                                text = "۶. پیگیری ۹ مرحله‌ای درخواست‌های اجرا",
                                style = MaterialTheme.typography.titleSmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("club_requests_tracker")
                            )
                            clubRequests.forEach { req ->
                                ClubNineStageRequestCard(
                                    request = req,
                                    accentColor = stageAccent,
                                    onOpenPublishedVideo = onOpenVideo
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4 و 5. پیشنهاد قطعات موسیقی، اعلام علاقه‌مندی و تشکیل گروه اجرایی
        item {
            Box(Modifier.widthIn(max = 760.dp)) {
                SpacePieceProposalsSection(
                    sectionTitle = "۴ و ۵. پیشنهاد قطعات و تشکیل گروه‌های اجرایی",
                    sectionSubtitle = "قطعه پیشنهاد دهید، سازهای موردنیاز را مشخص کنید، با علاقه‌مندان گروه تشکیل دهید و درخواست اجرای گروهی به MOK بفرستید.",
                    proposals = clubProposals,
                    currentUserId = portalSession.userId,
                    canInteract = isActiveMember || portalSession.isAdminSession,
                    accentColor = stageAccent,
                    testTagPrefix = "club_${venue.id}",
                    onOpenProposalDialog = {
                        if (!portalSession.authenticated) onRequireAuth()
                        else showProposalDialog = true
                    },
                    onToggleInterest = { pid ->
                        if (!portalSession.authenticated) onRequireAuth()
                        else onToggleProposalInterest(pid)
                    },
                    onFormGroup = { prop ->
                        if (!portalSession.authenticated) onRequireAuth()
                        else onFormProposalGroup(prop)
                    },
                    onSubmitGroupPerformance = { prop ->
                        if (!portalSession.authenticated) {
                            onRequireAuth()
                        } else {
                            prefillProposal = prop
                            requestDialogKind = "EXECUTION"
                        }
                    },
                    onOpenSheetUrl = onOpenInAppUrl
                )
            }
        }

        // 7 و 8. آموزش و پشتیبانی تیم MOK + هماهنگی تالار و تجهیزات
        item {
            Column(
                modifier = Modifier.widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ClubTrainingAndLogisticsCards(
                    requests = clubRequests,
                    accentColor = stageAccent
                )
            }
        }

        // 9 و 10. آرشیو فیلم اجراهای برگزارشده کلوب + ثبت نظر، پاسخ و پسندیدن نظرات
        clubVideoArchiveAndCommentsSection(
            clubId = venue.id,
            clubTitle = venue.name,
            archiveVideos = clubArchiveVideos,
            comments = archiveComments,
            currentUserId = portalSession.userId,
            isAdmin = portalSession.isAdminSession,
            accentColor = stageAccent,
            onOpenVideo = onOpenVideo,
            onAddComment = { mediaId, body, parentId ->
                if (!portalSession.authenticated) onRequireAuth()
                else onAddArchiveComment(mediaId, body, parentId)
            },
            onToggleLikeComment = { commentId ->
                if (!portalSession.authenticated) onRequireAuth()
                else onToggleArchiveCommentLike(commentId)
            },
            onDeleteComment = onDeleteArchiveComment
        )

        // کارت اشتراک کلوب
        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .testTag("club_subscription_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.7f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "عضویت در جامعه کلوب",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = venue.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        SpaceMembershipStatusPill(
                            membership = currentMembership,
                            isAdmin = portalSession.isAdminSession,
                            modifier = Modifier.testTag("club_membership_status_pill")
                        )
                    }

                    HorizontalDivider(color = DeepGold.copy(alpha = 0.25f))

                    SubscriptionInfoRow(label = "مبلغ اشتراک ماهانه ($durationDays روز):", value = feeDisplay)
                    SubscriptionInfoRow(label = "شماره کارت جهت واریز:", value = cardDisplay)
                    SubscriptionInfoRow(label = "نام صاحب حساب:", value = accountHolderDisplay)
                    SubscriptionInfoRow(label = "راه ارتباطی / پیگیری:", value = contactDisplay)

                    if (isActiveMember && currentMembership != null) {
                        val expiryText = if (currentMembership.expiresAtEpochMs > 0L) {
                            JalaliCalendar.formatEpochJalaliDate(currentMembership.expiresAtEpochMs)
                        } else {
                            "—"
                        }
                        val remaining = currentMembership.remainingDays()
                        Surface(
                            color = TraditionalJade.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TraditionalJade)
                                Text(
                                    text = "اشتراک فعال است • اعتبار تا $expiryText (${JalaliCalendar.toPersianDigits(remaining.toString())} روز باقی‌مانده)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else if (isPending) {
                        Surface(
                            color = FestivalAmber.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "درخواست عضویت شما ثبت شده و در انتظار تأیید مدیریت است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else if (isExpired) {
                        Surface(
                            color = Color(0xFF9C2B2E).copy(alpha = 0.10f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF9C2B2E).copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "اعتبار اشتراک یک‌ماهه شما به پایان رسیده است. برای دسترسی کامل، تمدید کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF7A1C1F),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (!isActiveMember) {
                        LuxuryGoldButton(
                            onClick = {
                                if (!portalSession.authenticated) onRequireAuth()
                                else showPaymentDialog = true
                            },
                            darkStyle = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("club_subscribe_btn")
                        ) {
                            Icon(Icons.Default.CreditCard, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    isExpired -> "تمدید اشتراک ماهانه"
                                    isPending -> "ثبت یا ویرایش شماره پیگیری پرداخت"
                                    else -> "پرداخت اشتراک و عضویت"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item {
            BetmoContactFooter(
                contactSettings = contactSettings,
                onOpenContactPage = onOpenContact,
                modifier = Modifier.widthIn(max = 760.dp)
            )
            Spacer(Modifier.height(72.dp))
        }
    }

    if (showPaymentDialog) {
        SpaceSubscriptionPaymentDialog(
            spaceTitle = venue.name,
            monthlyFeeText = feeDisplay,
            cardNumber = cardDisplay,
            accountHolderName = clubConfig?.accountHolderName.orEmpty(),
            contactMethod = contactDisplay,
            durationDays = durationDays,
            onDismiss = { showPaymentDialog = false },
            onSubmit = { ref, note ->
                onSubmitSubscriptionRequest(ref, note)
                showPaymentDialog = false
            }
        )
    }

    if (showProposalDialog) {
        SubmitPieceProposalDialog(
            spaceTitle = venue.name,
            isHouseMode = false,
            onDismiss = { showProposalDialog = false },
            onSubmit = { pieceTitle, style, needed, sheetUrl, desc ->
                onSubmitPieceProposal(pieceTitle, style, needed, sheetUrl, desc)
                showProposalDialog = false
            }
        )
    }

    requestDialogKind?.let { kind ->
        ClubExecutiveRequestDialog(
            clubTitle = venue.name,
            requestKind = kind,
            initialProposal = prefillProposal,
            onDismiss = {
                requestDialogKind = null
                prefillProposal = null
            },
            onSubmit = { title, ensemble, members, instruments, city, equip, filming, desc ->
                if (onSubmitGroupExecutiveRequest != null) {
                    onSubmitGroupExecutiveRequest(
                        kind,
                        title,
                        ensemble,
                        members,
                        instruments,
                        city,
                        equip,
                        filming,
                        desc,
                        prefillProposal?.id.orEmpty()
                    )
                } else {
                    onSubmitExecutiveRequest(kind, title, city, equip, filming, desc)
                }
                requestDialogKind = null
                prefillProposal = null
            }
        )
    }
}

@Composable
private fun ClubExecutiveRequestDialog(
    clubTitle: String,
    requestKind: String,
    initialProposal: SpacePieceProposal? = null,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        ensembleName: String,
        groupMembersSummary: String,
        neededInstruments: String,
        city: String,
        equipment: String,
        needsFilming: Boolean,
        description: String
    ) -> Unit
) {
    val isIdea = requestKind.equals("MUSIC_IDEA", ignoreCase = true)
    var title by remember(initialProposal?.id) {
        mutableStateOf(initialProposal?.pieceTitle?.let { "اجرای قطعه $it" }.orEmpty())
    }
    var ensembleName by remember(initialProposal?.id) {
        mutableStateOf(initialProposal?.composerOrStyle.orEmpty())
    }
    var groupMembers by remember(initialProposal?.id) {
        mutableStateOf(initialProposal?.interestedMembersSummary?.joinToString("، ").orEmpty())
    }
    var neededInstruments by remember(initialProposal?.id) {
        mutableStateOf(initialProposal?.neededInstruments?.joinToString("، ").orEmpty())
    }
    var preferredCity by remember { mutableStateOf("کرمانشاه") }
    var equipmentNeeds by remember { mutableStateOf("") }
    var needsFilming by remember { mutableStateOf(true) }
    var description by remember(initialProposal?.id) {
        mutableStateOf(initialProposal?.description.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("club_exec_request_dialog"),
        title = {
            Text(
                text = if (isIdea) "ثبت ایده موسیقی در $clubTitle" else "درخواست اجرای گروهی در $clubTitle",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkBrown
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isIdea) {
                    Surface(
                        color = FestivalAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "توجه: هماهنگی تالار، تجهیزات و فیلم‌برداری پس از بررسی تیم اجرایی و در نظر گرفتن ظرفیت و توافقات لازم انجام می‌شود و به‌معنای اجرای رایگان قطعی نیست.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isIdea) "عنوان ایده موسیقایی" else "عنوان برنامه / قطعه اجرا") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("club_exec_title_input")
                )

                if (!isIdea) {
                    OutlinedTextField(
                        value = ensembleName,
                        onValueChange = { ensembleName = it },
                        label = { Text("نام گروه اجرایی (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = groupMembers,
                        onValueChange = { groupMembers = it },
                        label = { Text("نام اعضای گروه و نوازندگان") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = neededInstruments,
                        onValueChange = { neededInstruments = it },
                        label = { Text("سازهای گروه / کمبود نوازنده") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = preferredCity,
                        onValueChange = { preferredCity = it },
                        label = { Text("شهر یا محل پیشنهادی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = equipmentNeeds,
                        onValueChange = { equipmentNeeds = it },
                        label = { Text("نیازهای صوتی، میکروفون و تجهیزاتی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = needsFilming,
                            onCheckedChange = { needsFilming = it }
                        )
                        Text(
                            text = "درخواست فیلم‌برداری و انتشار فیلم در آرشیو کلوب",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات کامل و زمان پیشنهادی") },
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("club_exec_desc_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && description.isNotBlank()) {
                        onSubmit(
                            title.trim(),
                            ensembleName.trim(),
                            groupMembers.trim(),
                            neededInstruments.trim(),
                            preferredCity.trim(),
                            equipmentNeeds.trim(),
                            needsFilming,
                            description.trim()
                        )
                    }
                },
                enabled = title.isNotBlank() && description.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                modifier = Modifier.testTag("club_exec_submit_confirm")
            ) {
                Text("ثبت درخواست", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = DarkBrown)
            }
        }
    )
}

private fun clubWelcomeForGenre(venue: Venue): String {
    val g = venue.genreKey.lowercase()
    return when {
        g == "traditional" || venue.id.contains("traditional") ->
            "جامعه تخصصی نوازندگان و خوانندگان موسیقی سنتی و مقامی برای هم‌اندیشی، تبادل نت و ردیف، تشکیل گروه و اجرای صحنه‌ای."
        g == "pop" || venue.id.contains("pop") ->
            "جامعه تخصصی ترانه‌سرایان، تنظیم‌کنندگان، خوانندگان و نوازندگان پاپ برای تولید آثار تازه و اجراهای گروهی."
        g == "rock" || venue.id.contains("rock") ->
            "محفل تخصصی بندها، گیتاریست‌ها، بیسیست‌ها و درامرهای راک و آلترناتیو برای تمرین مشترک، هماهنگی تجهیزات و اجرا."
        g == "classic" || venue.id.contains("classic") ->
            "فضای تخصصی آنسامبل‌های مجلسی و نوازندگان کلاسیک برای تبادل پارتیتور، تشکیل گروه و برگزاری رسیتال."
        else ->
            "جامعه تخصصی گفت‌وگو، تعامل، هم‌نوازی و پیگیری اجراهای هنری در ${venue.name}."
    }
}
