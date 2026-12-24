package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.OunBaManContentType
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManParticipationRequest
import com.example.data.model.OunBaManPublicationStatus
import com.example.data.model.OunBaManUrgencyLevel
import com.example.ui.cms.MokCmsTextRole
import com.example.ui.cms.MokText
import com.example.ui.cms.ProvideMokScreenScope
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar
import com.example.util.UrlUtils

/**
 * Bright, clean Divar-inspired On Ba Man V2 listing components preserving MOK identity
 * (balanced gold, jade green, and navy accents on light cream/white surfaces).
 * All user-facing static text is connected to the global Live Text CMS (`MokText`).
 */
private val CardSurfaceLight = Color(0xFFFFFFFF)
private val SoftBorderLight = Color(0xFFE7E0D3)
private val MediaPlaceholderBg = Color(0xFFF3EFE6)
private val SubtleMetaColor = Color(0xFF6B7280)

@Composable
fun OunBaManV2NeedCard(
    item: OunBaManNeedItem,
    accent: Color,
    isAdmin: Boolean = false,
    onOpenDetail: (OunBaManNeedItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val urgencyColor = when (item.parsedUrgencyLevel) {
        OunBaManUrgencyLevel.URGENT -> Color(0xFFD93025)
        OunBaManUrgencyLevel.HIGH -> Color(0xFFB45309)
        OunBaManUrgencyLevel.NORMAL -> TraditionalJade
        OunBaManUrgencyLevel.LOW -> Color(0xFF64748B)
    }
    val contentTypeIcon = when (item.parsedContentType) {
        OunBaManContentType.IMAGE -> Icons.Rounded.Image
        OunBaManContentType.VIDEO -> Icons.Rounded.PlayCircle
        OunBaManContentType.GALLERY -> Icons.Rounded.Collections
        OunBaManContentType.TEXT -> Icons.Rounded.Description
    }
    val coverUrl = item.resolvedCoverUrl.ifBlank { item.videoCoverUrl }
    val isVideo = item.parsedContentType == OunBaManContentType.VIDEO || item.videoUrl.isNotBlank()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("oun_ba_man_need_card_${item.id}")
                .clickable { onOpenDetail(item) },
            shape = RoundedCornerShape(16.dp),
            color = CardSurfaceLight,
            shadowElevation = 1.5.dp,
            border = BorderStroke(
                width = if (item.parsedUrgencyLevel == OunBaManUrgencyLevel.URGENT) 1.dp else 0.8.dp,
                color = if (item.parsedUrgencyLevel == OunBaManUrgencyLevel.URGENT) urgencyColor.copy(alpha = 0.45f)
                else SoftBorderLight
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Media thumbnail (Divar-inspired clean square/portrait photo on the right in RTL)
                Box(
                    modifier = Modifier
                        .size(width = 98.dp, height = 104.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MediaPlaceholderBg),
                    contentAlignment = Alignment.Center
                ) {
                    if (coverUrl.isNotBlank()) {
                        AsyncImage(
                            model = coverUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isVideo) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.56f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "آگهی ویدیویی",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = contentTypeIcon,
                                contentDescription = item.parsedContentType.labelFa,
                                tint = MokDeepNavy.copy(alpha = 0.72f),
                                modifier = Modifier.size(28.dp)
                            )
                            MokText(
                                text = item.parsedContentType.labelFa,
                                color = MokDeepNavy.copy(alpha = 0.72f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    // Subtle urgency pill overlay
                    if (item.parsedUrgencyLevel == OunBaManUrgencyLevel.URGENT || item.parsedUrgencyLevel == OunBaManUrgencyLevel.HIGH) {
                        Surface(
                            color = urgencyColor.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(bottomStart = 8.dp),
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            MokText(
                                text = item.parsedUrgencyLevel.labelFa,
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    // Small image count chip for multi-image gallery ads
                    val photoCount = item.imageUrls.size.coerceAtLeast(item.mediaItems.size)
                    if (!isVideo && photoCount > 1) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(topEnd = 8.dp),
                            modifier = Modifier.align(Alignment.BottomStart)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Collections,
                                    contentDescription = "تعداد تصاویر",
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                                MokText(
                                    text = JalaliCalendar.toPersianDigits(photoCount.toString()),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    cmsEditable = false
                                )
                            }
                        }
                    }
                }

                // Ad text & metadata column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        MokText(
                            text = item.title,
                            color = TextPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 20.sp,
                            cmsEditable = false,
                            modifier = Modifier.weight(1f)
                        )
                        if (isAdmin && item.parsedPublicationStatus != OunBaManPublicationStatus.PUBLISHED) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                color = GoldAccent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.5.dp, DeepGold.copy(alpha = 0.45f))
                            ) {
                                MokText(
                                    text = item.parsedPublicationStatus.labelFa,
                                    color = DeepGold,
                                    fontSize = 9.5.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    val summary = item.promoText.ifBlank { item.shortDescription.ifBlank { item.description } }
                    if (summary.isNotBlank()) {
                        MokText(
                            text = summary,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            cmsEditable = false
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = TraditionalJade.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            MokText(
                                text = item.category.ifBlank { "عمومی" },
                                color = TraditionalJade,
                                fontSize = 10.sp,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = "موقعیت",
                                tint = SubtleMetaColor,
                                modifier = Modifier.size(12.dp)
                            )
                            MokText(
                                text = item.city.ifBlank { "کرمانشاه" },
                                color = SubtleMetaColor,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                cmsEditable = false
                            )
                        }
                        if (item.viewCount > 0L) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = "بازدید",
                                    tint = SubtleMetaColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                MokText(
                                    text = JalaliCalendar.toPersianDigits(item.viewCount.toString()),
                                    color = SubtleMetaColor,
                                    fontSize = 10.sp,
                                    cmsEditable = false
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.linkedNeedTitle.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = "متصل به نیازمندی",
                                    tint = DeepGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                MokText(
                                    text = item.linkedNeedTitle,
                                    color = DeepGold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    cmsEditable = false
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }

                        // Compact, bright Divar-style action button labeled «اون با من»
                        Surface(
                            onClick = { onOpenDetail(item) },
                            shape = RoundedCornerShape(10.dp),
                            color = TraditionalJade.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, TraditionalJade.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("enter_need_btn_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MokText(
                                    text = "اون با من",
                                    color = TraditionalJade,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    cmsRole = MokCmsTextRole.BUTTON_LABEL
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = TraditionalJade,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact header toolbar for the On Ba Man listings section:
 * - Only subtle icon actions: Search (expandable inline), Filter (Bottom Sheet),
 *   Sort (dropdown: جدیدترین / قدیمی‌ترین), and Add (+) strictly visible for admins.
 * - Eliminates bulky permanent chip rows like "همه دسته‌ها" from the main screen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OunBaManV2CompactToolbar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    categories: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    selectedUrgency: String,
    onSelectUrgency: (String) -> Unit,
    selectedMediaType: String,
    onSelectMediaType: (String) -> Unit,
    selectedSort: String,
    onSelectSort: (String) -> Unit,
    isAdmin: Boolean,
    onQuickAddAd: () -> Unit,
    accent: Color,
    modifier: Modifier = Modifier
) {
    var searchExpanded by remember { mutableStateOf(searchQuery.isNotBlank()) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    val activeFilterCount = remember(selectedCategory, selectedUrgency, selectedMediaType) {
        var c = 0
        if (selectedCategory != "ALL") c++
        if (selectedUrgency != "ALL") c++
        if (selectedMediaType != "ALL") c++
        c
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolunteerActivism,
                        contentDescription = null,
                        tint = TraditionalJade,
                        modifier = Modifier.size(19.dp)
                    )
                    MokText(
                        text = "نیازمندی‌ها و فرصت‌های مشارکت",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        cmsRole = MokCmsTextRole.TITLE
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 1. Search icon (expands search box on demand)
                    IconButton(
                        onClick = {
                            searchExpanded = !searchExpanded
                            if (!searchExpanded && searchQuery.isNotBlank()) onSearchChange("")
                        },
                        modifier = Modifier.testTag("obm_toolbar_search_btn")
                    ) {
                        Icon(
                            imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "جست‌وجو",
                            tint = if (searchExpanded || searchQuery.isNotBlank()) TraditionalJade else MokDeepNavy,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    // 2. Filter icon (opens Bottom Sheet)
                    Box(contentAlignment = Alignment.Center) {
                        IconButton(
                            onClick = { showFilterSheet = true },
                            modifier = Modifier.testTag("obm_toolbar_filter_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = "فیلتر آگهی‌ها",
                                tint = if (activeFilterCount > 0) TraditionalJade else MokDeepNavy,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        if (activeFilterCount > 0) {
                            Surface(
                                color = TraditionalJade,
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(top = 6.dp, start = 6.dp)
                                    .size(16.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    MokText(
                                        text = JalaliCalendar.toPersianDigits(activeFilterCount.toString()),
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        cmsEditable = false
                                    )
                                }
                            }
                        }
                    }

                    // Compact Sort icon (جدیدترین / قدیمی‌ترین)
                    Box {
                        IconButton(
                            onClick = { showSortMenu = true },
                            modifier = Modifier.testTag("obm_toolbar_sort_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "مرتب‌سازی",
                                tint = if (selectedSort == "oldest") DeepGold else MokDeepNavy,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            containerColor = CardSurfaceLight
                        ) {
                            DropdownMenuItem(
                                text = { MokText("جدیدترین", color = TextPrimary, fontSize = 13.sp) },
                                trailingIcon = {
                                    if (selectedSort == "newest") {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = TraditionalJade, modifier = Modifier.size(16.dp))
                                    }
                                },
                                onClick = {
                                    onSelectSort("newest")
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { MokText("قدیمی‌ترین", color = TextPrimary, fontSize = 13.sp) },
                                trailingIcon = {
                                    if (selectedSort == "oldest") {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = TraditionalJade, modifier = Modifier.size(16.dp))
                                    }
                                },
                                onClick = {
                                    onSelectSort("oldest")
                                    showSortMenu = false
                                }
                            )
                        }
                    }

                    // 3. Admin-only Quick Add (+) icon
                    if (isAdmin) {
                        IconButton(
                            onClick = onQuickAddAd,
                            modifier = Modifier.testTag("obm_toolbar_add_btn")
                        ) {
                            Surface(
                                color = TraditionalJade,
                                shape = CircleShape,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "ثبت آگهی جدید",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = searchExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        MokText(
                            "جست‌وجو در عنوان، شهر یا دسته‌بندی...",
                            color = SubtleMetaColor,
                            fontSize = 13.sp,
                            cmsRole = MokCmsTextRole.PLACEHOLDER
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "جست‌وجو", tint = TraditionalJade) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "پاک کردن جست‌وجو", tint = SubtleMetaColor)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TraditionalJade,
                        unfocusedBorderColor = SoftBorderLight,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = CardSurfaceLight,
                        unfocusedContainerColor = CardSurfaceLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("oun_ba_man_search_input")
                )
            }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = CardSurfaceLight
        ) {
            ProvideMokScreenScope("oun_ba_man") {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .padding(bottom = 26.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MokText(
                                text = "فیلتر آگهی‌ها و فرصت‌ها",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                cmsRole = MokCmsTextRole.TITLE
                            )
                            TextButton(
                                onClick = {
                                    onSelectCategory("ALL")
                                    onSelectUrgency("ALL")
                                    onSelectMediaType("ALL")
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                MokText("پاک کردن همه", color = DeepGold, cmsRole = MokCmsTextRole.BUTTON_LABEL)
                            }
                        }

                        if (categories.isNotEmpty()) {
                            MokText("دسته‌بندی", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedCategory == "ALL",
                                    onClick = { onSelectCategory("ALL") },
                                    label = { MokText("همه", fontSize = 12.sp, cmsRole = MokCmsTextRole.BUTTON_LABEL) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = TraditionalJade.copy(alpha = 0.16f),
                                        selectedLabelColor = TraditionalJade
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                categories.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { onSelectCategory(if (selectedCategory == cat) "ALL" else cat) },
                                        label = { MokText(cat, fontSize = 12.sp, cmsEditable = false) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = TraditionalJade.copy(alpha = 0.16f),
                                            selectedLabelColor = TraditionalJade
                                        ),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }

                        MokText("نوع رسانه", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("ALL" to "همه", "IMAGE" to "تصویری", "VIDEO" to "ویدیویی", "TEXT" to "متنی").forEach { (key, label) ->
                                FilterChip(
                                    selected = selectedMediaType == key,
                                    onClick = { onSelectMediaType(key) },
                                    label = { MokText(label, fontSize = 12.sp, cmsRole = MokCmsTextRole.BUTTON_LABEL) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MokDeepNavy.copy(alpha = 0.12f),
                                        selectedLabelColor = MokDeepNavy
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        MokText("اولویت و فوریت", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedUrgency == "ALL",
                                onClick = { onSelectUrgency("ALL") },
                                label = { MokText("همه اولویت‌ها", fontSize = 12.sp, cmsRole = MokCmsTextRole.BUTTON_LABEL) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            FilterChip(
                                selected = selectedUrgency == OunBaManUrgencyLevel.URGENT.key,
                                onClick = {
                                    onSelectUrgency(
                                        if (selectedUrgency == OunBaManUrgencyLevel.URGENT.key) "ALL"
                                        else OunBaManUrgencyLevel.URGENT.key
                                    )
                                },
                                label = { MokText("فقط فوری", fontSize = 12.sp, cmsRole = MokCmsTextRole.BUTTON_LABEL) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFFD93025).copy(alpha = 0.14f),
                                    selectedLabelColor = Color(0xFFD93025)
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }

                        Button(
                            onClick = { showFilterSheet = false },
                            colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("obm_apply_filter_sheet_btn")
                        ) {
                            MokText("اعمال فیلترها", fontWeight = FontWeight.Bold, cmsRole = MokCmsTextRole.BUTTON_LABEL)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OunBaManNeedDetailDialog(
    need: OunBaManNeedItem,
    accent: Color,
    isPreviewMode: Boolean = false,
    onDismiss: () -> Unit,
    onTakeResponsibility: (OunBaManNeedItem) -> Unit
) {
    val context = LocalContext.current
    val allImages = remember(need) {
        buildList {
            if (need.resolvedCoverUrl.isNotBlank()) add(need.resolvedCoverUrl)
            if (need.videoCoverUrl.isNotBlank() && need.videoCoverUrl !in this) add(need.videoCoverUrl)
            need.mediaItems.forEach { if (it.url.isNotBlank() && it.url !in this) add(it.url) }
            need.imageUrls.forEach { if (it.isNotBlank() && it !in this) add(it) }
        }
    }
    var selectedImage by remember(need.id) { mutableStateOf(allImages.firstOrNull().orEmpty()) }
    val isVideo = need.parsedContentType == OunBaManContentType.VIDEO || need.videoUrl.isNotBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ProvideMokScreenScope("oun_ba_man") {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 20.dp)
                        .heightIn(max = 780.dp)
                        .testTag("oun_ba_man_detail_dialog"),
                    shape = RoundedCornerShape(22.dp),
                    color = CreamBg,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, SoftBorderLight)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Light, crisp header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CardSurfaceLight)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (isPreviewMode) {
                                    MokText(
                                        text = "پیش‌نمایش آگهی",
                                        color = DeepGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                MokText(
                                    text = need.title.ifBlank { "عنوان آگهی" },
                                    color = TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    cmsEditable = false
                                )
                                MokText(
                                    text = "${need.category.ifBlank { "عمومی" }} • ${need.city.ifBlank { "کرمانشاه" }} • ${need.parsedContentType.labelFa}",
                                    color = SubtleMetaColor,
                                    fontSize = 11.sp,
                                    cmsEditable = false
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = TextPrimary)
                            }
                        }
                        HorizontalDivider(color = SoftBorderLight)

                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Top Media Section (Images / Gallery / Video)
                            if (isVideo) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = CardSurfaceLight,
                                    border = BorderStroke(1.dp, SoftBorderLight),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(210.dp)
                                                .background(MokDeepNavy.copy(alpha = 0.08f))
                                                .clickable(enabled = need.videoUrl.isNotBlank()) {
                                                    UrlUtils.openExternalBrowser(context, need.videoUrl)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val thumb = need.videoCoverUrl.ifBlank { need.resolvedCoverUrl }
                                            if (thumb.isNotBlank()) {
                                                AsyncImage(
                                                    model = thumb,
                                                    contentDescription = need.videoTitle.ifBlank { need.title },
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = if (thumb.isNotBlank()) 0.30f else 0.08f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = Color.White.copy(alpha = 0.92f),
                                                        modifier = Modifier.size(56.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.PlayArrow,
                                                                contentDescription = "پخش ویدیو",
                                                                tint = TraditionalJade,
                                                                modifier = Modifier.size(34.dp)
                                                            )
                                                        }
                                                    }
                                                    if (need.videoUrl.isNotBlank()) {
                                                        MokText(
                                                            text = "برای پخش ویدئو لمس کنید",
                                                            color = if (thumb.isNotBlank()) Color.White else MokDeepNavy,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (need.videoTitle.isNotBlank() || need.videoDescription.isNotBlank()) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (need.videoTitle.isNotBlank()) {
                                                    MokText(
                                                        text = need.videoTitle,
                                                        color = TextPrimary,
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        cmsEditable = false
                                                    )
                                                }
                                                if (need.videoDescription.isNotBlank()) {
                                                    MokText(
                                                        text = need.videoDescription,
                                                        color = TextSecondary,
                                                        fontSize = 12.sp,
                                                        lineHeight = 19.sp,
                                                        cmsEditable = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (selectedImage.isNotBlank()) {
                                AsyncImage(
                                    model = selectedImage,
                                    contentDescription = need.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MediaPlaceholderBg)
                                )
                                if (allImages.size > 1) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(allImages) { url ->
                                            val isSelected = url == selectedImage
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = if (isSelected) TraditionalJade else SoftBorderLight
                                                ),
                                                modifier = Modifier
                                                    .size(68.dp)
                                                    .clickable { selectedImage = url }
                                            ) {
                                                AsyncImage(
                                                    model = url,
                                                    contentDescription = "تصویر گالری",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Compact metadata badges
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = CardSurfaceLight,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(0.8.dp, SoftBorderLight)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        MokText("فوریت:", color = SubtleMetaColor, fontSize = 11.sp)
                                        MokText(need.parsedUrgencyLevel.labelFa, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                if (need.totalCapacity > 0) {
                                    Surface(
                                        color = GoldAccent.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(0.8.dp, DeepGold.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            MokText("ظرفیت:", color = DeepGold, fontSize = 11.sp)
                                            MokText(
                                                JalaliCalendar.toPersianDigits("${need.registeredCount}/${need.totalCapacity}"),
                                                color = DeepGold,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                cmsEditable = false
                                            )
                                        }
                                    }
                                }
                            }

                            // Promo / intro highlight
                            if (need.promoText.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = GoldAccent.copy(alpha = 0.10f),
                                    border = BorderStroke(0.8.dp, GoldHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    MokText(
                                        text = need.promoText,
                                        color = MokDeepNavy,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        lineHeight = 20.sp,
                                        cmsEditable = false,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            // Full description card
                            if (need.description.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CardSurfaceLight,
                                    border = BorderStroke(0.8.dp, SoftBorderLight),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        MokText(
                                            text = "توضیحات کامل",
                                            color = MokDeepNavy,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            cmsRole = MokCmsTextRole.TITLE
                                        )
                                        MokText(
                                            text = need.description,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            lineHeight = 21.sp,
                                            cmsEditable = false
                                        )
                                    }
                                }
                            }

                            // Invitation text
                            if (need.invitationText.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = TraditionalJade.copy(alpha = 0.08f),
                                    border = BorderStroke(0.8.dp, TraditionalJade.copy(alpha = 0.30f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        MokText("دعوت به مشارکت", color = TraditionalJade, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        MokText(need.invitationText, color = TextPrimary, fontSize = 12.5.sp, lineHeight = 20.sp, cmsEditable = false)
                                    }
                                }
                            }

                            // Linked Requirement Info
                            if (need.linkedNeedTitle.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CardSurfaceLight,
                                    border = BorderStroke(0.8.dp, DeepGold.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Link, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            MokText("متصل به نیازمندی", color = SubtleMetaColor, fontSize = 10.5.sp)
                                            MokText(need.linkedNeedTitle, color = MokDeepNavy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, cmsEditable = false)
                                        }
                                    }
                                }
                            }

                            // Optional Contact Phone & External Link actions
                            if (need.contactPhone.isNotBlank() || need.externalLink.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (need.contactPhone.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${need.contactPhone}"))
                                                    context.startActivity(intent)
                                                }
                                            },
                                            border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.5f)),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Phone, contentDescription = "تماس", tint = TraditionalJade, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            MokText(
                                                JalaliCalendar.toPersianDigits(need.contactPhone),
                                                color = TraditionalJade,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                cmsEditable = false
                                            )
                                        }
                                    }
                                    if (need.externalLink.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { UrlUtils.openExternalBrowser(context, need.externalLink) },
                                            border = BorderStroke(1.dp, MokDeepNavy.copy(alpha = 0.35f)),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "لینک", tint = MokDeepNavy, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            MokText("مشاهده لینک", color = MokDeepNavy, fontSize = 12.sp, cmsRole = MokCmsTextRole.BUTTON_LABEL)
                                        }
                                    }
                                }
                            }

                            // Additional structured fields
                            val extraFields = listOfNotNull(
                                need.requiredSkills.takeIf { it.isNotBlank() }?.let { "مهارت‌های مورد نیاز:" to it },
                                need.requiredEquipment.takeIf { it.isNotBlank() }?.let { "تجهیزات مورد نیاز:" to it },
                                need.participationRequirements.takeIf { it.isNotBlank() }?.let { "شرایط مشارکت:" to it },
                                need.additionalInfo.takeIf { it.isNotBlank() }?.let { "توضیحات تکمیلی:" to it }
                            )
                            if (extraFields.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CardSurfaceLight,
                                    border = BorderStroke(0.8.dp, SoftBorderLight),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        extraFields.forEach { (label, value) ->
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                MokText(label, color = SubtleMetaColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                                MokText(value, color = TextPrimary, fontSize = 12.5.sp, lineHeight = 19.sp, cmsEditable = false)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = SoftBorderLight)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CardSurfaceLight)
                                .padding(14.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (isPreviewMode) onDismiss() else onTakeResponsibility(need)
                                },
                                enabled = isPreviewMode || need.isParticipationOpen,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TraditionalJade,
                                    contentColor = Color.White,
                                    disabledContainerColor = Color(0xFFD1D5DB),
                                    disabledContentColor = Color(0xFF4B5563)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("take_responsibility_cta")
                            ) {
                                Icon(Icons.Rounded.VolunteerActivism, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                MokText(
                                    text = when {
                                        isPreviewMode -> "بستن پیش‌نمایش"
                                        need.isParticipationOpen -> "من این نیازمندی را به عهده می‌گیرم"
                                        else -> need.parsedCampaignStatus.labelFa
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    cmsRole = MokCmsTextRole.BUTTON_LABEL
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
fun OunBaManMyRequestsTrackerCard(
    requests: List<OunBaManParticipationRequest>,
    accent: Color,
    modifier: Modifier = Modifier
) {
    if (requests.isEmpty()) return
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = CardSurfaceLight,
            border = BorderStroke(1.dp, SoftBorderLight),
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    MokText(
                        text = "پیگیری درخواست‌های مشارکت من",
                        style = MaterialTheme.typography.titleSmall,
                        color = MokDeepNavy,
                        fontWeight = FontWeight.Bold,
                        cmsRole = MokCmsTextRole.TITLE
                    )
                    MokText(
                        text = "(${JalaliCalendar.toPersianDigits(requests.size.toString())})",
                        style = MaterialTheme.typography.titleSmall,
                        color = DeepGold,
                        fontWeight = FontWeight.Bold,
                        cmsEditable = false
                    )
                }
                requests.take(10).forEach { req ->
                    Surface(
                        color = WarmWhite,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.6.dp, SoftBorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MokText(
                                    text = req.needTitle.ifBlank { req.videoTitle.ifBlank { "مشارکت اون با من" } },
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    cmsEditable = false,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = TraditionalJade.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    MokText(
                                        text = req.parsedStatus.labelFa,
                                        color = TraditionalJade,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (req.publicResponse.isNotBlank()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    MokText("پیام کارشناس:", color = SubtleMetaColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    MokText(req.publicResponse, color = TextSecondary, fontSize = 11.sp, cmsEditable = false)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
