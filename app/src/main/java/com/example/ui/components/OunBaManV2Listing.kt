package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import com.example.ui.theme.GoldAccent

/**
 * Strictly independent On Ba Man V2 listing components.
 * Zero dependency on Bargrizan modules, state, or business logic.
 */
@Composable
fun OunBaManV2NeedCard(
    item: OunBaManNeedItem,
    accent: Color,
    isAdmin: Boolean = false,
    onOpenDetail: (OunBaManNeedItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val urgencyColor = when (item.parsedUrgencyLevel) {
        OunBaManUrgencyLevel.URGENT -> Color(0xFFEF4444)
        OunBaManUrgencyLevel.HIGH -> Color(0xFFF59E0B)
        OunBaManUrgencyLevel.NORMAL -> Color(0xFF38BDF8)
        OunBaManUrgencyLevel.LOW -> Color(0xFF94A3B8)
    }
    val contentTypeIcon = when (item.parsedContentType) {
        OunBaManContentType.IMAGE -> Icons.Rounded.Image
        OunBaManContentType.VIDEO -> Icons.Rounded.PlayCircle
        OunBaManContentType.GALLERY -> Icons.Rounded.Collections
        OunBaManContentType.TEXT -> Icons.Rounded.Description
    }
    val coverUrl = item.resolvedCoverUrl

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("oun_ba_man_need_card_${item.id}")
                .clickable { onOpenDetail(item) },
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF141821),
            border = BorderStroke(
                width = 1.dp,
                color = if (item.parsedUrgencyLevel == OunBaManUrgencyLevel.URGENT) urgencyColor.copy(alpha = 0.55f)
                else accent.copy(alpha = 0.25f)
            )
        ) {
            // RTL Row: FIRST child = RIGHT side (cover image), SECOND child = LEFT side (details + button)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // RIGHT side: cover image or styled content-type emblem
                Box(
                    modifier = Modifier
                        .size(width = 104.dp, height = 112.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1F2735), Color(0xFF0E131B))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (coverUrl.isNotBlank()) {
                        AsyncImage(
                            model = coverUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = contentTypeIcon,
                                contentDescription = item.parsedContentType.labelFa,
                                tint = accent,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = item.parsedContentType.labelFa,
                                color = accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    // Urgency badge overlay
                    Surface(
                        color = urgencyColor.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(bottomStart = 10.dp),
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Text(
                            text = item.parsedUrgencyLevel.labelFa,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // LEFT side: title, short description, metadata, and CTA button
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isAdmin && item.parsedPublicationStatus != OunBaManPublicationStatus.PUBLISHED) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                color = Color(0xFF334155),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = item.parsedPublicationStatus.labelFa,
                                    color = GoldAccent,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    val summary = item.shortDescription.ifBlank { item.description }
                    if (summary.isNotBlank()) {
                        Text(
                            text = summary,
                            color = Color(0xFFB8C0CC),
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 17.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = accent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = item.category.ifBlank { "عمومی" },
                                color = accent,
                                fontSize = 10.sp,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = "موقعیت",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = item.city.ifBlank { "کرمانشاه" },
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                maxLines = 1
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
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = item.viewCount.toString(),
                                    color = Color(0xFF64748B),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onOpenDetail(item) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF0A0E14)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("enter_need_btn_${item.id}")
                    ) {
                        Text(
                            text = "ورود به نیازمندی",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OunBaManV2FilterBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    categories: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    selectedUrgency: String,
    onSelectUrgency: (String) -> Unit,
    selectedSort: String,
    onSelectSort: (String) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("جستجو در نیازمندی‌های اون با من...", color = Color(0xFF8C96A6), fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "جستجو", tint = accent) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color(0xFF283040),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color(0xFF10151F),
                    unfocusedContainerColor = Color(0xFF10151F)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("oun_ba_man_search_input")
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == "ALL",
                        onClick = { onSelectCategory("ALL") },
                        label = { Text("همه دسته‌ها", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = accent
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(if (selectedCategory == cat) "ALL" else cat) },
                        label = { Text(cat, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = accent
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                val sorts = listOf(
                    "newest" to "جدیدترین",
                    "urgent" to "فوری‌ترین",
                    "most_viewed" to "پربازدیدترین",
                    "oldest" to "قدیمی‌ترین"
                )
                items(sorts) { (key, label) ->
                    FilterChip(
                        selected = selectedSort == key,
                        onClick = { onSelectSort(key) },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldAccent.copy(alpha = 0.2f),
                            selectedLabelColor = GoldAccent
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                item {
                    FilterChip(
                        selected = selectedUrgency == OunBaManUrgencyLevel.URGENT.key,
                        onClick = {
                            onSelectUrgency(
                                if (selectedUrgency == OunBaManUrgencyLevel.URGENT.key) "ALL"
                                else OunBaManUrgencyLevel.URGENT.key
                            )
                        },
                        label = { Text("فقط فوری", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFEF4444).copy(alpha = 0.22f),
                            selectedLabelColor = Color(0xFFFCA5A5)
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun OunBaManNeedDetailDialog(
    need: OunBaManNeedItem,
    accent: Color,
    onDismiss: () -> Unit,
    onTakeResponsibility: (OunBaManNeedItem) -> Unit
) {
    val allImages = remember(need) {
        buildList {
            if (need.resolvedCoverUrl.isNotBlank()) add(need.resolvedCoverUrl)
            need.mediaItems.forEach { if (it.url.isNotBlank() && it.url !in this) add(it.url) }
            need.imageUrls.forEach { if (it.isNotBlank() && it !in this) add(it) }
        }
    }
    var selectedImage by remember(need.id) { mutableStateOf(allImages.firstOrNull().orEmpty()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .heightIn(max = 760.dp),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF0F141D),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF151C28))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = need.title,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${need.category} • ${need.city} • ${need.parsedContentType.labelFa}",
                                color = GoldAccent,
                                fontSize = 11.sp
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = Color.White)
                        }
                    }

                    // Body strictly tailored to the 4 explicit content types
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (need.parsedContentType) {
                            OunBaManContentType.IMAGE -> {
                                if (selectedImage.isNotBlank()) {
                                    AsyncImage(
                                        model = selectedImage,
                                        contentDescription = need.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(210.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                }
                            }
                            OunBaManContentType.VIDEO -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFF161E2B),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (need.resolvedCoverUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = need.resolvedCoverUrl,
                                                contentDescription = need.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.35f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayCircle,
                                                    contentDescription = "ویدیو نیازمندی",
                                                    tint = GoldAccent,
                                                    modifier = Modifier.size(56.dp)
                                                )
                                                if (need.videoUrl.isNotBlank()) {
                                                    Text(
                                                        text = "ویدیوی پیوست‌شده آماده پخش",
                                                        color = Color.White,
                                                        fontSize = 12.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            OunBaManContentType.GALLERY -> {
                                if (selectedImage.isNotBlank()) {
                                    AsyncImage(
                                        model = selectedImage,
                                        contentDescription = need.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(210.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                }
                                if (allImages.size > 1) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(allImages) { url ->
                                            AsyncImage(
                                                model = url,
                                                contentDescription = "تصویر گالری",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(72.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { selectedImage = url }
                                            )
                                        }
                                    }
                                }
                            }
                            OunBaManContentType.TEXT -> {
                                // Pure formatted text layout — no empty mandatory media box
                            }
                        }

                        // Metadata pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(color = Color(0xFF1E293B), shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = "فوریت: ${need.parsedUrgencyLevel.labelFa}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            if (need.totalCapacity > 0) {
                                Surface(color = Color(0xFF1E293B), shape = RoundedCornerShape(10.dp)) {
                                    Text(
                                        text = "ظرفیت: ${need.registeredCount}/${need.totalCapacity}",
                                        color = GoldAccent,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        if (need.description.isNotBlank()) {
                            Text(
                                text = "شرح نیازمندی",
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = need.description,
                                color = Color(0xFFE2E8F0),
                                fontSize = 13.sp,
                                lineHeight = 21.sp
                            )
                        }
                        if (need.requiredSkills.isNotBlank()) {
                            Text(text = "مهارت‌های مورد نیاز: ${need.requiredSkills}", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                        }
                        if (need.requiredEquipment.isNotBlank()) {
                            Text(text = "تجهیزات مورد نیاز: ${need.requiredEquipment}", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                        }
                        if (need.participationRequirements.isNotBlank()) {
                            Text(text = "شرایط مشارکت: ${need.participationRequirements}", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                        }
                    }

                    // Primary CTA
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF151C28))
                            .padding(14.dp)
                    ) {
                        Button(
                            onClick = { onTakeResponsibility(need) },
                            enabled = need.isParticipationOpen,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = Color(0xFF0A0E14),
                                disabledContainerColor = Color(0xFF334155)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("take_responsibility_cta")
                        ) {
                            Icon(Icons.Rounded.VolunteerActivism, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (need.isParticipationOpen) "من این نیازمندی را به عهده می‌گیرم" else need.parsedCampaignStatus.labelFa,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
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
            color = Color(0xFF121822),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "پیگیری درخواست‌های مشارکت من (${requests.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold
                )
                requests.take(10).forEach { req ->
                    Surface(
                        color = Color(0xFF1A2230),
                        shape = RoundedCornerShape(12.dp),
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
                                Text(
                                    text = req.needTitle.ifBlank { req.videoTitle.ifBlank { "مشارکت اون با من" } },
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = accent.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = req.parsedStatus.labelFa,
                                        color = accent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (req.publicResponse.isNotBlank()) {
                                Text(
                                    text = "پیام کارشناس: ${req.publicResponse}",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
