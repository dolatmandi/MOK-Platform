package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Artist
import com.example.data.model.ChatMessage
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ContactSettings
import com.example.data.model.GenreClub
import com.example.data.model.HouseSubscriptionConfig
import com.example.data.model.InstrumentHouse
import com.example.data.model.MediaItem
import com.example.data.model.MokSpaceMappings
import com.example.data.model.MusicEvent
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.ProductItem
import com.example.data.model.SpacePieceProposal
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.Store
import com.example.data.model.Venue
import com.example.ui.components.ArtistDirectoryAndProfileSection
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.ClubNineStageRequestCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.SpaceDiscussionPreviewCard
import com.example.ui.components.SpacePieceProposalsSection
import com.example.ui.components.SubmitPieceProposalDialog
import com.example.ui.components.buildUnifiedSpaceProfiles
import com.example.ui.components.instrumentDrawableForKey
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
import com.example.util.JalaliCalendar

@Composable
fun ProductPreviewCard(
    product: ProductItem,
    onOpenProduct: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BetmoLuxuryGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}"),
        shape = RoundedCornerShape(16.dp),
        onClick = { onOpenProduct(product.id) }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (product.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .height(72.dp)
                        .width(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldLight.copy(alpha = 0.25f),
                    modifier = Modifier
                        .height(64.dp)
                        .width(64.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ShoppingBag,
                        contentDescription = null,
                        tint = DeepGold,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(8.dp), color = DarkBrown) {
                        Text(
                            text = productTypePersian(product.productType),
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = TraditionalJade.copy(alpha = 0.16f)) {
                        Text(
                            text = saleStatusPersian(product.saleStatus),
                            style = MaterialTheme.typography.labelSmall,
                            color = TraditionalJade,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        if (product.ownerTitle.isNotBlank()) append(product.ownerTitle)
                        if (product.priceText.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append(product.priceText)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DeepGold,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ProductDetailScreen(
    product: ProductItem?,
    events: List<MusicEvent>,
    organizations: List<OrganizationItem>,
    stores: List<Store>,
    venues: List<Venue>,
    houses: List<InstrumentHouse>,
    contactSettings: ContactSettings,
    onOpenInAppUrl: (String, String) -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenStore: (String) -> Unit,
    onOpenVenue: (String) -> Unit,
    onOpenHouse: (String) -> Unit,
    onOpenOrganization: (String) -> Unit,
    onOpenContact: () -> Unit
) {
    if (product == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamBg)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("محصول یا خدمت موردنظر یافت نشد.", style = MaterialTheme.typography.titleMedium, color = DarkBrown)
        }
        return
    }

    val linkedEvent = events.firstOrNull { it.id == product.relatedEventId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .testTag("product_detail_${product.id}"),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                modifier = Modifier.widthIn(max = 760.dp),
                accentColor = FestivalAmber,
                backgroundImageRes = R.drawable.img_hero_music_world
            ) {
                BetmoAccentBadge(
                    text = "${productTypePersian(product.productType)} • ${saleStatusPersian(product.saleStatus)}",
                    accentColor = FestivalAmber
                )
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = WarmWhite,
                    fontWeight = FontWeight.Bold
                )
                if (product.ownerTitle.isNotBlank()) {
                    Text(
                        text = "عرضه‌کننده: ${product.ownerTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = GoldLight
                    )
                }
            }
        }

        if (product.imageUrl.isNotBlank()) {
            item {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .height(210.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (product.categoryTitle.isNotBlank()) {
                        Text("دسته‌بندی: ${product.categoryTitle}", style = MaterialTheme.typography.labelMedium, color = DeepGold, fontWeight = FontWeight.Bold)
                    }
                    if (product.priceText.isNotBlank()) {
                        Text("هزینه / تعرفه: ${product.priceText}", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                    }
                    Text("وضعیت عرضه: ${saleStatusPersian(product.saleStatus)}", style = MaterialTheme.typography.labelMedium, color = TraditionalJade)
                    if (product.description.isNotBlank()) {
                        Text(product.description, style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                    }

                    if (product.purchaseLink.isNotBlank()) {
                        LuxuryGoldButton(
                            onClick = { onOpenInAppUrl(product.title, product.purchaseLink) },
                            darkStyle = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("ثبت سفارش / لینک خرید", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onOpenContact,
                            border = BorderStroke(1.dp, DeepGold),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("استعلام و هماهنگی از طریق پشتیبانی", color = DarkBrown, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (product.mediaUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onOpenInAppUrl("پیش‌نمایش ${product.title}", product.mediaUrl) },
                            border = BorderStroke(1.dp, TraditionalJade),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("مشاهده نمونه رسانه / کاتالوگ", color = TraditionalJade)
                        }
                    }
                }
            }
        }

        if (linkedEvent != null) {
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { onOpenEvent(linkedEvent.id) }
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("رویداد مرتبط با این محصول/خدمت", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        Text(linkedEvent.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text("${linkedEvent.dateText} • ${linkedEvent.location}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                    }
                }
            }
        }

        val ownerButtonLabel: Pair<String, () -> Unit>? = when (product.ownerType.uppercase()) {
            "STORE" -> stores.firstOrNull { it.id == product.ownerId }?.let { s ->
                "ورود به صفحه فروشگاه: ${s.name}" to { onOpenStore(s.id) }
            }
            "VENUE" -> venues.firstOrNull { it.id == product.ownerId }?.let { v ->
                "ورود به صفحه تالار / کلوب: ${v.name}" to { onOpenVenue(v.id) }
            }
            "HOUSE" -> houses.firstOrNull { it.id == product.ownerId }?.let { h ->
                "ورود به خانه ساز: ${h.name}" to { onOpenHouse(h.id) }
            }
            "ORG" -> organizations.firstOrNull { it.id == product.ownerId }?.let { o ->
                "ورود به صفحه تشکل: ${o.shortTitle}" to { onOpenOrganization(o.id) }
            }
            else -> null
        }

        if (ownerButtonLabel != null) {
            item {
                Button(
                    onClick = ownerButtonLabel.second,
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Storefront, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(ownerButtonLabel.first, fontWeight = FontWeight.Bold)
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
}

@Composable
fun HouseDetailScreen(
    house: InstrumentHouse?,
    contactSettings: ContactSettings,
    portalSession: PortalAuthSession = PortalAuthSession(),
    subscriptionConfig: HouseSubscriptionConfig? = null,
    currentMembership: SpaceSubscriptionMember? = null,
    onRequireAuth: () -> Unit = {},
    onSubmitSubscriptionRequest: (paymentReference: String, notes: String) -> Unit = { _, _ -> },
    onOpenInternalChat: (InstrumentHouse) -> Unit = {},
    onOpenContact: () -> Unit = {},
    artists: List<Artist> = emptyList(),
    houses: List<InstrumentHouse> = emptyList(),
    clubs: List<GenreClub> = emptyList(),
    activeMembers: List<SpaceSubscriptionMember> = emptyList(),
    chatMessages: List<ChatMessage> = emptyList(),
    pieceProposals: List<SpacePieceProposal> = emptyList(),
    houseRequests: List<ClubExecutiveRequest> = emptyList(),
    mediaItems: List<MediaItem> = emptyList(),
    onSubmitPieceProposal: (title: String, style: String, needed: List<String>, sheetUrl: String, desc: String) -> Unit = { _, _, _, _, _ -> },
    onToggleProposalInterest: (String) -> Unit = {},
    onFormProposalGroup: (SpacePieceProposal) -> Unit = {},
    onSubmitHousePerformanceRequest: (
        title: String,
        ensembleName: String,
        groupMembers: String,
        neededInstruments: String,
        equipmentNeeds: String,
        description: String,
        linkedProposalId: String
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onOpenArtistPage: (String) -> Unit = {},
    onOpenClubSpace: (String) -> Unit = {},
    onOpenOtherHouse: (String) -> Unit = {},
    onOpenVideo: (String) -> Unit = {},
    onOpenInAppUrl: (String, String) -> Unit = { _, _ -> }
) {
    if (house == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamBg)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("خانه تخصصی موردنظر یافت نشد.", style = MaterialTheme.typography.titleMedium, color = DarkBrown)
        }
        return
    }

    var showPaymentDialog by remember { mutableStateOf(false) }
    var showProposalDialog by remember { mutableStateOf(false) }
    var showHousePerfDialog by remember { mutableStateOf(false) }
    var prefillProposal by remember { mutableStateOf<SpacePieceProposal?>(null) }

    val effectiveStatus = currentMembership?.effectiveStatus() ?: "NONE"
    val isActiveMember = currentMembership?.isSubscriptionActive() == true
    val isPending = effectiveStatus == "PENDING_APPROVAL" || effectiveStatus == "PENDING_PAYMENT"
    val isExpired = effectiveStatus == "EXPIRED"
    val canAccessChat = isActiveMember || portalSession.isAdminSession

    val instrumentLabel = house.instrumentName.ifBlank { house.name }
    val heroDrawableRes = instrumentDrawableForKey(house.id.ifBlank { instrumentLabel })
    val feeDisplay = subscriptionConfig?.monthlyFeeText?.trim()?.ifBlank { "در انتظار اعلام توسط مدیریت MOK" }
        ?: "در انتظار اعلام توسط مدیریت MOK"
    val cardDisplay = subscriptionConfig?.cardNumber?.trim()?.ifBlank { "شماره کارت توسط مدیریت MOK تعیین می‌شود." }
        ?: "شماره کارت توسط مدیریت MOK تعیین می‌شود."
    val durationDays = (subscriptionConfig?.durationDays ?: 30).coerceIn(1, 365)

    val houseBullets = listOf(
        "فضای گفت‌وگوی تخصصی نوازندگان $instrumentLabel",
        "ارتباط با هنرمندان و متخصصان این رشته",
        "تبادل تجربه، دانش، نت‌ها و فایل‌های تمرین",
        "ثبت فراخوان هم‌نوازی و ارسال درخواست اجرای گروهی به MOK"
    )

    val houseProfiles = buildUnifiedSpaceProfiles(
        artists = artists,
        activeMembers = activeMembers,
        houses = houses.ifEmpty { listOf(house) },
        clubs = clubs,
        mediaItems = mediaItems,
        filterHouseId = house.id
    )

    val houseProposals = pieceProposals.filter {
        it.spaceType.equals("HOUSE", true) && MokSpaceMappings.matchesSameHouse(it.spaceId, house.id)
    }

    val housePerfRequests = houseRequests.filter {
        MokSpaceMappings.matchesSameHouse(it.clubId, house.id)
    }

    val houseMedia = mediaItems.filter { m ->
        m.approved && m.active && (
            MokSpaceMappings.matchesSameHouse(m.categoryId, house.id) ||
                m.instrumentTag.contains(instrumentLabel, ignoreCase = true) ||
                m.description.contains(instrumentLabel, ignoreCase = true)
            )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .testTag("house_detail_${house.id}"),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                modifier = Modifier.widthIn(max = 760.dp),
                accentColor = DeepGold,
                backgroundImageRes = heroDrawableRes
            ) {
                if (house.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = house.imageUrl,
                        contentDescription = house.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BetmoAccentBadge(text = "خانه تخصصی ساز", accentColor = DeepGold)
                    BetmoAccentBadge(
                        text = JalaliCalendar.toPersianDigits("${houseProfiles.size} هنرمند و عضو"),
                        accentColor = TraditionalJade
                    )
                }
                Text(
                    text = house.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = WarmWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = house.description.ifBlank {
                        "فضای تخصصی ارتباط و تعامل نوازندگان و علاقه‌مندان $instrumentLabel"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoldLight
                )
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .testTag("house_features_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.dp, DeepGold.copy(alpha = 0.45f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "امکانات ${house.name}",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    houseBullets.forEach { bullet ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = TraditionalJade
                            )
                            Text(
                                text = bullet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DarkBrown
                            )
                        }
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .testTag("house_subscription_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.7f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "عضویت در ${house.name}",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        SpaceMembershipStatusPill(
                            membership = currentMembership,
                            isAdmin = portalSession.isAdminSession,
                            modifier = Modifier.testTag("house_membership_status_pill")
                        )
                    }

                    HorizontalDivider(color = DeepGold.copy(alpha = 0.25f))

                    SubscriptionInfoRow(
                        label = "مبلغ اشتراک ماهانه ($durationDays روز):",
                        value = feeDisplay
                    )
                    SubscriptionInfoRow(
                        label = "شماره کارت جهت واریز:",
                        value = cardDisplay
                    )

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
                                Icon(Icons.Default.Verified, contentDescription = null, tint = TraditionalJade)
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "اشتراک شما فعال است",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TraditionalJade,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "اعتبار تا $expiryText (${JalaliCalendar.toPersianDigits(remaining.toString())} روز باقی‌مانده)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DarkBrown
                                    )
                                }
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
                                text = "درخواست عضویت اشتراکی شما ثبت شده و در انتظار بررسی و تأیید مدیریت است. پس از تأیید مدیر، دسترسی به فضای گفت‌وگوی تخصصی خانه فعال خواهد شد.",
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
                                text = "مهلت اشتراک یک‌ماهه شما به پایان رسیده است. برای ادامه فعالیت در ${house.name} اشتراک خود را تمدید کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF7A1C1F),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "برای ورود به فضای گفت‌وگوی تخصصی، اشتراک‌گذاری نت و هماهنگی همنوازی، پس از واریز حق اشتراک ماهانه و ثبت شماره پیگیری، عضویت شما توسط مدیریت فعال می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown.copy(alpha = 0.85f)
                        )
                    }

                    if (canAccessChat) {
                        Button(
                            onClick = { onOpenInternalChat(house) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DarkBrown,
                                contentColor = GoldLight
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("house_enter_chat_btn")
                        ) {
                            Icon(Icons.Default.Forum, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("ورود به فضای گفت‌وگوی تخصصی خانه", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (!isActiveMember) {
                        LuxuryGoldButton(
                            onClick = {
                                if (!portalSession.authenticated) {
                                    onRequireAuth()
                                } else {
                                    showPaymentDialog = true
                                }
                            },
                            darkStyle = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("house_subscribe_btn")
                        ) {
                            Icon(
                                imageVector = if (isPending) Icons.Default.CreditCard else Icons.Default.Lock,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    isExpired -> "تمدید اشتراک ماهانه و ورود به ${house.name}"
                                    isPending -> "ارسال یا ویرایش اطلاعات پرداخت اشتراک"
                                    else -> "پرداخت اشتراک و ورود به ${house.name}"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 760.dp)) {
                ArtistDirectoryAndProfileSection(
                    title = "اعضای فعال و هنرمندان ${house.name}",
                    profiles = houseProfiles,
                    emptyMessage = "هنوز هنرمند یا عضو تأییدشده‌ای برای ${house.name} ثبت نشده است.",
                    accentColor = DeepGold,
                    testTagPrefix = "house_${house.id}",
                    onOpenFullArtistPage = onOpenArtistPage,
                    onOpenLinkedHouse = { hid -> if (hid != house.id) onOpenOtherHouse(hid) },
                    onOpenLinkedClub = onOpenClubSpace
                )
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 760.dp)) {
                SpaceDiscussionPreviewCard(
                    title = "فضای گفت‌وگو و تبادل نت ${house.name}",
                    subtitle = "ارسال پیام، پاسخ به اعضا و اشتراک فایل‌ها و نت‌های تمرین در اتاق تخصصی این ساز.",
                    recentMessages = chatMessages,
                    canEnterChat = canAccessChat,
                    lockedReason = "گفتگوی اختصاصی خانه پس از تأیید اشتراک ماهانه شما فعال می‌شود.",
                    buttonLabel = "ورود به فضای گفتگو و اشتراک فایل/نت",
                    accentColor = DeepGold,
                    testTagPrefix = "house_${house.id}",
                    onOpenChat = { onOpenInternalChat(house) }
                )
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 760.dp)) {
                SpacePieceProposalsSection(
                    sectionTitle = "پیشنهاد قطعات و نیاز به هم‌نواز",
                    sectionSubtitle = "اعضای ${house.name} می‌توانند قطعه پیشنهاد دهند، سازهای هم‌نواز موردنیاز را مشخص کنند و گروه تشکیل دهند.",
                    proposals = houseProposals,
                    currentUserId = portalSession.userId,
                    canInteract = canAccessChat,
                    accentColor = DeepGold,
                    testTagPrefix = "house_${house.id}",
                    onOpenProposalDialog = {
                        if (!portalSession.authenticated) onRequireAuth() else showProposalDialog = true
                    },
                    onToggleInterest = { propId ->
                        if (!portalSession.authenticated) onRequireAuth() else onToggleProposalInterest(propId)
                    },
                    onFormGroup = { prop ->
                        if (!portalSession.authenticated) onRequireAuth() else onFormProposalGroup(prop)
                    },
                    onSubmitGroupPerformance = { prop ->
                        if (!portalSession.authenticated) onRequireAuth()
                        else {
                            prefillProposal = prop
                            showHousePerfDialog = true
                        }
                    },
                    onOpenSheetUrl = onOpenInAppUrl
                )
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .testTag("house_performance_requests_card"),
                borderStroke = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.35f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "درخواست اجرای گروهی به MOK",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "پس از هماهنگی با سایر نوازندگان یا ثبت فراخوان هم‌نوازی، می‌توانید درخواست اجرای رسمی خود را به پنل مدیریت MOK ارسال کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.85f)
                    )
                    Button(
                        onClick = {
                            if (!portalSession.authenticated) onRequireAuth()
                            else {
                                prefillProposal = null
                                showHousePerfDialog = true
                            }
                        },
                        enabled = canAccessChat,
                        colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("house_submit_perf_btn")
                    ) {
                        Text("ثبت درخواست اجرای گروهی به MOK", fontWeight = FontWeight.Bold)
                    }
                    if (!canAccessChat) {
                        Text(
                            text = "ثبت درخواست اجرای رسمی ویژه اعضای دارای اشتراک فعال خانه است.",
                            style = MaterialTheme.typography.labelSmall,
                            color = FestivalAmber
                        )
                    }
                    housePerfRequests.forEach { req ->
                        ClubNineStageRequestCard(
                            request = req,
                            accentColor = TraditionalJade,
                            onOpenPublishedVideo = onOpenVideo
                        )
                    }
                }
            }
        }

        if (houseMedia.isNotEmpty()) {
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .testTag("house_archive_media_card"),
                    borderStroke = BorderStroke(1.dp, DeepGold.copy(alpha = 0.3f))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "اجراهای مرتبط با ${house.name}",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        houseMedia.take(5).forEach { m ->
                            OutlinedButton(
                                onClick = { onOpenVideo(m.id) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                            ) {
                                Text(m.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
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
            spaceTitle = house.name,
            monthlyFeeText = feeDisplay,
            cardNumber = cardDisplay,
            accountHolderName = "",
            contactMethod = contactSettings.primaryPhone,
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
            spaceTitle = house.name,
            isHouseMode = true,
            onDismiss = { showProposalDialog = false },
            onSubmit = { pieceTitle, style, needed, sheetUrl, desc ->
                onSubmitPieceProposal(pieceTitle, style, needed, sheetUrl, desc)
                showProposalDialog = false
            }
        )
    }

    if (showHousePerfDialog) {
        HousePerformanceRequestDialog(
            houseTitle = house.name,
            prefill = prefillProposal,
            onDismiss = {
                showHousePerfDialog = false
                prefillProposal = null
            },
            onSubmit = { title, ensemble, members, needed, equip, desc ->
                onSubmitHousePerformanceRequest(
                    title,
                    ensemble,
                    members,
                    needed,
                    equip,
                    desc,
                    prefillProposal?.id.orEmpty()
                )
                showHousePerfDialog = false
                prefillProposal = null
            }
        )
    }
}

@Composable
private fun HousePerformanceRequestDialog(
    houseTitle: String,
    prefill: SpacePieceProposal?,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        ensembleName: String,
        groupMembers: String,
        neededInstruments: String,
        equipmentNeeds: String,
        description: String
    ) -> Unit
) {
    var title by remember(prefill) { mutableStateOf(prefill?.pieceTitle.orEmpty()) }
    var ensembleName by remember(prefill) { mutableStateOf(prefill?.composerOrStyle.orEmpty()) }
    var groupMembers by remember(prefill) {
        mutableStateOf(prefill?.interestedMembersSummary?.joinToString("، ").orEmpty())
    }
    var neededInstruments by remember(prefill) {
        mutableStateOf(prefill?.neededInstruments?.joinToString("، ").orEmpty())
    }
    var equipmentNeeds by remember { mutableStateOf("") }
    var description by remember(prefill) { mutableStateOf(prefill?.description.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamBg,
        title = { Text("درخواست اجرای گروهی ($houseTitle)", fontWeight = FontWeight.Bold, color = DarkBrown) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان قطعه / برنامه اجرا *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ensembleName,
                    onValueChange = { ensembleName = it },
                    label = { Text("نام گروه یا آنسامبل (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = groupMembers,
                    onValueChange = { groupMembers = it },
                    label = { Text("اعضای گروه و سازها") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = neededInstruments,
                    onValueChange = { neededInstruments = it },
                    label = { Text("سازهای مکمل موردنیاز (در صورت نیاز)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = equipmentNeeds,
                    onValueChange = { equipmentNeeds = it },
                    label = { Text("تجهیزات / میکروفون و پلاتو موردنیاز") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات اجرا و آمادگی تمرین *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(title, ensembleName, groupMembers, neededInstruments, equipmentNeeds, description)
                },
                enabled = title.trim().length >= 3 && description.trim().length >= 5
            ) {
                Text("ارسال به تیم MOK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
internal fun SpaceMembershipStatusPill(
    membership: SpaceSubscriptionMember?,
    isAdmin: Boolean = false,
    modifier: Modifier = Modifier
) {
    val status = membership?.effectiveStatus() ?: "NONE"
    val (label, bgColor, fgColor) = when {
        status == "ACTIVE" -> Triple("عضویت فعال", TraditionalJade.copy(alpha = 0.16f), TraditionalJade)
        status == "PENDING_APPROVAL" -> Triple("در انتظار تأیید", FestivalAmber.copy(alpha = 0.22f), DarkBrown)
        status == "PENDING_PAYMENT" -> Triple("در انتظار پرداخت", FestivalAmber.copy(alpha = 0.16f), DarkBrown)
        status == "EXPIRED" -> Triple("منقضی‌شده", Color(0xFF9C2B2E).copy(alpha = 0.14f), Color(0xFF8C1D24))
        status == "CANCELLED" -> Triple("لغوشده", Color(0xFF9C2B2E).copy(alpha = 0.12f), Color(0xFF8C1D24))
        isAdmin -> Triple("دسترسی مدیریت", DeepGold.copy(alpha = 0.2f), DarkBrown)
        else -> Triple("بدون اشتراک", DarkBrown.copy(alpha = 0.08f), DarkBrown.copy(alpha = 0.8f))
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fgColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
internal fun SubscriptionInfoRow(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DarkBrown.copy(alpha = 0.72f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = DarkBrown,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun SpaceSubscriptionPaymentDialog(
    spaceTitle: String,
    monthlyFeeText: String,
    cardNumber: String,
    accountHolderName: String,
    contactMethod: String,
    durationDays: Int,
    onDismiss: () -> Unit,
    onSubmit: (paymentReference: String, notes: String) -> Unit
) {
    var paymentRef by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("subscription_payment_dialog"),
        title = {
            Text(
                text = "ثبت پرداخت اشتراک $spaceTitle",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkBrown
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = GoldLight.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "مدت اشتراک: ${JalaliCalendar.toPersianDigits(durationDays.toString())} روز",
                            style = MaterialTheme.typography.labelMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "مبلغ: $monthlyFeeText",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                        Text(
                            text = "شماره کارت: $cardNumber",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                        if (accountHolderName.isNotBlank()) {
                            Text(
                                text = "نام صاحب حساب: $accountHolderName",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown
                            )
                        }
                        if (contactMethod.isNotBlank()) {
                            Text(
                                text = "راه ارتباطی / پیگیری: $contactMethod",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown
                            )
                        }
                    }
                }

                Text(
                    text = "پس از واریز وجه، شماره پیگیری یا ۴ رقم آخر کارت واریزی را وارد کنید. اشتراک پس از بررسی و تأیید مدیریت فعال خواهد شد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown.copy(alpha = 0.85f)
                )

                OutlinedTextField(
                    value = paymentRef,
                    onValueChange = { paymentRef = it },
                    label = { Text("شماره پیگیری / ارجاع پرداخت") },
                    placeholder = { Text("مثال: شماره پیگیری فیش یا ۴ رقم آخر کارت") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subscription_payment_ref_input")
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("توضیحات تکمیلی (اختیاری)") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subscription_payment_notes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(paymentRef.trim(), notes.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                modifier = Modifier.testTag("subscription_payment_submit_btn")
            ) {
                Text("ثبت درخواست اشتراک", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = DarkBrown)
            }
        }
    )
}

fun productTypePersian(type: String): String = when (type.uppercase()) {
    "PHYSICAL" -> "محصول فیزیکی"
    "DIGITAL" -> "محصول دیجیتال"
    "SERVICE" -> "خدمات تخصصی"
    "COURSE" -> "دوره و کارگاه"
    else -> "محصول"
}

fun saleStatusPersian(status: String): String = when (status.uppercase()) {
    "AVAILABLE" -> "موجود و قابل ثبت سفارش"
    "INQUIRY" -> "سفارش با استعلام"
    "SOLD_OUT" -> "اتمام ظرفیت"
    "COMING_SOON" -> "به‌زودی"
    else -> status
}
