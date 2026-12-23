package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BandAgeGroup
import com.example.data.model.BandCatalog
import com.example.data.model.BandPillarId
import com.example.data.model.BandSelectionPath
import com.example.ui.theme.BandAgeAdult
import com.example.ui.theme.BandAgeChild
import com.example.ui.theme.BandAgeTeen
import com.example.ui.theme.BandCoreLevel2
import com.example.ui.theme.BandCoreLevel3
import com.example.ui.theme.BandCorePrimary
import com.example.ui.theme.BandCrustLevel2
import com.example.ui.theme.BandCrustLevel3
import com.example.ui.theme.BandCrustPrimary
import com.example.ui.theme.BandHeaderGray
import com.example.ui.theme.BandHeaderText
import com.example.ui.theme.BandInkDark
import com.example.ui.theme.BandMantleLevel2
import com.example.ui.theme.BandMantleLevel3
import com.example.ui.theme.BandMantlePrimary
import com.example.ui.theme.BandWaterLevel2
import com.example.ui.theme.BandWaterLevel3
import com.example.ui.theme.BandWaterPrimary
import com.example.ui.theme.LocalReduceMotion

@Immutable
data class BandPillarPalette(
    val primary: Color,
    val onPrimary: Color,
    val level2Bg: Color,
    val level3Bg: Color,
    val borderColor: Color,
    val inkColor: Color = BandInkDark
)

fun bandPaletteFor(pillarId: BandPillarId): BandPillarPalette = when (pillarId) {
    BandPillarId.WATER -> BandPillarPalette(
        primary = BandWaterPrimary,
        onPrimary = Color.White,
        level2Bg = BandWaterLevel2,
        level3Bg = BandWaterLevel3,
        borderColor = Color(0xFF057EAD)
    )
    BandPillarId.CRUST -> BandPillarPalette(
        primary = BandCrustPrimary,
        onPrimary = Color.White,
        level2Bg = BandCrustLevel2,
        level3Bg = BandCrustLevel3,
        borderColor = Color(0xFF0F723B)
    )
    BandPillarId.MANTLE -> BandPillarPalette(
        primary = BandMantlePrimary,
        onPrimary = Color.White,
        level2Bg = BandMantleLevel2,
        level3Bg = BandMantleLevel3,
        borderColor = Color(0xFFC4101D)
    )
    BandPillarId.CORE -> BandPillarPalette(
        primary = BandCorePrimary,
        onPrimary = BandInkDark,
        level2Bg = BandCoreLevel2,
        level3Bg = BandCoreLevel3,
        borderColor = Color(0xFF8C9099)
    )
}

private fun bandPillarIcon(pillarId: BandPillarId) = when (pillarId) {
    BandPillarId.WATER -> Icons.Default.Audiotrack
    BandPillarId.CRUST -> Icons.Default.Layers
    BandPillarId.MANTLE -> Icons.Default.GraphicEq
    BandPillarId.CORE -> Icons.Default.Album
}

fun bandAgeGroupColor(ageGroup: BandAgeGroup): Color = when (ageGroup) {
    BandAgeGroup.CHILD -> BandAgeChild
    BandAgeGroup.TEEN -> BandAgeTeen
    BandAgeGroup.ADULT -> BandAgeAdult
}

@Composable
fun BandHeaderBanner(
    selectedPath: BandSelectionPath?,
    onOpenSelectedPath: (BandSelectionPath) -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("band_header_banner"),
            shape = RoundedCornerShape(16.dp),
            color = BandHeaderGray,
            border = BorderStroke(1.dp, Color(0xFFD0D4DD)),
            shadowElevation = 1.5.dp
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.img_rehearsal_ensemble_1796895866399),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.16f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    BandHeaderGray.copy(alpha = 0.80f),
                                    BandHeaderGray.copy(alpha = 0.94f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BandHeaderText,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.LibraryMusic,
                                    contentDescription = null,
                                    tint = BandAgeChild
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                text = "گروه‌نوازی",
                                style = MaterialTheme.typography.headlineSmall,
                                color = BandHeaderText,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.testTag("band_main_title")
                            )
                            MokText(
                                text = "ساختار چهارلایه دسته‌بندی گروه‌نوازی، سبک‌ها و رده‌های سنی MOK",
                                style = MaterialTheme.typography.bodySmall,
                                color = BandHeaderText.copy(alpha = 0.78f)
                            )
                        }
                    }
                }

                if (selectedPath != null) {
                    val ageColor = bandAgeGroupColor(selectedPath.ageGroup)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.2.dp, bandPaletteFor(selectedPath.pillarId).primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenSelectedPath(selectedPath) }
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("band_selected_path_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                MokText(
                                    text = "مسیر انتخاب‌شده:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BandHeaderText.copy(alpha = 0.7f)
                                )
                                MokText(
                                    text = selectedPath.rtlBreadcrumb,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BandInkDark,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ageColor,
                                border = BorderStroke(1.dp, BandInkDark.copy(alpha = 0.25f))
                            ) {
                                MokText(
                                    text = selectedPath.ageGroup.titleFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BandInkDark,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
fun BandPillarAccordionBar(
    pillarId: BandPillarId,
    title: String,
    subtitleFa: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = bandPaletteFor(pillarId)
    val reduceMotion = LocalReduceMotion.current
    val shape = RoundedCornerShape(13.dp)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("band_pillar_${pillarId.key}"),
            shape = shape,
            color = Color.White,
            border = BorderStroke(1.4.dp, palette.borderColor.copy(alpha = if (expanded) 0.95f else 0.55f)),
            shadowElevation = if (expanded) 3.dp else 1.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = palette.primary,
                    contentColor = palette.onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .clickable(onClick = onToggle)
                        .testTag("band_pillar_header_${pillarId.key}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.onPrimary.copy(alpha = 0.16f),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = bandPillarIcon(pillarId),
                                        contentDescription = null,
                                        tint = palette.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                MokText(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.onPrimary,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                MokText(
                                    text = subtitleFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onPrimary.copy(alpha = 0.90f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (expanded) "بستن بخش $title" else "باز کردن بخش $title",
                            tint = palette.onPrimary
                        )
                    }
                }

                AnimatedVisibility(
                    visible = expanded,
                    enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(200)) + expandVertically(tween(200)),
                    exit = if (reduceMotion) ExitTransition.None else fadeOut(tween(180)) + shrinkVertically(tween(180))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
fun BandCategoryRowBar(
    pillarId: BandPillarId,
    categoryId: String,
    title: String,
    badgeText: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = bandPaletteFor(pillarId)
    val reduceMotion = LocalReduceMotion.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("band_cat_${pillarId.key}_$categoryId"),
            shape = RoundedCornerShape(12.dp),
            color = palette.level2Bg,
            border = BorderStroke(1.2.dp, palette.borderColor.copy(alpha = if (expanded) 0.78f else 0.42f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable(onClick = onToggle)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("band_cat_header_${pillarId.key}_$categoryId"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = palette.inkColor.copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp)
                        )
                        MokText(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.inkColor,
                            fontWeight = FontWeight.Normal
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.88f),
                            border = BorderStroke(0.8.dp, palette.borderColor.copy(alpha = 0.45f))
                        ) {
                            MokText(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "بستن $title" else "باز کردن $title",
                        tint = palette.inkColor
                    )
                }

                AnimatedVisibility(
                    visible = expanded,
                    enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(180)) + expandVertically(tween(180)),
                    exit = if (reduceMotion) ExitTransition.None else fadeOut(tween(160)) + shrinkVertically(tween(160))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 8.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
fun BandSubCategoryRowBar(
    pillarId: BandPillarId,
    categoryId: String,
    subCategoryId: String,
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = bandPaletteFor(pillarId)
    val reduceMotion = LocalReduceMotion.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("band_sub_${pillarId.key}_${categoryId}_$subCategoryId"),
            shape = RoundedCornerShape(10.dp),
            color = palette.level3Bg,
            border = BorderStroke(1.dp, palette.borderColor.copy(alpha = if (expanded) 0.65f else 0.30f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable(onClick = onToggle)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("band_sub_header_${pillarId.key}_${categoryId}_$subCategoryId"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = null,
                            tint = palette.inkColor.copy(alpha = 0.72f),
                            modifier = Modifier.size(16.dp)
                        )
                        MokText(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkColor,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "بستن $title" else "باز کردن $title",
                        tint = palette.inkColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                AnimatedVisibility(
                    visible = expanded,
                    enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(180)) + expandVertically(tween(180)),
                    exit = if (reduceMotion) ExitTransition.None else fadeOut(tween(150)) + shrinkVertically(tween(150))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BandAgeGroupChipRow(
    pillarId: BandPillarId,
    categoryId: String,
    subCategoryId: String?,
    ageGroups: List<BandAgeGroup>,
    selectedPathId: String?,
    onSelectAgeGroup: (BandAgeGroup) -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ageGroups.forEach { age ->
                val pathId = BandCatalog.buildPathId(pillarId, categoryId, subCategoryId, age)
                val isSelected = selectedPathId == pathId
                val chipColor = bandAgeGroupColor(age)
                val subKey = subCategoryId ?: "direct"
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = chipColor,
                    border = BorderStroke(
                        width = if (isSelected) 2.2.dp else 1.dp,
                        color = if (isSelected) BandInkDark else BandInkDark.copy(alpha = 0.28f)
                    ),
                    shadowElevation = if (isSelected) 3.dp else 0.dp,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectAgeGroup(age) }
                        .testTag("band_age_${pillarId.key}_${categoryId}_${subKey}_${age.key}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "انتخاب شده",
                                tint = BandInkDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        MokText(
                            text = age.titleFa,
                            style = MaterialTheme.typography.labelLarge,
                            color = BandInkDark,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}
