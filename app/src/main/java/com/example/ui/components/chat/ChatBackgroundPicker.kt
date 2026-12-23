package com.example.ui.components.chat

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ChatAppearancePreferences
import com.example.data.model.ChatBackgroundCategory
import com.example.data.model.ChatBackgroundPreset
import com.example.data.model.ChatBackgroundPresets
import com.example.ui.components.buildAuthorizedMediaImageRequest

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatBackgroundPickerSection(
    preferences: ChatAppearancePreferences,
    palette: ChatPalette,
    authToken: String = "",
    onSelectPreset: (ChatBackgroundPreset) -> Unit,
    onPickCustomGallery: () -> Unit,
    onRestoreDefault: () -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<ChatBackgroundCategory?>(null) }

    val filteredPresets = remember(selectedCategory) {
        if (selectedCategory == null) ChatBackgroundPresets.ALL
        else ChatBackgroundPresets.ALL.filter { it.category == selectedCategory }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MokText(
            text = "انتخاب پس‌زمینه گفتگو",
            style = MaterialTheme.typography.titleSmall,
            color = palette.headerContent,
            fontWeight = FontWeight.Normal
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onPickCustomGallery,
                border = BorderStroke(1.dp, palette.accent),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("chat_bg_pick_gallery_btn")
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                MokText("تصویر از گالری", color = palette.accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal)
            }
            OutlinedButton(
                onClick = onRestoreDefault,
                border = BorderStroke(1.dp, palette.surfaceBorder),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("chat_bg_restore_default_btn")
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, tint = palette.headerSubtext, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                MokText("پیش‌فرض", color = palette.headerContent, style = MaterialTheme.typography.labelMedium)
            }
        }

        // Category Filter Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item(key = "ALL") {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { MokText("همه", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent.copy(alpha = 0.2f),
                        selectedLabelColor = palette.accent
                    ),
                    modifier = Modifier.testTag("chat_bg_cat_ALL")
                )
            }
            items(
                items = ChatBackgroundCategory.entries.filter { it != ChatBackgroundCategory.CUSTOM },
                key = { it.key }
            ) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { MokText(cat.labelFa, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent.copy(alpha = 0.2f),
                        selectedLabelColor = palette.accent
                    ),
                    modifier = Modifier.testTag("chat_bg_cat_${cat.key}")
                )
            }
        }

        // Custom Gallery Wallpaper card when set
        if (preferences.customBackgroundUrl.isNotBlank()) {
            val isCustomSelected = preferences.backgroundId == ChatBackgroundPresets.CUSTOM_GALLERY_ID
            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (isCustomSelected) 2.dp else 0.8.dp,
                    color = if (isCustomSelected) palette.accent else palette.surfaceBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onSelectPreset(
                            ChatBackgroundPreset(
                                id = ChatBackgroundPresets.CUSTOM_GALLERY_ID,
                                titleFa = "تصویر گالری شخصی",
                                category = ChatBackgroundCategory.CUSTOM,
                                primaryColorHex = 0xFF1A2634,
                                secondaryColorHex = 0xFF0E1621
                            )
                        )
                    }
                    .testTag("chat_bg_preset_${ChatBackgroundPresets.CUSTOM_GALLERY_ID}")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = buildAuthorizedMediaImageRequest(context, preferences.customBackgroundUrl, authToken),
                        contentDescription = "تصویر سفارشی گالری",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MokText(
                            text = "تصویر انتخاب‌شده از گالری",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Normal
                        )
                        if (isCustomSelected) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "انتخاب‌شده", tint = palette.onAccent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Presets Grid (3 columns)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            maxItemsInEachRow = 3,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filteredPresets.forEach { preset ->
                val selected = preferences.backgroundId == preset.id
                val drawableRes = resolvePresetDrawableRes(preset.drawableName)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (selected) 2.2.dp else 0.8.dp,
                        color = if (selected) palette.accent else palette.surfaceBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(108.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectPreset(preset) }
                        .testTag("chat_bg_preset_${preset.id}")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (drawableRes != null) {
                            Image(
                                painter = painterResource(id = drawableRes),
                                contentDescription = preset.titleFa,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(preset.primaryColorHex),
                                                Color(preset.secondaryColorHex)
                                            )
                                        )
                                    )
                            )
                        }

                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "انتخاب‌شده", tint = palette.onAccent, modifier = Modifier.size(15.dp))
                            }
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.48f))
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            MokText(
                                text = preset.titleFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
