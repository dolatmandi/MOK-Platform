package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ContactSettings
import com.example.data.model.GenreClub
import com.example.data.model.InstrumentHouse
import com.example.data.model.MusicEvent
import com.example.data.model.OrganizationItem
import com.example.data.model.ProductItem
import com.example.data.model.Store
import com.example.data.model.Venue
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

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
    products: List<ProductItem>,
    contactSettings: ContactSettings,
    isSelectedPrimary: Boolean,
    onSelectPrimaryHouse: (String) -> Unit,
    onOpenInternalSpace: (InstrumentHouse) -> Unit,
    onOpenPublicBargRizan: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenContact: () -> Unit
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
            Text("خانه ساز موردنظر یافت نشد.", style = MaterialTheme.typography.titleMedium, color = DarkBrown)
        }
        return
    }

    val houseProducts = products.filter {
        it.active && it.published && it.ownerType.equals("HOUSE", true) && it.ownerId == house.id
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
                backgroundImageRes = R.drawable.img_inst_violin
            ) {
                BetmoAccentBadge(text = "سرای نوازندگان • خانه تخصصی ساز", accentColor = DeepGold)
                Text(
                    text = house.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = WarmWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = house.description.ifBlank { "محیط تخصصی هم‌فکری، تمرین و تولید اثر نوازندگان ${house.instrumentName}" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoldLight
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
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("امکانات دوگانه خانه ساز", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                    Text("• فضای داخلی تخصصی: گفتگوی تخصصی هنرمندان، اشتراک نت و فایل تا ۵۰ مگابایت، هماهنگی تولید اثر گروهی", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                    Text("• ویترین عمومی: نمایش آثار منتخب و خدمات تاییدشده خانه ساز در برگریزان", style = MaterialTheme.typography.bodySmall, color = DarkBrown)

                    LuxuryGoldButton(
                        onClick = { onSelectPrimaryHouse(house.id) },
                        darkStyle = !isSelectedPrimary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isSelectedPrimary) "خانه اصلی شما (انتخاب‌شده)" else "انتخاب به‌عنوان خانه تخصصی اصلی من",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onOpenInternalSpace(house) },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Forum, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("فضای گفتگوی داخلی")
                        }
                        OutlinedButton(
                            onClick = onOpenPublicBargRizan,
                            border = BorderStroke(1.dp, DeepGold),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("نمایش در برگریزان", color = DarkBrown)
                        }
                    }
                }
            }
        }

        if (houseProducts.isNotEmpty()) {
            item {
                Text(
                    text = "محصولات، دوره‌ها و خدمات ${house.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                )
            }
            items(houseProducts, key = { it.id }) { prod ->
                ProductPreviewCard(
                    product = prod,
                    onOpenProduct = onOpenProduct,
                    modifier = Modifier.widthIn(max = 760.dp)
                )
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
