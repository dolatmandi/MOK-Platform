package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ContactSettings
import com.example.data.model.NotableMember
import com.example.data.model.NotableMemberSector
import com.example.data.model.PortalAuthSession
import com.example.data.model.SuggestionCategory
import com.example.data.model.SuggestionItem
import com.example.data.model.SuggestionStatus
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoEmptyStateCard
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.GlobalAdminAddButton
import com.example.ui.components.GlobalAdminCardActionsRow
import com.example.ui.components.GlobalAdminDeleteConfirmDialog
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

@Composable
fun ProposalsPortalScreen(
    portalSession: PortalAuthSession,
    suggestions: List<SuggestionItem>,
    contactSettings: ContactSettings,
    onSubmitSuggestion: (title: String, category: String, description: String) -> Unit,
    onRequireAuth: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenSupportTickets: () -> Unit = onOpenContact
) {
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(SuggestionCategory.PLATFORM_UX.key) }
    var description by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("ALL") } // ALL, MINE, FEATURED

    val visibleSuggestions = remember(suggestions, activeFilter, portalSession.userId) {
        when (activeFilter) {
            "MINE" -> suggestions.filter { portalSession.authenticated && it.userId == portalSession.userId }
            "FEATURED" -> suggestions.filter { it.isPublicFeatured || it.status == SuggestionStatus.IMPLEMENTED.key }
            else -> suggestions
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("proposals_portal_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(accentColor = ContemporaryTeal) {
                BetmoAccentBadge(text = "ارتباط و مشارکت اعضا", accentColor = GoldAccent)
                MokText(
                    text = "انتقادات، پیشنهادات و پشتیبانی MOK",
                    style = MaterialTheme.typography.headlineSmall,
                    color = WarmWhite,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = "صدای شما در شکل‌گیری و ارتقای خدمات جامعه موسیقی کرمانشاه",
                    style = MaterialTheme.typography.titleSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = "انتقادات، پیشنهادهای بهبود برنامه و نیازهای پشتیبانی خود را ثبت کنید، از تیکت پشتیبانی استفاده نمایید یا مستقیماً با کارشناسان MOK در ارتباط باشید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmWhite.copy(alpha = 0.90f)
                )
            }
        }

        item {
            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("suggestions_support_actions_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.SupportAgent, contentDescription = null, tint = DeepGold)
                        MokText(
                            text = "دسترسی سریع پشتیبانی و پیگیری",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenSupportTickets,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ClassicalNavy,
                                contentColor = WarmWhite
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("suggestions_support_tickets_btn")
                        ) {
                            Icon(Icons.Default.ConfirmationNumber, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            MokText("ثبت تیکت پشتیبانی", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onOpenContact,
                            border = BorderStroke(1.2.dp, DeepGold),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("suggestions_direct_contact_btn")
                        ) {
                            MokText("تماس مستقیم با ما", color = TextPrimary, fontWeight = FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.testTag("suggestion_form_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Lightbulb, contentDescription = null, tint = DeepGold)
                        MokText(
                            text = "ثبت پیشنهاد یا ایده جدید",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }

                    if (!portalSession.authenticated) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = GoldLight.copy(alpha = 0.28f),
                            border = BorderStroke(1.dp, GoldAccent)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MokText(
                                    text = "برای ثبت و پیگیری پیشنهادهای خود در پورتال، ابتدا با حساب کاربری وارد شوید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                                OutlinedButton(
                                    onClick = onRequireAuth,
                                    border = BorderStroke(1.dp, DarkBrown),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("suggestion_auth_prompt_btn")
                                ) {
                                    MokText("ورود / ثبت‌نام برای ثبت پیشنهاد", color = TextPrimary, fontWeight = FontWeight.Normal)
                                }
                            }
                        }
                    }

                    MokText(
                        text = "حوزه پیشنهاد:",
                        style = MaterialTheme.typography.labelMedium,
                        color = DeepGold,
                        fontWeight = FontWeight.Normal
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SuggestionCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat.key,
                                onClick = { selectedCategory = cat.key },
                                label = { MokText(cat.titleFa, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("suggestion_category_${cat.key}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { MokText("عنوان پیشنهاد") },
                        placeholder = { MokText("مثال: برگزاری شب سازهای کُردی یا افزودن قابلیت جدید") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("suggestion_title_input")
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { MokText("شرح کامل ایده و پیشنهاد") },
                        placeholder = { MokText("هدف، مخاطبان و چگونگی اجرا را توضیح دهید...") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("suggestion_desc_input")
                    )

                    LuxuryGoldButton(
                        onClick = {
                            if (!portalSession.authenticated) {
                                onRequireAuth()
                            } else {
                                val cleanTitle = title.trim()
                                val cleanDesc = description.trim()
                                onSubmitSuggestion(cleanTitle, selectedCategory, cleanDesc)
                                if (cleanTitle.length >= 3 && cleanDesc.length >= 5) {
                                    title = ""
                                    description = ""
                                }
                            }
                        },
                        darkStyle = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("suggestion_submit_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        MokText("ارسال پیشنهاد به کارگروه MOK", fontWeight = FontWeight.Normal)
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MokText(
                    text = "پیشنهادهای ثبت‌شده و پاسخ کارگروه (${visibleSuggestions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to "همه پیشنهادها",
                        "MINE" to "پیشنهادهای من",
                        "FEATURED" to "برگزیده و اجراشده"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = activeFilter == key,
                            onClick = { activeFilter = key },
                            label = { MokText(label) },
                            modifier = Modifier.testTag("suggestion_filter_$key")
                        )
                    }
                }
            }
        }

        if (visibleSuggestions.isEmpty()) {
            item {
                BetmoEmptyStateCard(
                    title = "هنوز پیشنهادی در این بخش نمایش داده نشده است",
                    subtitle = "اولین پیشنهاد سازنده خود را از فرم بالا ارسال کنید تا کارگروه توسعه MOK آن را بررسی و پاسخ‌گذاری کند.",
                    isEditor = false,
                    onOpenAdmin = {},
                    onContactSupport = onOpenContact
                )
            }
        } else {
            items(visibleSuggestions, key = { it.id }) { item ->
                SuggestionItemCard(item = item)
            }
        }

        item {
            BetmoContactFooter(
                contactSettings = contactSettings,
                onOpenContactPage = onOpenContact
            )
        }
    }
}

@Composable
private fun SuggestionItemCard(item: SuggestionItem) {
    val status = SuggestionStatus.fromKey(item.status)
    val category = SuggestionCategory.fromKey(item.category)
    val statusColor = when (status) {
        SuggestionStatus.IMPLEMENTED -> SuccessGreen
        SuggestionStatus.ACCEPTED -> TraditionalJade
        SuggestionStatus.REVIEWED -> ContemporaryTeal
        SuggestionStatus.ARCHIVED -> Color.Gray
        SuggestionStatus.PENDING -> FestivalAmber
    }

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.testTag("suggestion_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BetmoAccentBadge(text = category.titleFa, accentColor = ClassicalNavy)
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = statusColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                ) {
                    MokText(
                        text = status.titleFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            MokText(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )

            MokText(
                text = item.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = "ثبت‌کننده: ${item.authorName.ifBlank { "عضو MOK" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGold
                )
                if (item.createdAtText.isNotBlank()) {
                    MokText(
                        text = item.createdAtText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (item.adminResponse.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TraditionalJade.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MokText(
                            text = "پاسخ کارگروه MOK:",
                            style = MaterialTheme.typography.labelMedium,
                            color = TraditionalJade,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = item.adminResponse,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NotableMembersGazetteScreen(
    members: List<NotableMember>,
    isEditor: Boolean,
    contactSettings: ContactSettings,
    onOpenAdminHonorRoll: () -> Unit,
    onOpenContact: () -> Unit,
    portalSession: PortalAuthSession = PortalAuthSession(),
    onUploadMemberPhoto: ((fileName: String, bytes: ByteArray, mimeType: String, onUploaded: (String) -> Unit) -> Unit)? = null,
    onSaveNotableMember: ((NotableMember) -> Unit)? = null,
    onDeleteNotableMember: ((String) -> Unit)? = null
) {
    var selectedSector by remember { mutableStateOf("ALL") }
    var inspectingMember by remember { mutableStateOf<NotableMember?>(null) }
    var editingMemberDialog by remember { mutableStateOf<Pair<Boolean, NotableMember?>>(false to null) }
    var deletingMemberTarget by remember { mutableStateOf<NotableMember?>(null) }
    val canManageMembers = portalSession.isAdminSession && (
        portalSession.hasPermission("PAGES") || portalSession.hasPermission("ARTISTS")
        )

    val filteredMembers = remember(members, selectedSector) {
        val base = if (selectedSector == "ALL") members
        else members.filter { NotableMemberSector.fromKey(it.sector).key == selectedSector }
        base.sortedWith(compareByDescending<NotableMember> { it.featured }.thenBy { it.sortOrder })
    }

    val leadSpotlight = filteredMembers.firstOrNull { it.featured } ?: filteredMembers.firstOrNull()
    val secondaryMembers = remember(filteredMembers, leadSpotlight) {
        if (leadSpotlight == null) emptyList()
        else filteredMembers.filterNot { it.id == leadSpotlight.id }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(ParchmentCream, CreamBg, ParchmentCream))
            )
            .testTag("notable_members_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Classic Honor-Roll Gazette Masthead
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gazette_masthead"),
                shape = RoundedCornerShape(20.dp),
                color = ParchmentCream,
                border = BorderStroke(2.dp, DarkBrown),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .padding(6.dp)
                        .border(1.dp, DeepGold, RoundedCornerShape(15.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Newspaper, contentDescription = null, tint = StageBurgundy)
                        MokText(
                            text = "نشریه رسمی افتخار جامعه موسیقی کرمانشاه",
                            style = MaterialTheme.typography.labelMedium,
                            color = StageBurgundy,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    HorizontalDivider(thickness = 2.dp, color = DarkBrown)
                    MokText(
                        text = "روزنامه اعضای شاخص MOK",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center
                    )
                    MokText(
                        text = "ویژه‌نامه معرفی چهره‌های ممتاز، برگزیدگان و فعالان برجسته در بخش‌های Golden Angels، کلوب‌ها، تالارها و اطلس هنرمندان",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepGold,
                        textAlign = TextAlign.Center
                    )
                    HorizontalDivider(thickness = 1.dp, color = DeepGold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MokText(
                            text = "۴ بخش رسمی افتخار",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                        MokText(
                            text = "داده‌های زنده از سرور MOK",
                            style = MaterialTheme.typography.labelSmall,
                            color = TraditionalJade,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }

        // 4 Requested Sector Filters + All
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedSector == "ALL",
                    onClick = { selectedSector = "ALL" },
                    label = { MokText("همه بخش‌ها (${members.size})") },
                    modifier = Modifier.testTag("gazette_sector_ALL")
                )
                NotableMemberSector.entries.forEach { sec ->
                    val count = members.count { NotableMemberSector.fromKey(it.sector) == sec }
                    FilterChip(
                        selected = selectedSector == sec.key,
                        onClick = { selectedSector = sec.key },
                        label = { MokText("${sec.titleFa} ($count)") },
                        modifier = Modifier.testTag("gazette_sector_${sec.key}")
                    )
                }
            }
        }

        if (canManageMembers && onSaveNotableMember != null) {
            item(key = "gazette_admin_add_banner") {
                GlobalAdminAddButton(
                    label = "مدیریت سریع اعضای شاخص روزنامه",
                    testTagName = "gazette_admin_add_btn",
                    onClick = { editingMemberDialog = true to null }
                )
            }
        }

        if (filteredMembers.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.4.dp, DeepGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notable_members_empty_notice")
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stars,
                            contentDescription = null,
                            tint = DeepGold,
                            modifier = Modifier.size(40.dp)
                        )
                        MokText(
                            text = if (members.isEmpty()) {
                                "فهرست اعضای شاخص در این شماره هنوز از سرور منتشر نشده است"
                            } else {
                                "در بخش انتخاب‌شده هنوز عضو شاخصی ثبت نشده است"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal,
                            textAlign = TextAlign.Center
                        )
                        MokText(
                            text = "اطلاعات این روزنامه منحصراً از داده‌های واقعی ثبت‌شده روی سرور MOK نمایش داده می‌شود و هیچ پروفایل آزمایشی یا ساختگی در آن قرار نمی‌گیرد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (isEditor) {
                            LuxuryGoldButton(
                                onClick = onOpenAdminHonorRoll,
                                darkStyle = true,
                                modifier = Modifier.testTag("gazette_admin_manage_btn")
                            ) {
                                MokText("ثبت عضو شاخص در پنل مدیریت")
                            }
                        }
                    }
                }
            }
        } else {
            // Lead Spotlight Newspaper Article
            if (leadSpotlight != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        GazetteSpotlightCard(
                            member = leadSpotlight,
                            onClick = { inspectingMember = leadSpotlight }
                        )
                        if (canManageMembers && onSaveNotableMember != null) {
                            GlobalAdminCardActionsRow(
                                onEdit = { editingMemberDialog = true to leadSpotlight },
                                onDelete = onDeleteNotableMember?.let { { deletingMemberTarget = leadSpotlight } },
                                editTag = "gazette_admin_edit_${leadSpotlight.id}",
                                deleteTag = "gazette_admin_delete_${leadSpotlight.id}"
                            )
                        }
                    }
                }
            }

            // Classic Multi-Column Gazette Honor Frames
            val rows = secondaryMembers.chunked(2)
            items(rows.size) { rowIdx ->
                val pair = rows[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { member ->
                        Column(modifier = Modifier.weight(1f)) {
                            GazetteColumnMemberCard(
                                member = member,
                                onClick = { inspectingMember = member },
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (canManageMembers && onSaveNotableMember != null) {
                                GlobalAdminCardActionsRow(
                                    onEdit = { editingMemberDialog = true to member },
                                    onDelete = onDeleteNotableMember?.let { { deletingMemberTarget = member } },
                                    editTag = "gazette_admin_edit_${member.id}",
                                    deleteTag = "gazette_admin_delete_${member.id}"
                                )
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        item {
            MusicalRhythmDivider(accentColor = DeepGold)
            Spacer(Modifier.height(6.dp))
            BetmoContactFooter(
                contactSettings = contactSettings,
                onOpenContactPage = onOpenContact
            )
        }
    }

    inspectingMember?.let { member ->
        val sector = NotableMemberSector.fromKey(member.sector)
        AlertDialog(
            onDismissRequest = { inspectingMember = null },
            containerColor = ParchmentCream,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BetmoAccentBadge(text = "${sector.titleFa} • ${sector.badgeLabel}", accentColor = Color(sector.accentHex))
                    MokText(
                        text = member.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = member.titleOrRole,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DeepGold,
                        fontWeight = FontWeight.Normal
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NotableMemberPortrait(
                        fullName = member.fullName,
                        photoUrl = member.photoUrl,
                        accentColor = Color(sector.accentHex),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )
                    if (member.organizationOrGroup.isNotBlank() || member.instrumentOrSpecialty.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WarmWhite,
                            border = BorderStroke(1.dp, GoldHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (member.organizationOrGroup.isNotBlank()) {
                                    MokText("تشکل / مجموعه: ${member.organizationOrGroup}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                                if (member.instrumentOrSpecialty.isNotBlank()) {
                                    MokText("شاخه / ساز تخصصی: ${member.instrumentOrSpecialty}", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                                }
                            }
                        }
                    }
                    if (member.achievementQuote.isNotBlank()) {
                        MokText(
                            text = "«${member.achievementQuote}»",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StageBurgundy,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    if (member.story.isNotBlank()) {
                        MokText(
                            text = member.story,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { inspectingMember = null },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                ) {
                    MokText("بستن")
                }
            }
        )
    }

    if (editingMemberDialog.first && canManageMembers && onSaveNotableMember != null) {
        NotableMemberEditDialog(
            initial = editingMemberDialog.second,
            onDismiss = { editingMemberDialog = false to null },
            onUploadPhoto = onUploadMemberPhoto ?: { _, _, _, _ -> },
            onSave = { member ->
                onSaveNotableMember(member)
                editingMemberDialog = false to null
            }
        )
    }

    deletingMemberTarget?.let { target ->
        if (canManageMembers && onDeleteNotableMember != null) {
            GlobalAdminDeleteConfirmDialog(
                itemTitle = target.fullName,
                confirmTag = "gazette_admin_confirm_delete_btn",
                onConfirm = {
                    onDeleteNotableMember(target.id)
                    deletingMemberTarget = null
                },
                onDismiss = { deletingMemberTarget = null }
            )
        }
    }
}

@Composable
private fun GazetteSpotlightCard(
    member: NotableMember,
    onClick: () -> Unit
) {
    val sector = NotableMemberSector.fromKey(member.sector)
    val accent = Color(sector.accentHex)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("gazette_member_card_${member.id}"),
        shape = RoundedCornerShape(22.dp),
        color = WarmWhite,
        border = BorderStroke(1.8.dp, MetallicGoldBrush),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                    MokText(
                        text = if (member.featured) "تیتر اول شماره • چهره ممتاز" else "ستون ویژه روزنامه",
                        style = MaterialTheme.typography.labelMedium,
                        color = StageBurgundy,
                        fontWeight = FontWeight.Normal
                    )
                }
                BetmoAccentBadge(text = sector.titleFa, accentColor = accent)
            }

            NotableMemberPortrait(
                fullName = member.fullName,
                photoUrl = member.photoUrl,
                accentColor = accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            )

            MokText(
                text = member.fullName,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )

            MokText(
                text = member.titleOrRole,
                style = MaterialTheme.typography.titleSmall,
                color = DeepGold,
                fontWeight = FontWeight.Normal
            )

            if (member.organizationOrGroup.isNotBlank() || member.instrumentOrSpecialty.isNotBlank()) {
                MokText(
                    text = listOfNotNull(
                        member.organizationOrGroup.takeIf { it.isNotBlank() },
                        member.instrumentOrSpecialty.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.labelMedium,
                    color = ClassicalNavy
                )
            }

            if (member.achievementQuote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ParchmentCream,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MokText(
                        text = "«${member.achievementQuote}»",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (member.story.isNotBlank()) {
                MokText(
                    text = member.story,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GazetteColumnMemberCard(
    member: NotableMember,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sector = NotableMemberSector.fromKey(member.sector)
    val accent = Color(sector.accentHex)

    Surface(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("gazette_member_card_${member.id}"),
        shape = RoundedCornerShape(18.dp),
        color = WarmWhite,
        border = BorderStroke(1.2.dp, DarkBrown.copy(alpha = 0.35f)),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NotableMemberPortrait(
                fullName = member.fullName,
                photoUrl = member.photoUrl,
                accentColor = accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            )
            BetmoAccentBadge(text = sector.titleFa, accentColor = accent)
            MokText(
                text = member.fullName,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            MokText(
                text = member.titleOrRole,
                style = MaterialTheme.typography.labelSmall,
                color = DeepGold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (member.instrumentOrSpecialty.isNotBlank()) {
                MokText(
                    text = member.instrumentOrSpecialty,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NotableMemberPortrait(
    fullName: String,
    photoUrl: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = LuxuryBlack,
        border = BorderStroke(1.4.dp, GoldAccent)
    ) {
        if (photoUrl.isNotBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "تصویر $fullName",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(accentColor.copy(alpha = 0.85f), LuxuryBlack)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = GoldLight.copy(alpha = 0.2f),
                        border = BorderStroke(1.2.dp, GoldLight)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "تصویر $fullName",
                            tint = GoldLight,
                            modifier = Modifier
                                .padding(12.dp)
                                .size(30.dp)
                        )
                    }
                    MokText(
                        text = fullName.take(22),
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmWhite,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun CreateOrganizationDialog(
    initialName: String,
    initialPhone: String,
    onDismiss: () -> Unit,
    onSubmit: (
        userName: String,
        phone: String,
        orgName: String,
        orgCategory: String,
        targetAudience: String,
        description: String
    ) -> Unit
) {
    var userName by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var orgName by remember { mutableStateOf("") }
    var orgCategory by remember { mutableStateOf("تشکل دانشجویی / هنری") }
    var targetAudience by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    val dialogColors = com.example.ui.theme.rememberMokResolvedColors(
        componentId = "dialog_create_organization",
        sectionId = com.example.ui.theme.MokThemeSections.ORGANIZATIONS,
        defaultContainerColor = WarmWhite,
        defaultTitleColor = TextPrimary,
        defaultTextColor = TextPrimary,
        defaultIconColor = DeepGold
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (dialogColors.hasSurfaceOverride || dialogColors.hasBackgroundOverride) dialogColors.containerColor else WarmWhite,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    Icons.Default.AddBusiness,
                    contentDescription = null,
                    tint = if (dialogColors.hasIconOverride) dialogColors.iconTintColor else DeepGold
                )
                MokText(
                    text = "درخواست ایجاد تشکل جدید در MOK",
                    color = if (dialogColors.hasTitleOverride || dialogColors.hasSurfaceOverride) dialogColors.titleColor else DarkBrown,
                    fontWeight = FontWeight.Normal
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MokText(
                    text = "طرح تشکل موسیقی خود را برای بررسی و راه‌اندازی به کارگروه تشکل‌های MOK ارسال کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it },
                    label = { MokText("نام و نام خانوادگی متقاضی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_org_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { MokText("شماره تماس") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_org_phone_input")
                )
                OutlinedTextField(
                    value = orgName,
                    onValueChange = { orgName = it },
                    label = { MokText("نام پیشنهادی تشکل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_org_title_input")
                )
                MokText("حوزه پیشنهادی تشکل:", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "تشکل دانش‌آموزی",
                        "تشکل دانشجویی / هنری",
                        "تشکل شهروندی",
                        "کانون مستقل / تخصصی"
                    ).forEach { cat ->
                        FilterChip(
                            selected = orgCategory == cat,
                            onClick = { orgCategory = cat },
                            label = { MokText(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = targetAudience,
                    onValueChange = { targetAudience = it },
                    label = { MokText("جامعه هدف (مدرسه، دانشگاه، محله یا شاخه ساز)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_org_audience_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { MokText("اهداف، برنامه‌ها و ساختار پیشنهادی تشکل") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("create_org_desc_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (userName.isNotBlank() && phone.isNotBlank() && orgName.isNotBlank() && description.isNotBlank()) {
                        onSubmit(userName, phone, orgName, orgCategory, targetAudience, description)
                        onDismiss()
                    }
                },
                enabled = userName.isNotBlank() && phone.isNotBlank() && orgName.isNotBlank() && description.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                modifier = Modifier.testTag("create_org_submit_btn")
            ) {
                MokText("ارسال درخواست تأسیس تشکل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                MokText("انصراف", color = TextPrimary)
            }
        }
    )
}
