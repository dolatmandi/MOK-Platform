package com.example.ui.screens

import com.example.ui.cms.MokText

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AudioRoomAccessLevel
import com.example.data.model.AudioRoomItem
import com.example.data.model.ContactSettings
import com.example.data.model.GenreClub
import com.example.data.model.HouseSubscriptionConfig
import com.example.data.model.InstrumentHouse
import com.example.data.model.MusicEvent
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.ProductItem
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.Store
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.data.model.Venue
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LiveAudioRoomsSection
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.SectionMembershipUserCard
import com.example.ui.components.UnifiedTwoIconMembershipCard
import com.example.ui.components.instrumentDrawableForKey
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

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
                    shape = RoundedCornerShape(14.dp),
                    color = MokMidnight,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(
                                id = instrumentDrawableForKey("${product.title} ${product.description}")
                                    .let { if (it == R.drawable.img_hero_music_world) R.drawable.img_workshop_studio_1796895864516 else it }
                            ),
                            contentDescription = product.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, MokMidnight.copy(alpha = 0.65f))
                                    )
                                )
                        )
                        Icon(
                            imageVector = Icons.Default.ShoppingBag,
                            contentDescription = null,
                            tint = GoldLight,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(5.dp)
                                .size(15.dp)
                        )
                    }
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
                        MokText(
                            text = productTypePersian(product.productType),
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = TraditionalJade.copy(alpha = 0.16f)) {
                        MokText(
                            text = saleStatusPersian(product.saleStatus),
                            style = MaterialTheme.typography.labelSmall,
                            color = TraditionalJade,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                MokText(
                    text = product.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                MokText(
                    text = buildString {
                        if (product.ownerTitle.isNotBlank()) append(product.ownerTitle)
                        if (product.priceText.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append(product.priceText)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DeepGold,
                    fontWeight = FontWeight.Normal,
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
                .background(com.example.ui.theme.mokScreenBackgroundFallback())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MokText("محصول یا خدمت موردنظر یافت نشد.", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        return
    }

    val linkedEvent = events.firstOrNull { it.id == product.relatedEventId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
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
                MokText(
                    text = product.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = WarmWhite,
                    fontWeight = FontWeight.Normal
                )
                if (product.ownerTitle.isNotBlank()) {
                    MokText(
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
                        MokText("دسته‌بندی: ${product.categoryTitle}", style = MaterialTheme.typography.labelMedium, color = DeepGold, fontWeight = FontWeight.Normal)
                    }
                    if (product.priceText.isNotBlank()) {
                        MokText("هزینه / تعرفه: ${product.priceText}", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                    MokText("وضعیت عرضه: ${saleStatusPersian(product.saleStatus)}", style = MaterialTheme.typography.labelMedium, color = TraditionalJade)
                    if (product.description.isNotBlank()) {
                        MokText(product.description, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }

                    if (product.purchaseLink.isNotBlank()) {
                        LuxuryGoldButton(
                            onClick = { onOpenInAppUrl(product.title, product.purchaseLink) },
                            darkStyle = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MokText("ثبت سفارش / لینک خرید", fontWeight = FontWeight.Normal)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onOpenContact,
                            border = BorderStroke(1.dp, DeepGold),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            MokText("استعلام و هماهنگی از طریق پشتیبانی", color = TextPrimary, fontWeight = FontWeight.Normal)
                        }
                    }

                    if (product.mediaUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onOpenInAppUrl("پیش‌نمایش ${product.title}", product.mediaUrl) },
                            border = BorderStroke(1.dp, TraditionalJade),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            MokText("مشاهده نمونه رسانه / کاتالوگ", color = TraditionalJade)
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
                        MokText("رویداد مرتبط با این محصول/خدمت", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        MokText(linkedEvent.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                        MokText("${linkedEvent.dateText} • ${linkedEvent.location}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }
            }
        }

        val ownerButtonLabel: Pair<String, () -> Unit>? = when (product.ownerType.uppercase()) {
            "STORE" -> stores.firstOrNull { it.id == product.ownerId }?.let { s ->
                "ورود به صفحه نمایشگاه: ${s.name}" to { onOpenStore(s.id) }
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
                    MokText(ownerButtonLabel.first, fontWeight = FontWeight.Normal)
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
    onSubmitSubscriptionRequest: (notes: String) -> Unit = {},
    onOpenInternalChat: (InstrumentHouse) -> Unit = {},
    onOpenContact: () -> Unit = {},
    sectionMembership: SectionMembershipItem? = null,
    audioRooms: List<AudioRoomItem> = emptyList(),
    onRequestSectionMembership: (note: String) -> Unit = {},
    onJoinAudioRoom: (roomId: String) -> Unit = {},
    onCreateAudioRoom: (title: String, description: String, accessLevel: AudioRoomAccessLevel) -> Unit = { _, _, _ -> },
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    isMembershipBusy: Boolean = false,
    onSubmitUnifiedMembership: (
        requestKind: String,
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        confirmOverwrite: Boolean
    ) -> Unit = { _, _, _, _, _, _ -> }
) {
    if (house == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.ui.theme.mokScreenBackgroundFallback())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MokText("خانه تخصصی موردنظر یافت نشد.", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        return
    }

    var showMembershipRequestDialog by remember { mutableStateOf(false) }

    val effectiveStatus = currentMembership?.effectiveStatus() ?: "NONE"
    val sectionRestricted = sectionMembership?.status == SectionMembershipStatus.SUSPENDED ||
        sectionMembership?.status == SectionMembershipStatus.REVOKED ||
        sectionMembership?.status == SectionMembershipStatus.REJECTED
    val isActiveMember = !sectionRestricted &&
        (currentMembership?.isMembershipActive() == true || sectionMembership?.status == SectionMembershipStatus.ACTIVE)
    val isPending = effectiveStatus == "PENDING_APPROVAL"
    val isRejected = effectiveStatus == "REJECTED" || effectiveStatus == "REVOKED" || effectiveStatus == "CANCELLED"
    val canAccessChat = isActiveMember || portalSession.isAdminSession

    val instrumentLabel = house.instrumentName.ifBlank { house.name }
    val artworkRes = instrumentDrawableForKey(house.id.removePrefix("house_"))

    val houseBullets = listOf(
        "فضای گفت‌وگوی تخصصی نوازندگان ${house.instrumentName.ifBlank { "این ساز" }}",
        "ارتباط با هنرمندان و متخصصان این رشته",
        "تبادل تجربه، دانش و دیدگاه‌های موسیقایی",
        "فضای چت و تعامل اعضای خانه"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("house_detail_${house.id}"),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                modifier = Modifier.widthIn(max = 760.dp),
                accentColor = DeepGold,
                backgroundImageRes = artworkRes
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
                }
                BetmoAccentBadge(text = "خانه تخصصی ساز", accentColor = DeepGold)
                MokText(
                    text = house.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = WarmWhite,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = "فضای تخصصی ارتباط و تعامل نوازندگان و علاقه‌مندان $instrumentLabel",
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
                    MokText(
                        text = "امکانات ${house.name}",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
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
                            MokText(
                                text = bullet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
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
                        MokText(
                            text = "عضویت در ${house.name}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        SpaceMembershipStatusPill(
                            membership = currentMembership,
                            isAdmin = portalSession.isAdminSession,
                            modifier = Modifier.testTag("house_membership_status_pill")
                        )
                    }

                    HorizontalDivider(color = DeepGold.copy(alpha = 0.25f))

                    MokText(
                        text = "قوانین و روند عضویت: عضویت در ${house.name} از طریق ثبت درخواست عضویت و بررسی و تأیید مدیریت انجام می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.85f)
                    )

                    if (isActiveMember) {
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
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    MokText(
                                        text = "عضویت شما در ${house.name} فعال است",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TraditionalJade,
                                        fontWeight = FontWeight.Normal
                                    )
                                    MokText(
                                        text = "دسترسی شما به گفت‌وگوی تخصصی و تعامل با اعضای خانه فعال است.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = TraditionalJade.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.5f)),
                                        modifier = Modifier.testTag("house_detail_btmo_eligible_badge")
                                    ) {
                                        MokText(
                                            text = "مجاز برای BTMO",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TraditionalJade,
                                            fontWeight = FontWeight.Normal,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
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
                            MokText(
                                text = "درخواست عضویت شما ثبت شده و در انتظار بررسی و تأیید مدیریت است. پس از تأیید مدیر، دسترسی به فضای گفت‌وگوی تخصصی خانه فعال خواهد شد.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else if (isRejected) {
                        Surface(
                            color = Color(0xFF9C2B2E).copy(alpha = 0.10f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF9C2B2E).copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MokText(
                                text = "درخواست عضویت قبلی شما تأیید نشده یا لغو شده است. در صورت نیاز می‌توانید مجدداً درخواست عضویت خود را برای بررسی مدیریت ثبت کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF7A1C1F),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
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
                            MokText("ورود به فضای گفت‌وگوی تخصصی خانه", fontWeight = FontWeight.Normal)
                        }
                    }

                    if (!isActiveMember && (subscriptionConfig?.membershipEnabled != false)) {
                        LuxuryGoldButton(
                            onClick = {
                                if (!portalSession.authenticated) {
                                    onRequireAuth()
                                } else {
                                    showMembershipRequestDialog = true
                                }
                            },
                            darkStyle = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("house_subscribe_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(8.dp))
                            MokText(
                                text = if (isPending) "به‌روزرسانی درخواست عضویت" else "درخواست عضویت",
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        item {
            UnifiedTwoIconMembershipCard(
                entitlementKey = "HOUSE_MEMBER",
                sectionTitleFa = "عضویت و تمدید ۳۰ روزه سرای نوازنده‌ها",
                sectionSubtitleFa = "تمدید یا درخواست عضویت ۳۰ روزه خانه ساز با تأیید کارشناس فعال می‌شود.",
                overview = unifiedMembershipOverview,
                portalSession = portalSession,
                isBusy = isMembershipBusy,
                showBtmoBadge = true,
                onRequireAuth = onRequireAuth,
                onSubmitRequest = onSubmitUnifiedMembership,
                modifier = Modifier.widthIn(max = 760.dp),
                tagPrefix = "house_detail_${house.id}"
            )
        }

        item {
            SectionMembershipUserCard(
                sectionType = SectionType.HOUSE,
                sectionId = house.id,
                sectionTitle = house.name,
                portalSession = portalSession,
                membership = sectionMembership,
                onRequireAuth = onRequireAuth,
                onRequestMembership = onRequestSectionMembership,
                modifier = Modifier.widthIn(max = 760.dp)
            )
        }

        item {
            LiveAudioRoomsSection(
                sectionType = SectionType.HOUSE,
                sectionId = house.id,
                sectionTitle = house.name,
                portalSession = portalSession,
                rooms = audioRooms,
                currentSectionStatus = sectionMembership?.status,
                legacySectionActive = currentMembership?.isMembershipActive() == true,
                onRequireAuth = onRequireAuth,
                onJoinRoom = onJoinAudioRoom,
                onCreateRoom = onCreateAudioRoom,
                modifier = Modifier.widthIn(max = 760.dp)
            )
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

    if (showMembershipRequestDialog) {
        SpaceMembershipRequestDialog(
            spaceTitle = house.name,
            onDismiss = { showMembershipRequestDialog = false },
            onSubmit = { note ->
                onSubmitSubscriptionRequest(note)
                showMembershipRequestDialog = false
            }
        )
    }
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
        status == "REJECTED" -> Triple("ردشده", Color(0xFF9C2B2E).copy(alpha = 0.14f), Color(0xFF8C1D24))
        status == "REVOKED" || status == "CANCELLED" -> Triple("لغوشده", Color(0xFF9C2B2E).copy(alpha = 0.12f), Color(0xFF8C1D24))
        isAdmin -> Triple("دسترسی مدیریت", DeepGold.copy(alpha = 0.2f), DarkBrown)
        else -> Triple("عضو نشده", DarkBrown.copy(alpha = 0.08f), DarkBrown.copy(alpha = 0.8f))
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        MokText(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fgColor,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun SpaceMembershipRequestDialog(
    spaceTitle: String,
    onDismiss: () -> Unit,
    onSubmit: (notes: String) -> Unit
) {
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("space_membership_request_dialog"),
        title = {
            MokText(
                text = "درخواست عضویت در $spaceTitle",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Normal,
                color = TextPrimary
            )
        },
        text = {
            androidx.compose.foundation.layout.Column(
                modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MokText(
                    text = "با ثبت این فرم، درخواست عضویت شما برای بررسی به مدیر مربوطه ارسال می‌شود و پس از تأیید مدیریت، عضویت شما فعال خواهد شد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown.copy(alpha = 0.85f)
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { MokText("توضیحات یا معرفی کوتاه (اختیاری)") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("membership_request_notes_input")
                )
            }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(notes.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                modifier = Modifier.testTag("membership_request_submit_btn")
            ) {
                MokText("درخواست عضویت", fontWeight = FontWeight.Normal)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                MokText("انصراف", color = TextPrimary)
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
