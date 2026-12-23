package com.example.ui.screens

import com.example.ui.cms.MokText

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.components.MediaUploadHandler
import com.example.ui.components.MediaUploadKind
import com.example.ui.components.MokDropdownOption
import com.example.ui.components.MokStandardDropdown
import com.example.ui.components.UniversalMediaUploadField
import com.example.data.model.AdminDashboardStats
import com.example.data.model.AdminTicketsPage
import com.example.data.model.AppNotification
import com.example.data.model.BargRizanArchiveVideo
import com.example.data.model.BargRizanMonthlyEntry
import com.example.data.model.CmsPage
import com.example.data.model.CrmFacets
import com.example.data.model.CrmMemberRecord
import com.example.data.model.InternalBanner
import com.example.data.model.MusicClinicProblemAxis
import com.example.data.model.NotableMember
import com.example.data.model.NotableMemberSector
import com.example.data.model.NotificationAudiencePreview
import com.example.data.model.NotificationDeliveryLog
import com.example.data.model.OrganizationItem
import com.example.data.model.OunBaManConfig
import com.example.data.model.ProductItem
import com.example.data.model.RegistrationFormConfig
import com.example.data.model.RegistrationFormField
import com.example.data.model.SeedData
import com.example.data.model.SuggestionCategory
import com.example.data.model.SuggestionItem
import com.example.data.model.SuggestionStatus
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.TicketFilterQuery
import com.example.notifications.MokPushNotificationManager
import com.example.ui.components.AdminEntityActionBar
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.VoiceMessagePlayerRow
import com.example.ui.components.VoiceMessageRecorderBar
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar
import com.example.util.UrlUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class AdminOverviewStatSpec(
    val title: String,
    val primaryCount: Int,
    val detail: String,
    val tabKey: String,
    val icon: ImageVector,
    val accentColor: Color
)

@Suppress("UNUSED_PARAMETER")
fun LazyListScope.adminOverviewSection(
    stats: AdminDashboardStats,
    onJumpToTabKey: (String) -> Unit,
    onRefreshStats: () -> Unit
) {
    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MokText(
                text = "نمای کلی پلتفرم MOK",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = TraditionalJade.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.35f)),
                modifier = Modifier.testTag("admin_overview_auto_sync_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(TraditionalJade)
                    )
                    MokText(
                        text = "همگام‌سازی خودکار",
                        style = MaterialTheme.typography.labelSmall,
                        color = TraditionalJade,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }

    val cards = listOf(
        AdminOverviewStatSpec(
            title = "کاربران ثبت‌شده",
            primaryCount = stats.usersCount,
            detail = "کاربر فعال در شبکه",
            tabKey = "HOUSES_USERS",
            icon = Icons.Default.People,
            accentColor = ClassicalNavy
        ),
        AdminOverviewStatSpec(
            title = "تشکل‌ها و عضویت‌ها",
            primaryCount = stats.organizationsCount,
            detail = "${stats.pendingMembershipsCount} عضویت معلق",
            tabKey = "REQUESTS",
            icon = Icons.Default.Apartment,
            accentColor = TraditionalJade
        ),
        AdminOverviewStatSpec(
            title = "کاتالوگ محصولات",
            primaryCount = stats.productsCount,
            detail = "محصول / خدمت فعال",
            tabKey = "PRODUCTS",
            icon = Icons.Default.ShoppingBag,
            accentColor = FestivalAmber
        ),
        AdminOverviewStatSpec(
            title = "رویدادها و کارگاه‌ها",
            primaryCount = stats.eventsCount,
            detail = "${stats.workshopsCount} کارگاه آموزشی",
            tabKey = "EVENTS",
            icon = Icons.Default.Event,
            accentColor = StageBurgundy
        ),
        AdminOverviewStatSpec(
            title = "شمارش معکوس",
            primaryCount = stats.timersCount,
            detail = "تایمر فعال رویداد",
            tabKey = "TIMERS",
            icon = Icons.Default.Timer,
            accentColor = DeepGold
        ),
        AdminOverviewStatSpec(
            title = "کرسی‌های آزاداندیشی",
            primaryCount = stats.chairsCount,
            detail = "نشست کرسی ثبت‌شده",
            tabKey = "CHAIRS",
            icon = Icons.Default.RecordVoiceOver,
            accentColor = ContemporaryTeal
        ),
        AdminOverviewStatSpec(
            title = "اتاق‌های گفتگو",
            primaryCount = stats.chatRoomsCount,
            detail = "${stats.directOrGroupRoomsCount} شخصی / گروهی",
            tabKey = "MODERATION",
            icon = Icons.Default.Forum,
            accentColor = ClassicalNavy
        ),
        AdminOverviewStatSpec(
            title = "درخواست‌ها و تیکت‌ها",
            primaryCount = stats.newRequestsCount + stats.unansweredTicketsCount,
            detail = "${stats.newRequestsCount} درخواست • ${stats.unansweredTicketsCount} تیکت باز",
            tabKey = "SUPPORT_NOTIFS",
            icon = Icons.Default.SupportAgent,
            accentColor = StageBurgundy
        )
    )

    items(cards.chunked(2)) { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            pair.forEach { spec ->
                AdminOverviewStatCard(
                    spec = spec,
                    onClick = { onJumpToTabKey(spec.tabKey) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun AdminOverviewStatCard(
    spec: AdminOverviewStatSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val animatedCount by animateIntAsState(
        targetValue = spec.primaryCount,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 550),
        label = "overview_count_${spec.tabKey}"
    )
    BetmoLuxuryGlassCard(
        modifier = modifier.testTag("admin_overview_card_${spec.tabKey}"),
        shape = RoundedCornerShape(18.dp),
        borderStroke = BorderStroke(1.dp, spec.accentColor.copy(alpha = 0.28f)),
        shadowElevation = 4.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(WarmWhite, spec.accentColor.copy(alpha = 0.08f))
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(spec.accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = spec.title,
                        tint = spec.accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "ورود به ${spec.title}",
                    tint = DeepGold.copy(alpha = 0.75f),
                    modifier = Modifier.size(16.dp)
                )
            }
            MokText(
                text = animatedCount.toString(),
                style = MaterialTheme.typography.headlineSmall,
                color = spec.accentColor,
                fontWeight = FontWeight.Normal,
                maxLines = 1
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MokText(
                    text = spec.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MokText(
                    text = spec.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGold,
                    fontWeight = FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

fun LazyListScope.adminProductsSection(
    products: List<ProductItem>,
    onAddProduct: () -> Unit,
    onEditProduct: (ProductItem) -> Unit,
    onDeleteProduct: (String) -> Unit
) {
    item {
        Button(
            onClick = onAddProduct,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_add_product_btn"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = GoldLight)
            Spacer(Modifier.width(6.dp))
            MokText("افزودن محصول / خدمت / دوره (منبع واحد و ویترین برگ\u200Cریزان)", fontWeight = FontWeight.Normal)
        }
    }
    if (products.isEmpty()) {
        item { MokText("هنوز محصولی در کاتالوگ یکپارچه ثبت نشده است.", style = MaterialTheme.typography.bodyMedium) }
    } else {
        items(products, key = { it.id }) { prod ->
            val showcaseBadge = if (prod.featuredInBargRizan) " • ویترین برگ\u200Cریزان (${prod.showcaseCategory})" else ""
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        MokText(prod.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                        MokText(
                            "${prod.ownerType}: ${prod.ownerTitle.ifBlank { prod.ownerId }} • ${prod.priceText}$showcaseBadge",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepGold
                        )
                    }
                    IconButton(onClick = { onEditProduct(prod) }) { Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = DarkBrown) }
                    IconButton(onClick = { onDeleteProduct(prod.id) }) { Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}

fun LazyListScope.adminExpansionCmsSection(
    ounBaManConfig: OunBaManConfig,
    regFormConfig: RegistrationFormConfig,
    onSaveOunBaMan: (OunBaManConfig) -> Unit,
    onSaveRegForm: (RegistrationFormConfig) -> Unit,
    onSaveSubPageContent: (CmsPage) -> Unit,
    internalBanners: List<InternalBanner> = emptyList(),
    onSaveInternalBanner: (InternalBanner) -> Unit = {},
    onDeleteInternalBanner: (String) -> Unit = {},
    clinicProblems: List<MusicClinicProblemAxis> = emptyList(),
    onSaveClinicProblem: (MusicClinicProblemAxis) -> Unit = {},
    onDeleteClinicProblem: (String) -> Unit = {}
) {
    item {
        InternalBannersAdminCard(
            banners = internalBanners,
            onSaveBanner = onSaveInternalBanner,
            onDeleteBanner = onDeleteInternalBanner
        )
    }
    item {
        MusicClinicProblemsAdminCard(
            problems = clinicProblems,
            onSaveProblem = onSaveClinicProblem,
            onDeleteProblem = onDeleteClinicProblem
        )
    }
    item {
        OunBaManAdminEditorCard(current = ounBaManConfig, onSave = onSaveOunBaMan)
    }
    item {
        RegistrationFormAdminEditorCard(current = regFormConfig, onSave = onSaveRegForm)
    }
    item {
        SubPageQuickPublisherCard(onPublish = onSaveSubPageContent)
    }
}

@Composable
private fun MusicClinicProblemsAdminCard(
    problems: List<MusicClinicProblemAxis>,
    onSaveProblem: (MusicClinicProblemAxis) -> Unit,
    onDeleteProblem: (String) -> Unit
) {
    var editingId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var sortOrderText by remember { mutableStateOf((problems.size + 1).toString()) }
    var active by remember { mutableStateOf(true) }

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.testTag("admin_clinic_problems_card")
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MokText(
                text = "مدیریت موضوعات مشاوره کلینیک موسیقی (${problems.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            MokText(
                text = "کاربر می‌تواند هر موضوع مشاوره را در بخش کلینیک موسیقی انتخاب کند.",
                style = MaterialTheme.typography.labelSmall,
                color = DeepGold
            )

            val clinicCms = com.example.ui.cms.LocalMokCmsConfig.current
            val clinicEditor = com.example.ui.cms.LocalMokCmsAdminEditor.current
            problems.sortedBy { it.sortOrder }.forEach { axis ->
                val axisVisId = "clinic_axis_${axis.id}"
                val isAxisHidden = clinicCms.isHidden(axisVisId) || !axis.active
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isAxisHidden) 0.50f else 1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MokText(
                                text = "${axis.sortOrder}. ${axis.title} (${if (!isAxisHidden) "فعال" else "مخفی از کاربران"})",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        IconButton(onClick = {
                            editingId = axis.id
                            title = axis.title
                            sortOrderText = axis.sortOrder.toString()
                            active = axis.active
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش موضوع کلینیک", tint = DarkBrown)
                        }
                        IconButton(
                            onClick = {
                                clinicEditor.onToggleVisibility(axisVisId, axis.title)
                                onSaveProblem(axis.copy(active = isAxisHidden))
                            },
                            modifier = Modifier.testTag("admin_clinic_eye_${axis.id}")
                        ) {
                            Icon(
                                imageVector = if (isAxisHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (isAxisHidden) "نمایان کردن موضوع کلینیک" else "مخفی کردن موضوع کلینیک",
                                tint = if (isAxisHidden) MaterialTheme.colorScheme.error else DarkBrown
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
            MokText(
                text = if (editingId.isBlank()) "افزودن موضوع مشاوره جدید" else "ویرایش موضوع انتخاب‌شده",
                style = MaterialTheme.typography.labelLarge,
                color = DeepGold,
                fontWeight = FontWeight.Normal
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { MokText("عنوان موضوع مشاوره") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_clinic_problem_title_input")
            )
            OutlinedTextField(
                value = sortOrderText,
                onValueChange = { sortOrderText = it },
                label = { MokText("ترتیب نمایش") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = active, onCheckedChange = { active = it })
                MokText("فعال در فرم کلینیک موسیقی", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (editingId.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            editingId = ""
                            title = ""
                            sortOrderText = (problems.size + 1).toString()
                            active = true
                        },
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { MokText("انصراف", color = TextPrimary) }
                }
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSaveProblem(
                                MusicClinicProblemAxis(
                                    id = editingId,
                                    title = title.trim(),
                                    description = "",
                                    subgroups = emptyList(),
                                    active = active,
                                    sortOrder = sortOrderText.toLongOrNull() ?: (problems.size + 1).toLong()
                                )
                            )
                            editingId = ""
                            title = ""
                            sortOrderText = (problems.size + 2).toString()
                            active = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("admin_clinic_problem_save_btn")
                ) {
                    MokText(if (editingId.isBlank()) "افزودن موضوع" else "ذخیره موضوع", fontWeight = FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
private fun InternalBannersAdminCard(
    banners: List<InternalBanner>,
    onSaveBanner: (InternalBanner) -> Unit,
    onDeleteBanner: (String) -> Unit
) {
    var editingId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var ctaLabel by remember { mutableStateOf("مشاهده و اقدام") }
    var placement by remember { mutableStateOf("ALL") }
    var targetRouteKey by remember { mutableStateOf("PROGRAMS") }
    var active by remember { mutableStateOf(true) }

    val placements = listOf(
        "ALL" to "همه صفحات",
        "HOME" to "خانه",
        "PERFORMANCES" to "اجراها",
        "PROGRAMS" to "برنامه‌ها",
        "CLUBS" to "کلوب‌ها",
        "CAMPAIGNS" to "پویش‌ها"
    )
    val routeTargets = listOf(
        "PROGRAMS" to "برنامه‌ها",
        "PERFORMANCES" to "اجراها",
        "BARG_RIZAN" to "برگ\u200Cریزان",
        "POSITIONS" to "جایگاه‌ها",
        "OUN_BA_MAN" to "پویش اون با من",
        "ATLAS_PORTAL" to "اطلس",
        "GOLDEN_ANGELS_PORTAL" to "Golden Angels"
    )

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.testTag("admin_internal_banners_card")
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MokText(
                text = "مدیریت بنرهای اطلاع‌رسانی داخلی MOK",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            val bannerCms = com.example.ui.cms.LocalMokCmsConfig.current
            val bannerEditor = com.example.ui.cms.LocalMokCmsAdminEditor.current
            banners.forEach { b ->
                val bannerVisId = "internal_banner_${b.id}"
                val isBannerHidden = bannerCms.isHidden(bannerVisId) || !b.active
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isBannerHidden) 0.50f else 1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            MokText(
                                text = "${b.title} (${if (!isBannerHidden) "فعال" else "مخفی از کاربران"})",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "محل نمایش: ${b.placement} -> مسیر: ${b.targetRouteKey}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold
                            )
                        }
                        IconButton(onClick = {
                            editingId = b.id
                            title = b.title
                            subtitle = b.subtitle
                            ctaLabel = b.ctaLabel
                            placement = b.placement
                            targetRouteKey = b.targetRouteKey
                            active = b.active
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش بنر", tint = DarkBrown)
                        }
                        IconButton(
                            onClick = {
                                bannerEditor.onToggleVisibility(bannerVisId, b.title)
                                onSaveBanner(b.copy(active = isBannerHidden))
                            },
                            modifier = Modifier.testTag("admin_banner_eye_${b.id}")
                        ) {
                            Icon(
                                imageVector = if (isBannerHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (isBannerHidden) "نمایان کردن بنر" else "مخفی کردن بنر",
                                tint = if (isBannerHidden) MaterialTheme.colorScheme.error else DarkBrown
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
            MokText(
                text = if (editingId.isBlank()) "افزودن بنر جدید" else "ویرایش بنر انتخاب‌شده",
                style = MaterialTheme.typography.labelLarge,
                color = DeepGold,
                fontWeight = FontWeight.Normal
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { MokText("عنوان بنر") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_banner_title_input")
            )
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                label = { MokText("متن توضیح بنر") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = ctaLabel,
                onValueChange = { ctaLabel = it },
                label = { MokText("متن دکمه اقدام") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            MokText("محل نمایش:", style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
            placements.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { (key, label) ->
                        FilterChip(
                            selected = placement == key,
                            onClick = { placement = key },
                            label = { MokText(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            MokText("مقصد دکمه:", style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
            routeTargets.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { (key, label) ->
                        FilterChip(
                            selected = targetRouteKey == key,
                            onClick = { targetRouteKey = key },
                            label = { MokText(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = active, onCheckedChange = { active = it })
                MokText("بنر فعال باشد", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (editingId.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            editingId = ""
                            title = ""
                            subtitle = ""
                            ctaLabel = "مشاهده و اقدام"
                        },
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { MokText("انصراف", color = TextPrimary) }
                }
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSaveBanner(
                                InternalBanner(
                                    id = editingId,
                                    title = title.trim(),
                                    subtitle = subtitle.trim(),
                                    ctaLabel = ctaLabel.ifBlank { "مشاهده" }.trim(),
                                    placement = placement,
                                    targetRouteKey = targetRouteKey,
                                    active = active,
                                    sortOrder = (banners.size + 1).toLong()
                                )
                            )
                            editingId = ""
                            title = ""
                            subtitle = ""
                            ctaLabel = "مشاهده و اقدام"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("admin_banner_save_btn")
                ) {
                    MokText(if (editingId.isBlank()) "انتشار بنر" else "ذخیره تغییرات", fontWeight = FontWeight.Normal)
                }
            }
        }
    }
}

fun LazyListScope.adminBargRizanMonthlySection(
    entries: List<BargRizanMonthlyEntry>,
    onApproveAndReplaceWinner: (challengerId: String, replaceEntryId: String?) -> Unit
) {
    val approved = entries.filter { it.status == "APPROVED" }
    val challengers = entries.filter { it.status == "PENDING_CHALLENGER" }

    item {
        BetmoLuxuryGlassCard(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.testTag("admin_barg_rizan_monthly_card")
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MokText(
                    text = "مدیریت برگزیدگان ماهانه و رقبای برگ\u200Cریزان",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = "آثار ارسالی کاربران در انتظار بررسی (${challengers.size}) • برگزیدگان فعال ماهانه (${approved.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGold
                )
            }
        }
    }

    if (challengers.isNotEmpty()) {
        items(challengers, key = { "br_ch_${it.id}" }) { ch ->
            var selectedReplaceId by remember(ch.id, approved) {
                mutableStateOf(approved.firstOrNull { it.monthKey == ch.monthKey }?.id ?: approved.firstOrNull()?.id)
            }
            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(16.dp),
                borderStroke = BorderStroke(1.2.dp, TraditionalJade.copy(alpha = 0.55f))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText("رقیب در انتظار: ${ch.title}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText("${ch.performerOrGroupName} • ${ch.genreOrInstrument} • ${ch.monthTitle}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                    if (ch.challengerNote.isNotBlank()) {
                        MokText(ch.challengerNote, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    if (approved.isNotEmpty()) {
                        MokText("جایگزینی به جای کدام برگزیده؟", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        approved.take(4).forEach { target ->
                            FilterChip(
                                selected = selectedReplaceId == target.id,
                                onClick = { selectedReplaceId = if (selectedReplaceId == target.id) null else target.id },
                                label = { MokText("${target.monthTitle}: ${target.title}", style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                            )
                        }
                    }
                    Button(
                        onClick = { onApproveAndReplaceWinner(ch.id, selectedReplaceId) },
                        colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("admin_approve_challenger_${ch.id}")
                    ) {
                        MokText("تأیید رقیب و جایگزینی در ویترین برگ\u200Cریزان", fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
    }

    items(approved, key = { "br_app_${it.id}" }) { en ->
        BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MokText("${en.monthTitle} • ${en.title}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                MokText("${en.performerOrGroupName} • پسند: ${en.likesCount} • دیدگاه: ${en.commentsCount}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
            }
        }
    }

    item {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GoldAccent.copy(alpha = 0.4f))
    }
}

fun LazyListScope.adminBargRizanArchiveVideosSection(
    videos: List<BargRizanArchiveVideo>,
    onSaveVideo: (BargRizanArchiveVideo) -> Unit,
    onDeleteVideo: (String) -> Unit,
    onReorderVideos: (List<String>) -> Unit,
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onUploadMediaWithResult: MediaUploadHandler? = null,
    onDeleteUploadedMedia: ((String) -> Unit)? = null
) {
    val sortedVideos = videos.sortedBy { it.sortOrder }

    item {
        BargRizanArchiveVideoFormCard(
            sortedCount = sortedVideos.size,
            videos = sortedVideos,
            onSaveVideo = onSaveVideo,
            onDeleteVideo = onDeleteVideo,
            onReorderVideos = onReorderVideos,
            onUploadMediaFile = onUploadMediaFile,
            onUploadMediaWithResult = onUploadMediaWithResult,
            onDeleteUploadedMedia = onDeleteUploadedMedia
        )
    }

    item {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GoldAccent.copy(alpha = 0.4f))
    }
}

@Composable
internal fun BargRizanArchiveVideoFormCard(
    sortedCount: Int,
    videos: List<BargRizanArchiveVideo>,
    onSaveVideo: (BargRizanArchiveVideo) -> Unit,
    onDeleteVideo: (String) -> Unit,
    onReorderVideos: (List<String>) -> Unit,
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onUploadMediaWithResult: MediaUploadHandler? = null,
    onDeleteUploadedMedia: ((String) -> Unit)? = null
) {
    var editingId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf("") }
    var coverUrl by remember { mutableStateOf("") }
    var published by remember { mutableStateOf(true) }

    val resolvedUploadHandler: MediaUploadHandler = remember(onUploadMediaWithResult, onUploadMediaFile) {
        onUploadMediaWithResult ?: { folder, fileName, bytes, mimeType, onResult ->
            onUploadMediaFile(folder, fileName, bytes, mimeType) { uploadedUrl ->
                onResult(Result.success(uploadedUrl))
            }
        }
    }

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.testTag("admin_barg_rizan_archive_card")
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MokText(
                text = "مدیریت ویدئوهای آرشیو برگ\u200Cریزان ($sortedCount)",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            MokText(
                text = "افزودن، ویرایش، حذف، تنظیم ترتیب نمایش و انتشار/عدم انتشار ویدئوهای «اجراهای ما در پلتفرم MOK»",
                style = MaterialTheme.typography.labelSmall,
                color = DeepGold
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { MokText("عنوان ویدئو / اجرا") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_barg_video_title_input")
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { MokText("توضیحات اجرا") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            UniversalMediaUploadField(
                label = "ویدئوی برگ\u200Cریزان",
                value = videoUrl,
                onValueChange = { videoUrl = it },
                kind = MediaUploadKind.VIDEO_OR_APARAT,
                folder = "barg-rizan",
                primaryButtonLabel = "بارگذاری ویدئو از دستگاه",
                optionalUrlLabel = "یا لینک آپارات / رسانه خارجی (اختیاری)",
                supportingHint = "انتخاب مستقیم ویدئو از دستگاه یا وارد کردن اختیاری لینک آپارات.",
                onUpload = resolvedUploadHandler,
                onDeleteRemote = onDeleteUploadedMedia,
                testTagPrefix = "barg_archive_video"
            )
            UniversalMediaUploadField(
                label = "تصویر کاور ویدئو",
                value = coverUrl,
                onValueChange = { coverUrl = it },
                kind = MediaUploadKind.IMAGE,
                folder = "barg-rizan-covers",
                primaryButtonLabel = "بارگذاری تصویر کاور",
                optionalUrlLabel = "یا لینک تصویر کاور (اختیاری)",
                onUpload = resolvedUploadHandler,
                onDeleteRemote = onDeleteUploadedMedia,
                testTagPrefix = "barg_archive_cover"
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = published, onCheckedChange = { published = it })
                MokText("منتشرشده در بخش برگ\u200Cریزان")
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                if (editingId.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            editingId = ""
                            title = ""
                            description = ""
                            videoUrl = ""
                            coverUrl = ""
                            published = true
                        },
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { MokText("انصراف", color = TextPrimary) }
                }
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val existing = videos.firstOrNull { it.id == editingId }
                            onSaveVideo(
                                BargRizanArchiveVideo(
                                    id = editingId,
                                    title = title.trim(),
                                    description = description.trim(),
                                    videoUrl = videoUrl.trim(),
                                    coverUrl = coverUrl.trim(),
                                    published = published,
                                    sortOrder = existing?.sortOrder ?: (videos.size + 1L),
                                    createdAtText = existing?.createdAtText.orEmpty()
                                )
                            )
                            editingId = ""
                            title = ""
                            description = ""
                            videoUrl = ""
                            coverUrl = ""
                            published = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_barg_video_save_btn")
                ) {
                    MokText(if (editingId.isBlank()) "افزودن ویدئوی برگ\u200Cریزان" else "ذخیره تغییرات ویدئو", fontWeight = FontWeight.Normal)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            if (videos.isNotEmpty()) {
                HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                videos.forEachIndexed { idx, video ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WarmWhite,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                MokText(
                                    text = "${video.title} (${if (video.published) "منتشرشده" else "عدم انتشار"})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                if (video.videoUrl.isNotBlank()) {
                                    MokText(video.videoUrl, style = MaterialTheme.typography.labelSmall, color = DeepGold, maxLines = 1)
                                }
                            }
                            if (idx > 0) {
                                IconButton(onClick = {
                                    val ids = videos.map { it.id }.toMutableList()
                                    val tmp = ids[idx - 1]
                                    ids[idx - 1] = ids[idx]
                                    ids[idx] = tmp
                                    onReorderVideos(ids)
                                }) { Icon(Icons.Default.ArrowUpward, contentDescription = "انتقال به بالا", tint = DarkBrown) }
                            }
                            if (idx < videos.lastIndex) {
                                IconButton(onClick = {
                                    val ids = videos.map { it.id }.toMutableList()
                                    val tmp = ids[idx + 1]
                                    ids[idx + 1] = ids[idx]
                                    ids[idx] = tmp
                                    onReorderVideos(ids)
                                }) { Icon(Icons.Default.ArrowDownward, contentDescription = "انتقال به پایین", tint = DarkBrown) }
                            }
                            IconButton(onClick = {
                                onSaveVideo(video.copy(published = !video.published))
                            }) {
                                MokText(
                                    if (video.published) "مخفی" else "انتشار",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TraditionalJade,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            IconButton(onClick = {
                                editingId = video.id
                                title = video.title
                                description = video.description
                                videoUrl = video.videoUrl
                                coverUrl = video.coverUrl
                                published = video.published
                            }) { Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = DarkBrown) }
                            IconButton(onClick = { onDeleteVideo(video.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OunBaManAdminEditorCard(
    current: OunBaManConfig,
    onSave: (OunBaManConfig) -> Unit
) {
    fun branchDesc(key: String): String =
        current.branches.firstOrNull { it.key.equals(key, true) }?.description.orEmpty()

    var heroTitle by remember(current) { mutableStateOf(current.heroTitle) }
    var heroSubtitle by remember(current) { mutableStateOf(current.heroSubtitle) }
    var mantleDescription by remember(current) { mutableStateOf(current.mantleDescription) }
    var crustDescription by remember(current) { mutableStateOf(current.crustDescription) }
    var waterDescription by remember(current) { mutableStateOf(current.waterDescription) }
    var darkDesc by remember(current) { mutableStateOf(branchDesc("DARK")) }
    var redDesc by remember(current) { mutableStateOf(branchDesc("RED")) }
    var greenDesc by remember(current) { mutableStateOf(branchDesc("GREEN")) }
    var blueDesc by remember(current) { mutableStateOf(branchDesc("BLUE")) }

    BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MokText("تنظیمات پویش «اون با من» (Oun Ba Man)", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
            OutlinedTextField(value = heroTitle, onValueChange = { heroTitle = it }, label = { MokText("عنوان اصلی") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = heroSubtitle, onValueChange = { heroSubtitle = it }, label = { MokText("زیرعنوان") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = mantleDescription, onValueChange = { mantleDescription = it }, label = { MokText("متن لایه گوشته (Mantle)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = crustDescription, onValueChange = { crustDescription = it }, label = { MokText("متن لایه پوسته (Crust)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = waterDescription, onValueChange = { waterDescription = it }, label = { MokText("متن لایه آب و حیات (Water)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = darkDesc, onValueChange = { darkDesc = it }, label = { MokText("توضیح شاخه تیره") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = redDesc, onValueChange = { redDesc = it }, label = { MokText("توضیح شاخه قرمز") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = greenDesc, onValueChange = { greenDesc = it }, label = { MokText("توضیح شاخه سبز") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = blueDesc, onValueChange = { blueDesc = it }, label = { MokText("توضیح شاخه آبی") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    val baseBranches = current.branches.ifEmpty { OunBaManConfig().branches }
                    val updatedBranches = baseBranches.map { br ->
                        when (br.key.uppercase()) {
                            "DARK" -> br.copy(description = darkDesc)
                            "RED" -> br.copy(description = redDesc)
                            "GREEN" -> br.copy(description = greenDesc)
                            "BLUE" -> br.copy(description = blueDesc)
                            else -> br
                        }
                    }
                    onSave(
                        current.copy(
                            heroTitle = heroTitle,
                            heroSubtitle = heroSubtitle,
                            mantleDescription = mantleDescription,
                            crustDescription = crustDescription,
                            waterDescription = waterDescription,
                            branches = updatedBranches
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                MokText("ذخیره تنظیمات «پویش اون با من»", fontWeight = FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun RegistrationFormAdminEditorCard(
    current: RegistrationFormConfig,
    onSave: (RegistrationFormConfig) -> Unit
) {
    var fields by remember(current) { mutableStateOf(current.fields) }
    var newLabel by remember { mutableStateOf("") }
    var newPlaceholder by remember { mutableStateOf("") }
    var newStep by remember { mutableStateOf(2) }
    var newRequired by remember { mutableStateOf(false) }

    BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MokText(
                text = "فیلدهای پویای فرم ثبت‌نام ۳ مرحله‌ای",
                contentKey = "admin.reg_form.title",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            val regFormCms = com.example.ui.cms.LocalMokCmsConfig.current
            val regFormEditor = com.example.ui.cms.LocalMokCmsAdminEditor.current
            fields.forEachIndexed { idx, field ->
                val fieldVisId = "reg_field_${field.id}"
                val isFieldHidden = regFormCms.isHidden(fieldVisId) || !field.active
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isFieldHidden) 0.50f else 1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        MokText(
                            text = "${field.label} (گام ${field.step})${if (isFieldHidden) " • مخفی" else ""}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(if (field.required) "اجباری" else "اختیاری", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                    }
                    IconButton(
                        onClick = {
                            val nextActive = isFieldHidden
                            fields = fields.mapIndexed { i, item ->
                                if (i == idx) item.copy(active = nextActive) else item
                            }
                            regFormEditor.onToggleVisibility(fieldVisId, field.label)
                        },
                        modifier = Modifier.testTag("admin_reg_field_eye_${field.id}")
                    ) {
                        Icon(
                            imageVector = if (isFieldHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (isFieldHidden) "نمایان کردن فیلد" else "مخفی کردن فیلد",
                            tint = if (isFieldHidden) MaterialTheme.colorScheme.error else DarkBrown
                        )
                    }
                }
            }
            HorizontalDivider(color = GoldAccent.copy(alpha = 0.3f))
            OutlinedTextField(value = newLabel, onValueChange = { newLabel = it }, label = { MokText("عنوان فیلد جدید") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = newPlaceholder, onValueChange = { newPlaceholder = it }, label = { MokText("راهنمای داخل فیلد") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = newStep == 2, onClick = { newStep = 2 }, label = { MokText("گام ۲") })
                FilterChip(selected = newStep == 3, onClick = { newStep = 3 }, label = { MokText("گام ۳") })
                Checkbox(checked = newRequired, onCheckedChange = { newRequired = it })
                MokText("اجباری")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        if (newLabel.isNotBlank()) {
                            val id = "field_${System.currentTimeMillis() % 100000}"
                            fields = fields + RegistrationFormField(
                                id = id,
                                label = newLabel.trim(),
                                placeholder = newPlaceholder.trim(),
                                fieldType = "TEXT",
                                step = newStep,
                                required = newRequired,
                                active = true
                            )
                            newLabel = ""
                            newPlaceholder = ""
                        }
                    },
                    border = BorderStroke(1.dp, DeepGold),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { MokText("افزودن به لیست", color = TextPrimary) }
                Button(
                    onClick = { onSave(current.copy(fields = fields)) },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { MokText("ذخیره فرم ثبت‌نام") }
            }
        }
    }
}

@Composable
private fun SubPageQuickPublisherCard(onPublish: (CmsPage) -> Unit) {
    val allTargets = remember { SeedData.btmoWorldSubPages + SeedData.arcCoreSections }
    var selectedKey by remember { mutableStateOf(allTargets.first().first) }
    var pageTitle by remember { mutableStateOf("") }
    var pageContent by remember { mutableStateOf("") }

    BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MokText("انتشار سریع محتوای زیرصفحات MOK و ARC", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
            allTargets.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pair.forEach { (key, title, _) ->
                        FilterChip(
                            selected = selectedKey == key,
                            onClick = { selectedKey = key },
                            label = { MokText(title, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
            OutlinedTextField(value = pageTitle, onValueChange = { pageTitle = it }, label = { MokText("عنوان مطلب") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = pageContent, onValueChange = { pageContent = it }, label = { MokText("متن کامل برای انتشار عمومی") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (pageTitle.isNotBlank() && pageContent.isNotBlank()) {
                        onPublish(
                            CmsPage(
                                id = "",
                                categoryId = selectedKey,
                                title = pageTitle.trim(),
                                content = pageContent.trim(),
                                status = "PUBLISHED",
                                sortOrder = 1L
                            )
                        )
                        pageTitle = ""
                        pageContent = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                MokText("انتشار در زیرصفحه انتخاب‌شده", fontWeight = FontWeight.Normal)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminSupportAndNotifsSection(
    tickets: List<SupportTicket>,
    ticketMessages: List<SupportTicketMessage>,
    notifications: List<AppNotification>,
    onReplyTicket: (ticketId: String, body: String) -> Unit,
    onUpdateTicketStatus: (ticketId: String, status: String) -> Unit,
    onSendNotification: (title: String, body: String, category: String, routeKey: String) -> Unit,
    organizations: List<OrganizationItem> = emptyList(),
    isVoiceUploading: Boolean = false,
    onReplyTicketVoice: (ticketId: String, bytes: ByteArray, durationSec: Int, fileName: String) -> Unit = { _, _, _, _ -> },
    onSendNotificationFull: ((
        title: String,
        body: String,
        category: String,
        routeKey: String,
        targetUserId: String,
        targetRole: String,
        targetOrganizationId: String,
        imageUrl: String,
        status: String,
        scheduledAt: String
    ) -> Unit)? = null,
    onUpdateNotification: ((
        notificationId: String,
        title: String,
        body: String,
        category: String,
        routeKey: String,
        targetUserId: String,
        targetRole: String,
        targetOrganizationId: String,
        imageUrl: String,
        status: String,
        scheduledAt: String
    ) -> Unit)? = null,
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    editingNotification: AppNotification? = null,
    onSelectEditNotification: (AppNotification?) -> Unit = {},
    authToken: String = "",
    canManageNotifications: Boolean = true,
    canManageTickets: Boolean = true,
    onSendNotificationWithUpdate: ((
        title: String,
        body: String,
        category: String,
        routeKey: String,
        targetUserId: String,
        targetRole: String,
        targetOrganizationId: String,
        imageUrl: String,
        status: String,
        scheduledAt: String,
        targetVersionCode: Int,
        targetVersionName: String,
        downloadUrl: String,
        actionLabel: String
    ) -> Unit)? = null,
    onUpdateNotificationWithUpdate: ((
        notificationId: String,
        title: String,
        body: String,
        category: String,
        routeKey: String,
        targetUserId: String,
        targetRole: String,
        targetOrganizationId: String,
        imageUrl: String,
        status: String,
        scheduledAt: String,
        targetVersionCode: Int,
        targetVersionName: String,
        downloadUrl: String,
        actionLabel: String
    ) -> Unit)? = null,
    crmFacets: CrmFacets = CrmFacets(),
    audiencePreview: NotificationAudiencePreview? = null,
    onRequestAudiencePreview: (TargetedAudiencePayload) -> Unit = {},
    preselectedAudienceUsers: List<CrmMemberRecord> = emptyList(),
    onRemovePreselectedUser: (String) -> Unit = {},
    onClearPreselectedUsers: () -> Unit = {},
    onClearAudiencePreview: () -> Unit = {},
    onSendTargetedNotification: ((
        title: String,
        body: String,
        category: String,
        routeKey: String,
        audience: TargetedAudiencePayload,
        imageUrl: String,
        status: String,
        scheduledAt: String,
        targetVersionCode: Int,
        targetVersionName: String,
        downloadUrl: String,
        actionLabel: String
    ) -> Unit)? = null,
    onUpdateTargetedNotification: ((
        notificationId: String,
        title: String,
        body: String,
        category: String,
        routeKey: String,
        audience: TargetedAudiencePayload,
        imageUrl: String,
        status: String,
        scheduledAt: String,
        targetVersionCode: Int,
        targetVersionName: String,
        downloadUrl: String,
        actionLabel: String
    ) -> Unit)? = null,
    deliveryLogs: List<NotificationDeliveryLog> = emptyList(),
    onRefreshNotificationHistory: () -> Unit = {},
    adminTicketsPage: AdminTicketsPage? = null,
    ticketFilterQuery: TicketFilterQuery = TicketFilterQuery(),
    isTicketsLoading: Boolean = false,
    onTicketFilterQueryChange: ((TicketFilterQuery) -> TicketFilterQuery) -> Unit = {},
    onRefreshAdminTickets: () -> Unit = {},
    onOpenTicketWorkspace: (SupportTicket) -> Unit = {},
    onDeleteTicket: ((SupportTicket) -> Unit)? = null,
    onDeleteNotification: ((AppNotification) -> Unit)? = null,
    onViewTicketDetails: ((SupportTicket) -> Unit)? = null,
    onEditTicket: ((SupportTicket) -> Unit)? = null,
    onViewNotificationDetails: ((AppNotification) -> Unit)? = null,
    deletingTicketIds: Set<String> = emptySet(),
    deletingNotificationIds: Set<String> = emptySet()
) {
    if (canManageNotifications) {
        item {
            NotificationComposerCard(
                organizations = organizations,
                crmFacets = crmFacets,
                audiencePreview = audiencePreview,
                onRequestAudiencePreview = onRequestAudiencePreview,
                preselectedAudienceUsers = preselectedAudienceUsers,
                onRemovePreselectedUser = onRemovePreselectedUser,
                onClearPreselectedUsers = onClearPreselectedUsers,
                onClearAudiencePreview = onClearAudiencePreview,
                editingNotification = editingNotification,
                onClearEdit = { onSelectEditNotification(null) },
                onUploadImage = { fname, bytes, mime, onUploaded ->
                    onUploadMediaFile("notifications", fname, bytes, mime, onUploaded)
                },
                onSendFull = { title, body, category, routeKey, audience, imageUrl, status, scheduledAt, targetVersionCode, targetVersionName, downloadUrl, actionLabel ->
                    val targetUserId = audience.targetUserId
                    val targetRole = audience.targetRole
                    val targetOrganizationId = audience.targetOrganizationId
                    if (editingNotification != null && onUpdateTargetedNotification != null) {
                        onUpdateTargetedNotification(
                            editingNotification.id,
                            title,
                            body,
                            category,
                            routeKey,
                            audience,
                            imageUrl,
                            status,
                            scheduledAt,
                            targetVersionCode,
                            targetVersionName,
                            downloadUrl,
                            actionLabel
                        )
                        onSelectEditNotification(null)
                    } else if (editingNotification != null && onUpdateNotificationWithUpdate != null) {
                        onUpdateNotificationWithUpdate(
                            editingNotification.id,
                            title,
                            body,
                            category,
                            routeKey,
                            targetUserId,
                            targetRole,
                            targetOrganizationId,
                            imageUrl,
                            status,
                            scheduledAt,
                            targetVersionCode,
                            targetVersionName,
                            downloadUrl,
                            actionLabel
                        )
                        onSelectEditNotification(null)
                    } else if (editingNotification != null && onUpdateNotification != null) {
                        onUpdateNotification(
                            editingNotification.id,
                            title,
                            body,
                            category,
                            routeKey,
                            targetUserId,
                            targetRole,
                            targetOrganizationId,
                            imageUrl,
                            status,
                            scheduledAt
                        )
                        onSelectEditNotification(null)
                    } else if (onSendTargetedNotification != null) {
                        onSendTargetedNotification(
                            title,
                            body,
                            category,
                            routeKey,
                            audience,
                            imageUrl,
                            status,
                            scheduledAt,
                            targetVersionCode,
                            targetVersionName,
                            downloadUrl,
                            actionLabel
                        )
                    } else if (onSendNotificationWithUpdate != null) {
                        onSendNotificationWithUpdate(
                            title,
                            body,
                            category,
                            routeKey,
                            targetUserId,
                            targetRole,
                            targetOrganizationId,
                            imageUrl,
                            status,
                            scheduledAt,
                            targetVersionCode,
                            targetVersionName,
                            downloadUrl,
                            actionLabel
                        )
                    } else if (onSendNotificationFull != null) {
                        onSendNotificationFull(
                            title,
                            body,
                            category,
                            routeKey,
                            targetUserId,
                            targetRole,
                            targetOrganizationId,
                            imageUrl,
                            status,
                            scheduledAt
                        )
                    } else {
                        onSendNotification(title, body, category, routeKey)
                    }
                }
            )
        }
    }
    if (canManageTickets) {
        if (adminTicketsPage != null) {
            adminTicketDashboardSection(
                page = adminTicketsPage,
                query = ticketFilterQuery,
                isLoading = isTicketsLoading,
                onQueryChange = onTicketFilterQueryChange,
                onRefresh = onRefreshAdminTickets,
                onOpenTicketWorkspace = onOpenTicketWorkspace,
                onDeleteTicket = onDeleteTicket,
                onViewTicketDetails = onViewTicketDetails ?: onOpenTicketWorkspace,
                onEditTicket = onEditTicket ?: onOpenTicketWorkspace,
                deletingTicketIds = deletingTicketIds
            )
        } else {
            item {
                MokText(
                    "تیکت‌های پشتیبانی کاربران (${tickets.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
            if (tickets.isEmpty()) {
                item { MokText("تیکت پشتیبانی ثبت نشده است.", style = MaterialTheme.typography.bodySmall) }
            } else {
            items(tickets, key = { "adm_tkt_${it.id}" }) { ticket ->
                var adminReply by remember(ticket.id) { mutableStateOf("") }
                val msgs = ticketMessages.filter { it.ticketId == ticket.id }
                BetmoLuxuryGlassCard(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("admin_ticket_card_${ticket.id}")
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                MokText(ticket.subject, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                MokText("${ticket.userName} (${ticket.phone}) • ${ticket.category}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = TraditionalJade.copy(alpha = 0.16f)) {
                                MokText(ticketStatusPersian(ticket.status), style = MaterialTheme.typography.labelSmall, color = TraditionalJade, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                            }
                        }
                        AdminEntityActionBar(
                            viewTag = "admin_view_ticket_btn_${ticket.id}",
                            editTag = "admin_edit_ticket_btn_${ticket.id}",
                            deleteTag = "admin_delete_ticket_btn_${ticket.id}",
                            deleteLabel = "حذف تیکت",
                            canEdit = true,
                            canDelete = onDeleteTicket != null,
                            isDeleting = ticket.id in deletingTicketIds,
                            onView = { (onViewTicketDetails ?: onOpenTicketWorkspace).invoke(ticket) },
                            onEdit = { (onEditTicket ?: onOpenTicketWorkspace).invoke(ticket) },
                            onDelete = { onDeleteTicket?.invoke(ticket) }
                        )
                        HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))
                        msgs.takeLast(6).forEach { m ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (m.isAdmin) TraditionalJade.copy(alpha = 0.10f) else GoldLight.copy(alpha = 0.18f),
                                border = BorderStroke(0.7.dp, if (m.isAdmin) TraditionalJade.copy(alpha = 0.5f) else DeepGold.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        MokText(
                                            text = if (m.isAdmin) "پشتیبانی (${m.senderName})" else m.senderName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (m.isAdmin) TraditionalJade else DeepGold,
                                            fontWeight = FontWeight.Normal
                                        )
                                        val msgTime = m.createdAtText.ifBlank { m.createdAt?.let { JalaliCalendar.formatTimestamp(it) }.orEmpty() }
                                        if (msgTime.isNotBlank()) {
                                            MokText(
                                                text = msgTime,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DarkBrown.copy(alpha = 0.65f)
                                            )
                                        }
                                    }
                                    if (m.isVoiceMessage && m.audioUrl.isNotBlank()) {
                                        VoiceMessagePlayerRow(
                                            audioUrl = m.audioUrl,
                                            durationSec = m.durationSec,
                                            title = if (m.isAdmin) "پاسخ صوتی پشتیبانی" else "پیام صوتی کاربر",
                                            authToken = authToken,
                                            modifier = Modifier.testTag("admin_ticket_voice_player_${m.id}")
                                        )
                                    }
                                    if (m.body.isNotBlank() && (!m.isVoiceMessage || m.body != "پیام صوتی")) {
                                        MokText(m.body, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    }
                                }
                            }
                        }
                        MokStandardDropdown(
                            label = "وضعیت تیکت",
                            options = listOf("OPEN", "IN_PROGRESS", "ANSWERED", "CLOSED").map { st ->
                                MokDropdownOption(
                                    value = st,
                                    label = ticketStatusPersian(st),
                                    testTag = "admin_ticket_${ticket.id}_status_$st"
                                )
                            },
                            selectedValue = if (ticket.status.uppercase() == "NEW") "OPEN" else ticket.status.uppercase(),
                            onSelect = { st -> onUpdateTicketStatus(ticket.id, st) },
                            testTag = "admin_ticket_${ticket.id}_status_dropdown"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = adminReply,
                                onValueChange = { adminReply = it },
                                label = { MokText("پاسخ متنی پشتیبانی") },
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (adminReply.isNotBlank()) {
                                        onReplyTicket(ticket.id, adminReply)
                                        adminReply = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                                modifier = Modifier.height(48.dp)
                            ) { MokText("ارسال") }
                        }
                        VoiceMessageRecorderBar(
                            enabled = true,
                            requirePreviewBeforeSend = true,
                            isUploading = isVoiceUploading,
                            buttonLabel = "ضبط و ارسال پاسخ صوتی",
                            onVoiceRecorded = { fname, bytes, _, dur ->
                                onReplyTicketVoice(ticket.id, bytes, dur, fname)
                            },
                            modifier = Modifier.fillMaxWidth().testTag("admin_ticket_voice_recorder_${ticket.id}")
                        )
                    }
                }
            }
        }
        }
    }
    if (canManageNotifications && (notifications.isNotEmpty() || deliveryLogs.isNotEmpty())) {
        if (deliveryLogs.isNotEmpty() || onSendTargetedNotification != null) {
            adminNotificationDeliveryHistorySection(
                notifications = notifications,
                deliveryLogs = deliveryLogs,
                onRefreshHistory = onRefreshNotificationHistory,
                onSelectEditNotification = onSelectEditNotification,
                canEdit = onUpdateNotification != null || onUpdateNotificationWithUpdate != null,
                onViewNotificationDetails = onViewNotificationDetails,
                onDeleteNotification = onDeleteNotification,
                deletingNotificationIds = deletingNotificationIds
            )
        } else {
            item {
                MokText(
                    "اعلان‌ها، پیش‌نویس‌ها و وضعیت ارسال (${notifications.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
            items(notifications, key = { "adm_notif_${it.id}" }) { n ->
                val catLabel = MokPushNotificationManager.notificationCategoryPersian(n.category)
                val statusFa = when (n.status.uppercase()) {
                    "DRAFT" -> "پیش‌نویس"
                    "SCHEDULED" -> "زمان‌بندی‌شده"
                    else -> "منتشرشده"
                }
                val canEditNotif = onUpdateNotification != null || onUpdateNotificationWithUpdate != null
                BetmoLuxuryGlassCard(
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("admin_notif_row_${n.id}")
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Column(Modifier.fillMaxWidth()) {
                            MokText(n.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                            MokText(
                                text = "$catLabel • $statusFa • تحویل: ${n.deliveryStatus}${if (n.deliveredCount > 0) " (${n.deliveredCount} دستگاه)" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold
                            )
                        }
                        MokText(n.body, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        if (n.isAppUpdate && (n.targetVersionName.isNotBlank() || n.targetVersionCode > 0)) {
                            val verSummary = buildString {
                                if (n.targetVersionName.isNotBlank()) append("نسخه ${JalaliCalendar.toPersianDigits(n.targetVersionName)}")
                                if (n.targetVersionCode > 0) {
                                    if (isNotEmpty()) append(" ")
                                    append("(کد ${JalaliCalendar.toPersianDigits(n.targetVersionCode.toString())})")
                                }
                            }
                            MokText("مشخصات نسخه: $verSummary", style = MaterialTheme.typography.labelSmall, color = TraditionalJade, fontWeight = FontWeight.Normal)
                        }
                        if (n.scheduledAt.isNotBlank()) {
                            MokText("زمان انتشار: ${n.scheduledAt}", style = MaterialTheme.typography.labelSmall, color = ClassicalNavy)
                        }
                        HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))
                        AdminEntityActionBar(
                            viewTag = "admin_view_notif_btn_${n.id}",
                            editTag = "admin_edit_notif_btn_${n.id}",
                            deleteTag = "admin_delete_notif_btn_${n.id}",
                            deleteLabel = "حذف اعلان",
                            canEdit = canEditNotif,
                            canDelete = onDeleteNotification != null,
                            isDeleting = n.id in deletingNotificationIds,
                            onView = { onViewNotificationDetails?.invoke(n) ?: onSelectEditNotification(n) },
                            onEdit = { onSelectEditNotification(n) },
                            onDelete = { onDeleteNotification?.invoke(n) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotificationComposerCard(
    organizations: List<OrganizationItem>,
    crmFacets: CrmFacets,
    audiencePreview: NotificationAudiencePreview?,
    onRequestAudiencePreview: (TargetedAudiencePayload) -> Unit,
    preselectedAudienceUsers: List<CrmMemberRecord>,
    onRemovePreselectedUser: (String) -> Unit,
    onClearPreselectedUsers: () -> Unit,
    onClearAudiencePreview: () -> Unit = {},
    editingNotification: AppNotification?,
    onClearEdit: () -> Unit,
    onUploadImage: (fileName: String, bytes: ByteArray, mimeType: String, onUploaded: (String) -> Unit) -> Unit,
    onSendFull: (
        title: String,
        body: String,
        category: String,
        routeKey: String,
        audience: TargetedAudiencePayload,
        imageUrl: String,
        status: String,
        scheduledAt: String,
        targetVersionCode: Int,
        targetVersionName: String,
        downloadUrl: String,
        actionLabel: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember(editingNotification) { mutableStateOf(editingNotification?.title.orEmpty()) }
    var body by remember(editingNotification) { mutableStateOf(editingNotification?.body.orEmpty()) }
    var category by remember(editingNotification) { mutableStateOf(editingNotification?.category?.ifBlank { "ANNOUNCEMENT" } ?: "ANNOUNCEMENT") }
    var routeKey by remember(editingNotification) { mutableStateOf(editingNotification?.routeKey?.ifBlank { "PROGRAMS" } ?: "PROGRAMS") }
    var audienceMode by remember(editingNotification) {
        mutableStateOf(
            when {
                !editingNotification?.audienceMode.isNullOrBlank() -> editingNotification.audienceMode
                !editingNotification?.targetOrganizationId.isNullOrBlank() -> "ORG"
                !editingNotification?.targetRole.isNullOrBlank() -> "ROLE"
                !editingNotification?.targetUserId.isNullOrBlank() -> "USER"
                preselectedAudienceUsers.isNotEmpty() -> "SELECTED_USERS"
                else -> "ALL"
            }
        )
    }
    var targetRole by remember(editingNotification) { mutableStateOf(editingNotification?.targetRole.orEmpty()) }
    var targetOrgId by remember(editingNotification) { mutableStateOf(editingNotification?.targetOrganizationId.orEmpty()) }
    var targetUserId by remember(editingNotification) { mutableStateOf(editingNotification?.targetUserId.orEmpty()) }
    var targetSectionType by remember(editingNotification) { mutableStateOf(editingNotification?.targetSectionType.orEmpty()) }
    var targetSectionId by remember(editingNotification) { mutableStateOf(editingNotification?.targetSectionId.orEmpty()) }
    var targetMembershipStatus by remember(editingNotification) { mutableStateOf(editingNotification?.targetMembershipStatus.orEmpty()) }
    var imageUrl by remember(editingNotification) { mutableStateOf(editingNotification?.imageUrl.orEmpty()) }
    var publishStatus by remember(editingNotification) { mutableStateOf(editingNotification?.status?.ifBlank { "PUBLISHED" } ?: "PUBLISHED") }
    var scheduledAt by remember(editingNotification) { mutableStateOf(editingNotification?.scheduledAt.orEmpty()) }
    var targetVersionCodeText by remember(editingNotification) {
        mutableStateOf(editingNotification?.targetVersionCode?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var targetVersionName by remember(editingNotification) { mutableStateOf(editingNotification?.targetVersionName.orEmpty()) }
    var downloadUrl by remember(editingNotification) { mutableStateOf(editingNotification?.downloadUrl.orEmpty()) }
    var actionLabel by remember(editingNotification) { mutableStateOf(editingNotification?.actionLabel.orEmpty()) }
    var isUploadingImage by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isUploadingImage = true
        scope.launch {
            val payload = withContext(Dispatchers.IO) {
                val bytes = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }.getOrNull()
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                val name = "notif_${System.currentTimeMillis()}.jpg"
                Triple(name, bytes, mime)
            }
            val bytes = payload.second
            if (bytes != null && bytes.isNotEmpty()) {
                onUploadImage(payload.first, bytes, payload.third) { uploadedUrl ->
                    imageUrl = uploadedUrl
                    isUploadingImage = false
                }
            } else {
                isUploadingImage = false
            }
        }
    }

    val categories = listOf(
        "NEWS" to "اخبار",
        "ANNOUNCEMENT" to "اطلاعیه‌های رسمی",
        "EVENT" to "رویدادها",
        "PROGRAM" to "برنامه‌های اجرایی",
        "CALL" to "فراخوان‌ها",
        "MANAGEMENT" to "پیام‌های مهم مدیریتی",
        "APP_UPDATE" to "به‌روزرسانی برنامه"
    )
    val routeTargets = listOf(
        "HOME" to "خانه",
        "PROGRAMS" to "برنامه‌ها",
        "EVENTS" to "رویدادها",
        "BARG_RIZAN" to "برگ\u200Cریزان",
        "OUN_BA_MAN" to "اون با من",
        "NOTIFICATIONS" to "مرکز اعلان‌ها",
        "APP_UPDATE" to "جزئیات نسخه جدید"
    )
    val isAppUpdateCategory = category.equals("APP_UPDATE", ignoreCase = true) || category.equals("UPDATE", ignoreCase = true)
    val isDownloadUrlValid = downloadUrl.isBlank() || UrlUtils.isSafeUpdateDownloadUrl(downloadUrl.trim())
    val buildAudiencePayload: () -> TargetedAudiencePayload = {
        TargetedAudiencePayload(
            audienceMode = audienceMode,
            targetUserId = if (audienceMode == "USER") targetUserId.trim() else "",
            targetUserIds = if (audienceMode == "SELECTED_USERS" || (audienceMode == "CUSTOM" && preselectedAudienceUsers.isNotEmpty())) {
                preselectedAudienceUsers.map { it.userId }
            } else {
                emptyList()
            },
            targetRole = if (audienceMode == "ROLE" || audienceMode == "CUSTOM") targetRole.trim() else "",
            targetOrganizationId = when {
                audienceMode == "ORG" -> targetOrgId.trim()
                audienceMode == "SECTION" && targetSectionType == "ORGANIZATION" -> targetSectionId.trim()
                else -> ""
            },
            targetSectionType = if (audienceMode == "SECTION" || audienceMode == "CUSTOM") targetSectionType.trim() else "",
            targetSectionId = if (audienceMode == "SECTION" || audienceMode == "CUSTOM") targetSectionId.trim() else "",
            targetMembershipStatus = if (audienceMode == "MEMBERSHIP" || audienceMode == "CUSTOM") targetMembershipStatus.trim() else ""
        )
    }

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.testTag("admin_notification_composer_card")
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = ErrorRed)
                    MokText(
                        text = if (editingNotification == null) "انتشار اعلان و پوش نوتیفیکیشن جدید" else "ویرایش اعلان انتخاب‌شده",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }
                if (editingNotification != null) {
                    TextButton(onClick = onClearEdit) { MokText("لغو ویرایش", color = ErrorRed) }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { MokText("عنوان اعلان") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_notif_title_input")
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { MokText("متن اطلاعیه / یادداشت نسخه") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("admin_notif_body_input")
            )

            MokStandardDropdown(
                label = "دسته‌بندی اعلان",
                options = categories.map { (key, label) ->
                    MokDropdownOption(
                        value = key,
                        label = label,
                        testTag = "admin_notif_cat_$key"
                    )
                },
                selectedValue = category,
                onSelect = { key ->
                    category = key
                    if (key == "APP_UPDATE" && (routeKey == "HOME" || routeKey == "PROGRAMS")) {
                        routeKey = "APP_UPDATE"
                    }
                },
                testTag = "admin_notif_cat_dropdown"
            )

            if (isAppUpdateCategory) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TraditionalJade.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MokText(
                            text = "مشخصات انتشار نسخه جدید",
                            style = MaterialTheme.typography.labelLarge,
                            color = TraditionalJade,
                            fontWeight = FontWeight.Normal
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = targetVersionName,
                                onValueChange = { targetVersionName = it },
                                label = { MokText("نام نسخه (مثلاً 1.2)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("admin_notif_version_name_input")
                            )
                            OutlinedTextField(
                                value = targetVersionCodeText,
                                onValueChange = { input ->
                                    targetVersionCodeText = input.filter { it.isDigit() }.take(8)
                                },
                                label = { MokText("کد نسخه (مثلاً 3)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("admin_notif_version_code_input")
                            )
                        }
                        OutlinedTextField(
                            value = downloadUrl,
                            onValueChange = { downloadUrl = it },
                            label = { MokText("لینک امن دانلود یا صفحه انتشار (HTTPS)") },
                            singleLine = true,
                            isError = !isDownloadUrlValid,
                            modifier = Modifier.fillMaxWidth().testTag("admin_notif_download_url_input")
                        )
                        if (!isDownloadUrlValid) {
                            MokText(
                                text = "لینک دانلود باید با https:// یا آدرس سرور رسمی آغاز شود.",
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorRed
                            )
                        }
                        OutlinedTextField(
                            value = actionLabel,
                            onValueChange = { actionLabel = it },
                            label = { MokText("متن دکمه اقدام (اختیاری، مثلاً دریافت نسخه جدید)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_notif_action_label_input")
                        )
                    }
                }
            }

            TargetedNotificationAudienceSelector(
                audienceMode = audienceMode,
                onAudienceModeChange = { nextMode ->
                    if (nextMode != audienceMode) {
                        audienceMode = nextMode
                        if (nextMode != "ROLE" && nextMode != "CUSTOM") targetRole = ""
                        if (nextMode != "ORG") targetOrgId = ""
                        if (nextMode != "USER") targetUserId = ""
                        if (nextMode != "SECTION" && nextMode != "CUSTOM") {
                            targetSectionType = ""
                            targetSectionId = ""
                        }
                        if (nextMode != "MEMBERSHIP" && nextMode != "CUSTOM") {
                            targetMembershipStatus = ""
                        }
                        onClearAudiencePreview()
                    }
                },
                targetRole = targetRole,
                onTargetRoleChange = {
                    targetRole = it
                    onClearAudiencePreview()
                },
                targetOrgId = targetOrgId,
                onTargetOrgIdChange = {
                    targetOrgId = it
                    onClearAudiencePreview()
                },
                targetUserId = targetUserId,
                onTargetUserIdChange = {
                    targetUserId = it
                    onClearAudiencePreview()
                },
                targetSectionType = targetSectionType,
                onTargetSectionTypeChange = {
                    targetSectionType = it
                    onClearAudiencePreview()
                },
                targetSectionId = targetSectionId,
                onTargetSectionIdChange = {
                    targetSectionId = it
                    onClearAudiencePreview()
                },
                targetMembershipStatus = targetMembershipStatus,
                onTargetMembershipStatusChange = {
                    targetMembershipStatus = it
                    onClearAudiencePreview()
                },
                selectedUsers = preselectedAudienceUsers,
                onRemoveSelectedUser = onRemovePreselectedUser,
                onClearSelectedUsers = onClearPreselectedUsers,
                organizations = organizations,
                crmFacets = crmFacets,
                audiencePreview = audiencePreview,
                onRequestAudiencePreview = { onRequestAudiencePreview(buildAudiencePayload()) }
            )

            MokStandardDropdown(
                label = "صفحه مقصد پس از لمس اعلان",
                options = routeTargets.map { (r, l) ->
                    MokDropdownOption(
                        value = r,
                        label = l,
                        testTag = "admin_notif_route_$r"
                    )
                },
                selectedValue = routeKey,
                onSelect = { routeKey = it },
                testTag = "admin_notif_route_dropdown"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { MokText("لینک تصویر ضمیمه (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        imagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isUploadingImage,
                    border = BorderStroke(1.dp, DeepGold),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = "انتخاب تصویر اعلان", tint = DeepGold)
                    Spacer(Modifier.width(4.dp))
                    MokText(if (isUploadingImage) "در حال آپلود..." else "گالری", color = TextPrimary, style = MaterialTheme.typography.labelSmall)
                }
            }

            MokStandardDropdown(
                label = "وضعیت و زمان انتشار",
                options = listOf(
                    "PUBLISHED" to ("انتشار فوری" to SuccessGreen),
                    "DRAFT" to ("ذخیره پیش‌نویس" to FestivalAmber),
                    "SCHEDULED" to ("زمان‌بندی‌شده" to ClassicalNavy)
                ).map { (st, meta) ->
                    MokDropdownOption(
                        value = st,
                        label = meta.first,
                        badgeColor = meta.second,
                        testTag = "admin_notif_status_$st"
                    )
                },
                selectedValue = publishStatus,
                onSelect = { nextStatus ->
                    publishStatus = nextStatus
                    if (nextStatus != "SCHEDULED") {
                        scheduledAt = ""
                    }
                },
                testTag = "admin_notif_status_dropdown"
            )
            if (publishStatus == "SCHEDULED") {
                OutlinedTextField(
                    value = scheduledAt,
                    onValueChange = { scheduledAt = it },
                    label = { MokText("تاریخ و ساعت انتشار (ISO مانند 2026-12-20T18:00:00Z)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_notif_scheduled_at_input")
                )
            }

            Button(
                onClick = {
                    val trimmedUrl = downloadUrl.trim()
                    if (title.isNotBlank() && body.isNotBlank() && (!isAppUpdateCategory || isDownloadUrlValid)) {
                        val verCode = if (isAppUpdateCategory) (targetVersionCodeText.toIntOrNull() ?: 0) else 0
                        onSendFull(
                            title.trim(),
                            body.trim(),
                            category,
                            routeKey,
                            buildAudiencePayload(),
                            imageUrl.trim(),
                            publishStatus,
                            if (publishStatus == "SCHEDULED") scheduledAt.trim() else "",
                            verCode,
                            if (isAppUpdateCategory) targetVersionName.trim() else "",
                            if (isAppUpdateCategory) trimmedUrl else "",
                            if (isAppUpdateCategory) actionLabel.trim() else ""
                        )
                        if (editingNotification == null) {
                            title = ""
                            body = ""
                            imageUrl = ""
                            scheduledAt = ""
                            targetVersionCodeText = ""
                            targetVersionName = ""
                            downloadUrl = ""
                            actionLabel = ""
                        }
                    }
                },
                enabled = title.isNotBlank() && body.isNotBlank() && (!isAppUpdateCategory || isDownloadUrlValid),
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_send_notification_btn")
            ) {
                MokText(
                    text = when {
                        editingNotification != null -> "ذخیره تغییرات اعلان"
                        publishStatus == "DRAFT" -> "ذخیره پیش‌نویس اعلان"
                        publishStatus == "SCHEDULED" -> "ثبت اعلان زمان‌بندی‌شده"
                        isAppUpdateCategory -> "انتشار اطلاعیه به‌روزرسانی"
                        else -> "انتشار و ارسال اعلان فوری"
                    },
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun ProductEditDialog(
    initial: ProductItem?,
    onDismiss: () -> Unit,
    onUploadMedia: MediaUploadHandler? = null,
    onDeleteMedia: ((String) -> Unit)? = null,
    onSave: (ProductItem) -> Unit
) {
    var ownerType by remember { mutableStateOf(initial?.ownerType ?: "STORE") }
    var ownerId by remember { mutableStateOf(initial?.ownerId ?: "") }
    var ownerTitle by remember { mutableStateOf(initial?.ownerTitle ?: "") }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var productType by remember { mutableStateOf(initial?.productType ?: "PHYSICAL") }
    var categoryTitle by remember { mutableStateOf(initial?.categoryTitle ?: "") }
    var priceText by remember { mutableStateOf(initial?.priceText ?: "") }
    var saleStatus by remember { mutableStateOf(initial?.saleStatus ?: "AVAILABLE") }
    var purchaseLink by remember { mutableStateOf(initial?.purchaseLink ?: "") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var relatedEventId by remember { mutableStateOf(initial?.relatedEventId ?: "") }
    var featuredInBargRizan by remember { mutableStateOf(initial?.featuredInBargRizan ?: false) }
    var showcaseCategory by remember { mutableStateOf(initial?.showcaseCategory ?: "HOUSE") }
    var published by remember { mutableStateOf(initial?.published ?: true) }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = { MokText(if (initial == null) "افزودن محصول به کاتالوگ یکپارچه" else "ویرایش محصول", color = TextPrimary, fontWeight = FontWeight.Normal) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان محصول یا خدمت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                MokText("مالک محصول:", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("STORE", "HOUSE", "VENUE", "ORG").forEach { ot ->
                        FilterChip(selected = ownerType == ot, onClick = { ownerType = ot }, label = { MokText(ot, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                OutlinedTextField(value = ownerId, onValueChange = { ownerId = it }, label = { MokText("شناسه مالک (نمایشگاه/خانه/تالار/تشکل)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ownerTitle, onValueChange = { ownerTitle = it }, label = { MokText("نام نمایشی مالک") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PHYSICAL", "DIGITAL", "SERVICE", "COURSE").forEach { pt ->
                        FilterChip(selected = productType == pt, onClick = { productType = pt }, label = { MokText(pt, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("AVAILABLE", "INQUIRY", "SOLD_OUT").forEach { ss ->
                        FilterChip(selected = saleStatus == ss, onClick = { saleStatus = ss }, label = { MokText(ss, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                OutlinedTextField(value = categoryTitle, onValueChange = { categoryTitle = it }, label = { MokText("دسته‌بندی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { MokText("قیمت / تعرفه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = purchaseLink, onValueChange = { purchaseLink = it }, label = { MokText("لینک خرید یا ثبت سفارش") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                UniversalMediaUploadField(
                    label = "تصویر محصول",
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    kind = MediaUploadKind.IMAGE,
                    folder = "products",
                    primaryButtonLabel = "بارگذاری تصویر محصول",
                    optionalUrlLabel = "یا لینک تصویر محصول (اختیاری)",
                    onUpload = onUploadMedia,
                    onDeleteRemote = onDeleteMedia,
                    testTagPrefix = "product_image"
                )
                OutlinedTextField(value = relatedEventId, onValueChange = { relatedEventId = it }, label = { MokText("شناسه رویداد مرتبط (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = featuredInBargRizan, onCheckedChange = { featuredInBargRizan = it })
                    MokText("نمایش در ویترین ۴گانه برگ\u200Cریزان")
                }
                if (featuredInBargRizan) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("HALL", "CLUB", "HOUSE", "SOCIETY").forEach { sc ->
                            FilterChip(selected = showcaseCategory == sc, onClick = { showcaseCategory = sc }, label = { MokText(sc, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = published, onCheckedChange = { published = it })
                    MokText("منتشرشده")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    MokText("فعال")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onSave(
                        ProductItem(
                            id = initial?.id ?: "",
                            ownerType = ownerType,
                            ownerId = ownerId.trim(),
                            ownerTitle = ownerTitle.trim(),
                            title = title.trim(),
                            description = description.trim(),
                            productType = productType,
                            categoryTitle = categoryTitle.trim(),
                            priceText = priceText.trim(),
                            saleStatus = saleStatus,
                            purchaseLink = purchaseLink.trim(),
                            imageUrl = imageUrl.trim(),
                            relatedEventId = relatedEventId.trim(),
                            published = published,
                            featuredInBargRizan = featuredInBargRizan,
                            showcaseCategory = if (featuredInBargRizan) showcaseCategory else "",
                            showcaseRank = initial?.showcaseRank ?: 1L,
                            sortOrder = initial?.sortOrder ?: 10L,
                            active = active
                        )
                    )
                    onDismiss()
                }
            }) { MokText("ذخیره محصول") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { MokText("انصراف") } }
    )
}

fun LazyListScope.adminSuggestionsSection(
    suggestions: List<SuggestionItem>,
    onUpdateSuggestion: (suggestionId: String, status: String, adminResponse: String, isPublicFeatured: Boolean) -> Unit
) {
    item {
        MokText(
            text = "پیشنهادها و ایده‌های پورتال MOK (${suggestions.size})",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Normal
        )
    }
    if (suggestions.isEmpty()) {
        item { MokText("هنوز پیشنهادی در پورتال ثبت نشده است.", style = MaterialTheme.typography.bodySmall) }
    } else {
        items(suggestions, key = { "adm_sug_${it.id}" }) { sug ->
            var replyText by remember(sug.id) { mutableStateOf(sug.adminResponse) }
            var selectedStatus by remember(sug.id) { mutableStateOf(sug.status) }
            var isFeatured by remember(sug.id) { mutableStateOf(sug.isPublicFeatured) }
            val cat = SuggestionCategory.fromKey(sug.category)

            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("admin_suggestion_card_${sug.id}")
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText(sug.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText(
                        text = "${cat.titleFa} • ${sug.authorName.ifBlank { "کاربر MOK" }} ${if (sug.authorPhone.isNotBlank()) "(${sug.authorPhone})" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGold
                    )
                    MokText(sug.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary)

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SuggestionStatus.entries.forEach { st ->
                            FilterChip(
                                selected = selectedStatus == st.key,
                                onClick = { selectedStatus = st.key },
                                label = { MokText(st.titleFa, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("admin_sug_status_${sug.id}_${st.key}")
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isFeatured, onCheckedChange = { isFeatured = it })
                        MokText("انتشار عمومی در پورتال پیشنهادات (منتخب)", style = MaterialTheme.typography.bodySmall)
                    }

                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        label = { MokText("پاسخ کارگروه MOK") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_sug_reply_input_${sug.id}")
                    )

                    Button(
                        onClick = { onUpdateSuggestion(sug.id, selectedStatus, replyText, isFeatured) },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_sug_save_btn_${sug.id}")
                    ) {
                        MokText("ذخیره بررسی و پاسخ", fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
    }
}

fun LazyListScope.adminNotableMembersSection(
    members: List<NotableMember>,
    onAddMember: () -> Unit,
    onEditMember: (NotableMember) -> Unit,
    onDeleteMember: (String) -> Unit
) {
    item {
        MokText(
            text = "مدیریت روزنامه اعضای شاخص MOK (${members.size})",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Normal
        )
    }
    item {
        Button(
            onClick = onAddMember,
            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_add_notable_member_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            MokText("افزودن عضو شاخص جدید به روزنامه افتخار", fontWeight = FontWeight.Normal)
        }
    }
    if (members.isEmpty()) {
        item {
            MokText(
                text = "هنوز عضو شاخصی ثبت نشده است. برای جلوگیری از نمایش داده‌های ساختگی، بخش عمومی تا زمان ثبت اعضای واقعی خالی نمایش داده می‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = DeepGold
            )
        }
    } else {
        items(members, key = { "adm_honor_${it.id}" }) { m ->
            val sec = NotableMemberSector.fromKey(m.sector)
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        MokText(
                            text = "${m.fullName}${if (m.featured) " (تیتر اول)" else ""}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "${sec.titleFa} • ${m.titleOrRole} • ${if (m.published) "منتشرشده" else "پیش‌نویس"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onEditMember(m) }) {
                        Icon(Icons.Default.Edit, contentDescription = "ویرایش عضو شاخص", tint = DarkBrown)
                    }
                    IconButton(onClick = { onDeleteMember(m.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف عضو شاخص", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
fun NotableMemberEditDialog(
    initial: NotableMember?,
    onDismiss: () -> Unit,
    onUploadPhoto: (fileName: String, bytes: ByteArray, mimeType: String, onUploaded: (String) -> Unit) -> Unit,
    onSave: (NotableMember) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf(initial?.fullName ?: "") }
    var titleOrRole by remember { mutableStateOf(initial?.titleOrRole ?: "") }
    var sector by remember { mutableStateOf(initial?.sector ?: NotableMemberSector.GOLDEN_ANGELS.key) }
    var organizationOrGroup by remember { mutableStateOf(initial?.organizationOrGroup ?: "") }
    var instrumentOrSpecialty by remember { mutableStateOf(initial?.instrumentOrSpecialty ?: "") }
    var achievementQuote by remember { mutableStateOf(initial?.achievementQuote ?: "") }
    var story by remember { mutableStateOf(initial?.story ?: "") }
    var photoUrl by remember { mutableStateOf(initial?.photoUrl ?: "") }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }
    var published by remember { mutableStateOf(initial?.published ?: true) }
    var uploadNote by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val readResult = withContext(Dispatchers.IO) {
                    runCatching {
                        val cr = context.contentResolver
                        val mime = cr.getType(uri) ?: "image/jpeg"
                        var name = "notable_member.jpg"
                        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                            if (c.moveToFirst()) {
                                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (idx >= 0) name = c.getString(idx) ?: name
                            }
                        }
                        val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                        Triple(name, bytes, mime)
                    }
                }
                readResult.fold(
                    onSuccess = { (name, bytes, mime) ->
                        if (bytes.isEmpty()) {
                            uploadNote = "خواندن فایل تصویر ناموفق بود."
                        } else {
                            uploadNote = "در حال بارگذاری تصویر..."
                            onUploadPhoto(name, bytes, mime) { url ->
                                photoUrl = url
                                uploadNote = "تصویر با موفقیت بارگذاری و متصل شد."
                            }
                        }
                    },
                    onFailure = {
                        uploadNote = "امکان خواندن تصویر انتخاب‌شده وجود ندارد."
                    }
                )
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            MokText(
                text = if (initial == null) "ثبت عضو شاخص در روزنامه افتخار" else "ویرایش مشخصات عضو شاخص",
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { MokText("نام و نام خانوادگی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("notable_dialog_name_input")
                )
                OutlinedTextField(
                    value = titleOrRole,
                    onValueChange = { titleOrRole = it },
                    label = { MokText("عنوان افتخار یا نقش برجسته") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("notable_dialog_role_input")
                )
                MokText("بخش مرتبط:", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NotableMemberSector.entries.forEach { sec ->
                        FilterChip(
                            selected = sector == sec.key,
                            onClick = { sector = sec.key },
                            label = { MokText(sec.titleFa, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("notable_dialog_sector_${sec.key}")
                        )
                    }
                }
                OutlinedTextField(
                    value = organizationOrGroup,
                    onValueChange = { organizationOrGroup = it },
                    label = { MokText("تشکل / کلوب / تالار مرتبط") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instrumentOrSpecialty,
                    onValueChange = { instrumentOrSpecialty = it },
                    label = { MokText("ساز یا تخصص هنری") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = achievementQuote,
                    onValueChange = { achievementQuote = it },
                    label = { MokText("جمله افتخار / نقل‌قول تیتر") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = story,
                    onValueChange = { story = it },
                    label = { MokText("معرفی کامل، فعالیت‌ها و دستاوردها") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = DeepGold)
                        Spacer(Modifier.width(6.dp))
                        MokText("انتخاب تصویر عضو از گالری", color = TextPrimary)
                    }
                }
                if (uploadNote.isNotBlank()) {
                    MokText(uploadNote, style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
                }
                OutlinedTextField(
                    value = photoUrl,
                    onValueChange = { photoUrl = it },
                    label = { MokText("یا نشانی مستقیم تصویر (HTTPS URL)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (photoUrl.isNotBlank()) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = "پیش‌نمایش تصویر",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = featured, onCheckedChange = { featured = it })
                    MokText("نمایش به‌عنوان چهره ممتاز (تیتر اول شماره)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = published, onCheckedChange = { published = it })
                    MokText("انتشار عمومی در روزنامه اعضای شاخص")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.isNotBlank() && titleOrRole.isNotBlank()) {
                        onSave(
                            NotableMember(
                                id = initial?.id ?: "",
                                fullName = fullName.trim(),
                                titleOrRole = titleOrRole.trim(),
                                sector = sector,
                                organizationOrGroup = organizationOrGroup.trim(),
                                instrumentOrSpecialty = instrumentOrSpecialty.trim(),
                                achievementQuote = achievementQuote.trim(),
                                story = story.trim(),
                                photoUrl = photoUrl.trim(),
                                editionTitle = initial?.editionTitle ?: "ویژه‌نامه افتخار MOK",
                                featured = featured,
                                published = published,
                                sortOrder = initial?.sortOrder ?: 1L,
                                createdAtText = initial?.createdAtText ?: ""
                            )
                        )
                        onDismiss()
                    }
                },
                enabled = fullName.isNotBlank() && titleOrRole.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                modifier = Modifier.testTag("notable_dialog_save_btn")
            ) {
                MokText("ذخیره عضو شاخص")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                MokText("انصراف", color = TextPrimary)
            }
        }
    )
}

