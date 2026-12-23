package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

const val CLUB_MEMBERSHIP_SUCCESS_MESSAGE =
    "درخواست عضویت شما با موفقیت برای تیم مدیریت MOK ارسال شد."
const val CLUB_MEMBERSHIP_ERROR_MESSAGE =
    "ارسال درخواست با مشکل مواجه شد. لطفاً دوباره تلاش کنید."
const val CLUB_MEMBERSHIP_INITIAL_STATUS_FA = "در انتظار بررسی"

data class ClubMembershipTarget(
    val id: String,
    val title: String,
    val categoryLabel: String,
    val icon: ImageVector,
    val accentColor: Color
)

data class MainClubCategorySpec(
    val id: String,
    val title: String,
    val description: String,
    val actionLabel: String,
    val icon: ImageVector,
    @DrawableRes val imageRes: Int,
    val accentColor: Color,
    val cardTestTag: String,
    val actionTestTag: String
)

data class SpecializedClubSpec(
    val id: String,
    val title: String,
    val genreLabel: String,
    val subtitle: String,
    val icon: ImageVector,
    @DrawableRes val imageRes: Int,
    val accentColor: Color,
    val cardTestTag: String,
    val joinButtonTestTag: String
) {
    fun toMembershipTarget(): ClubMembershipTarget = ClubMembershipTarget(
        id = id,
        title = title,
        categoryLabel = "باشگاه تخصصی — $genreLabel",
        icon = icon,
        accentColor = accentColor
    )
}

object PerformancesClubsCatalog {
    val generalClubTarget = ClubMembershipTarget(
        id = "club_general",
        title = "باشگاه عمومی",
        categoryLabel = "باشگاه عمومی",
        icon = Icons.Default.Groups,
        accentColor = TraditionalJade
    )

    val mainCategories: List<MainClubCategorySpec> = listOf(
        MainClubCategorySpec(
            id = "general",
            title = "باشگاه عمومی",
            description = "ورود کاملاً آزاد و رایگان برای همه علاقه‌مندان موسیقی — بدون نیاز به ثبت‌نام یا فرم درخواست.",
            actionLabel = "ورود آزاد به باشگاه عمومی",
            icon = Icons.Default.Groups,
            imageRes = R.drawable.img_hero_music_world,
            accentColor = TraditionalJade,
            cardTestTag = "club_main_card_general",
            actionTestTag = "club_main_action_general"
        ),
        MainClubCategorySpec(
            id = "specialized",
            title = "باشگاه تخصصی",
            description = "اگر سبک خاصی از موسیقی را دنبال می‌کنید، در این باشگاه عضو شوید.",
            actionLabel = "مشاهده باشگاه‌های تخصصی",
            icon = Icons.Default.LibraryMusic,
            imageRes = R.drawable.img_rehearsal_ensemble_1796895866399,
            accentColor = ContemporaryTeal,
            cardTestTag = "club_main_card_specialized",
            actionTestTag = "club_main_action_specialized"
        ),
        MainClubCategorySpec(
            id = "selected",
            title = "برگزیدگان",
            description = "مشاهده برگزیدگان و اجراهای منتخب جامعه موسیقی کرمانشاه.",
            actionLabel = "ورود به بخش برگزیدگان",
            icon = Icons.Default.EmojiEvents,
            imageRes = R.drawable.bg_autumn_forest_mok_poster,
            accentColor = StageBurgundy,
            cardTestTag = "club_main_card_selected",
            actionTestTag = "club_main_action_selected"
        ),
        MainClubCategorySpec(
            id = "events",
            title = "شرکت در رویداد",
            description = "اگر می‌خواهید در رویدادها به‌عنوان تماشاگر شرکت کنید، در اینجا عضو شوید.",
            actionLabel = "ورود به بخش رویدادها",
            icon = Icons.Default.Event,
            imageRes = R.drawable.img_venue_hall_stage,
            accentColor = ClassicalNavy,
            cardTestTag = "club_main_card_events",
            actionTestTag = "club_main_action_events"
        )
    )

    val specializedClubs: List<SpecializedClubSpec> = listOf(
        SpecializedClubSpec(
            id = "specialized_pop",
            title = "باشگاه پاپ",
            genreLabel = "پاپ",
            subtitle = "فضای ویژه علاقه‌مندان و فعالان موسیقی پاپ و آثار معاصر",
            icon = Icons.Default.Mic,
            imageRes = R.drawable.img_club_pop_1796895864363,
            accentColor = ContemporaryTeal,
            cardTestTag = "specialized_club_card_pop",
            joinButtonTestTag = "specialized_club_join_pop"
        ),
        SpecializedClubSpec(
            id = "specialized_rock",
            title = "باشگاه راک",
            genreLabel = "راک",
            subtitle = "کانون علاقه‌مندان و گروه‌های موسیقی راک و سازهای الکتریک",
            icon = Icons.Default.ElectricBolt,
            imageRes = R.drawable.img_club_rock_1796895863827,
            accentColor = StageBurgundy,
            cardTestTag = "specialized_club_card_rock",
            joinButtonTestTag = "specialized_club_join_rock"
        ),
        SpecializedClubSpec(
            id = "specialized_classic",
            title = "باشگاه کلاسیک",
            genreLabel = "کلاسیک",
            subtitle = "محفل دوستداران رپرتوار کلاسیک، پیانو و موسیقی مجلسی",
            icon = Icons.Default.Piano,
            imageRes = R.drawable.img_inst_piano,
            accentColor = ClassicalNavy,
            cardTestTag = "specialized_club_card_classic",
            joinButtonTestTag = "specialized_club_join_classic"
        ),
        SpecializedClubSpec(
            id = "specialized_traditional",
            title = "باشگاه سنتی",
            genreLabel = "سنتی",
            subtitle = "خانه علاقه‌مندان موسیقی اصیل ایرانی، دستگاهی و ردیف",
            icon = Icons.Default.MusicNote,
            imageRes = R.drawable.img_club_traditional_1796895863563,
            accentColor = TraditionalJade,
            cardTestTag = "specialized_club_card_traditional",
            joinButtonTestTag = "specialized_club_join_traditional"
        ),
        SpecializedClubSpec(
            id = "specialized_folk",
            title = "باشگاه محلی",
            genreLabel = "محلی",
            subtitle = "ویژه دوستداران موسیقی محلی، مقامی و نواهای بومی کرمانشاه",
            icon = Icons.Default.GraphicEq,
            imageRes = R.drawable.img_inst_daf,
            accentColor = FestivalAmber,
            cardTestTag = "specialized_club_card_folk",
            joinButtonTestTag = "specialized_club_join_folk"
        ),
        SpecializedClubSpec(
            id = "specialized_fusion",
            title = "باشگاه تلفیقی",
            genreLabel = "تلفیقی",
            subtitle = "فضای خلاقیت برای علاقه‌مندان به پیوند سبک‌های سنتی و مدرن",
            icon = Icons.Default.LibraryMusic,
            imageRes = R.drawable.img_rehearsal_ensemble_1796895866399,
            accentColor = DeepGold,
            cardTestTag = "specialized_club_card_fusion",
            joinButtonTestTag = "specialized_club_join_fusion"
        )
    )
}

/**
 * Normalizes Persian/Arabic-Indic numerals and validates Iranian mobile numbers
 * (09XXXXXXXXX, +989XXXXXXXXX, 00989XXXXXXXXX, 989XXXXXXXXX).
 * Returns normalized 11-digit "09XXXXXXXXX" or null if invalid.
 */
fun normalizeAndValidateIranianMobile(raw: String): String? {
    val ascii = buildString(raw.length) {
        for (ch in raw) {
            when (ch) {
                in '۰'..'۹' -> append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                in '0'..'9', '+' -> append(ch)
            }
        }
    }
    val normalized = when {
        ascii.startsWith("+98") -> "0" + ascii.removePrefix("+98")
        ascii.startsWith("0098") -> "0" + ascii.removePrefix("0098")
        ascii.startsWith("98") && ascii.length == 12 -> "0" + ascii.removePrefix("98")
        else -> ascii
    }
    return if (normalized.length == 11 && normalized.startsWith("09") && normalized.all { it.isDigit() }) {
        normalized
    } else {
        null
    }
}

fun LazyListScope.performancesClubsTabContent(
    showingSpecializedClubs: Boolean,
    useTwoColumns: Boolean,
    onOpenGeneralClubForm: () -> Unit,
    onEnterSpecializedClubs: () -> Unit,
    onBackToMainClubs: () -> Unit,
    onOpenSpecializedClubForm: (SpecializedClubSpec) -> Unit,
    onOpenSelectedMusic: () -> Unit,
    onOpenEvents: () -> Unit
) {
    if (!showingSpecializedClubs) {
        item(key = "clubs_main_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MokText(
                    text = "باشگاه‌ها",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.testTag("society_section_header")
                )
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MetallicGoldBrush)
                )
                MokText(
                    text = "دسته‌بندی مورد نظر خود را برای عضویت، مشاهده برگزیدگان یا شرکت در رویدادها انتخاب کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown.copy(alpha = 0.80f)
                )
            }
        }

        val categories = PerformancesClubsCatalog.mainCategories
        if (useTwoColumns) {
            val rows = categories.chunked(2)
            itemsIndexed(rows, key = { idx, row -> "club_main_row_${row.first().id}_$idx" }) { rowIdx, pair ->
                StaggeredLuxuryReveal(index = rowIdx) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { spec ->
                            MainClubCategoryCard(
                                spec = spec,
                                onAction = {
                                    when (spec.id) {
                                        "general" -> onOpenGeneralClubForm()
                                        "specialized" -> onEnterSpecializedClubs()
                                        "selected" -> onOpenSelectedMusic()
                                        "events" -> onOpenEvents()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            itemsIndexed(categories, key = { _, spec -> "club_main_${spec.id}" }) { idx, spec ->
                StaggeredLuxuryReveal(index = idx) {
                    MainClubCategoryCard(
                        spec = spec,
                        onAction = {
                            when (spec.id) {
                                "general" -> onOpenGeneralClubForm()
                                "specialized" -> onEnterSpecializedClubs()
                                "selected" -> onOpenSelectedMusic()
                                "events" -> onOpenEvents()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                    )
                }
            }
        }
    } else {
        item(key = "clubs_specialized_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBackToMainClubs,
                    border = BorderStroke(1.dp, DeepGold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("specialized_clubs_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "بازگشت به باشگاه‌ها",
                        tint = DarkBrown,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    MokText(
                        text = "بازگشت به باشگاه‌ها",
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }

                MokText(
                    text = "باشگاه تخصصی",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.testTag("specialized_clubs_section_header")
                )
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MetallicGoldBrush)
                )
                MokText(
                    text = "اگر سبک خاصی از موسیقی را دنبال می‌کنید، در این باشگاه عضو شوید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DarkBrown.copy(alpha = 0.85f)
                )
            }
        }

        val specialized = PerformancesClubsCatalog.specializedClubs
        if (useTwoColumns) {
            val rows = specialized.chunked(2)
            itemsIndexed(rows, key = { idx, row -> "spec_club_row_${row.first().id}_$idx" }) { rowIdx, pair ->
                StaggeredLuxuryReveal(index = rowIdx) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { club ->
                            SpecializedClubCard(
                                club = club,
                                onRequestMembership = { onOpenSpecializedClubForm(club) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            itemsIndexed(specialized, key = { _, club -> "spec_club_${club.id}" }) { idx, club ->
                StaggeredLuxuryReveal(index = idx) {
                    SpecializedClubCard(
                        club = club,
                        onRequestMembership = { onOpenSpecializedClubForm(club) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MainClubCategoryCard(
    spec: MainClubCategorySpec,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    BetmoLuxuryGlassCard(
        modifier = modifier.testTag(spec.cardTestTag),
        shape = RoundedCornerShape(20.dp),
        containerColor = WarmWhite,
        borderStroke = BorderStroke(1.2.dp, spec.accentColor.copy(alpha = 0.45f)),
        shadowElevation = 4.dp,
        onClick = onAction
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val context = LocalContext.current
            val headerImageRequest = remember(spec.imageRes) {
                ImageRequest.Builder(context)
                    .data(spec.imageRes)
                    .size(480, 240)
                    .crossfade(false)
                    .build()
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .background(MokMidnight)
            ) {
                AsyncImage(
                    model = headerImageRequest,
                    contentDescription = spec.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MokMidnight.copy(alpha = 0.25f),
                                    MokMidnight.copy(alpha = 0.85f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = spec.accentColor.copy(alpha = 0.92f),
                        border = BorderStroke(1.2.dp, GoldLight),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = spec.title,
                                tint = WarmWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    MokText(
                        text = spec.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MokText(
                    text = spec.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DarkBrown.copy(alpha = 0.90f),
                    minLines = 2
                )

                LuxuryGoldButton(
                    onClick = onAction,
                    darkStyle = spec.id == "general" || spec.id == "specialized",
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(spec.actionTestTag)
                ) {
                    MokText(
                        text = spec.actionLabel,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecializedClubCard(
    club: SpecializedClubSpec,
    onRequestMembership: () -> Unit,
    modifier: Modifier = Modifier
) {
    BetmoLuxuryGlassCard(
        modifier = modifier.testTag(club.cardTestTag),
        shape = RoundedCornerShape(18.dp),
        containerColor = WarmWhite,
        borderStroke = BorderStroke(1.2.dp, club.accentColor.copy(alpha = 0.45f)),
        shadowElevation = 3.dp,
        onClick = onRequestMembership
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val context = LocalContext.current
            val clubImageRequest = remember(club.imageRes) {
                ImageRequest.Builder(context)
                    .data(club.imageRes)
                    .size(480, 220)
                    .crossfade(false)
                    .build()
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(MokMidnight)
            ) {
                AsyncImage(
                    model = clubImageRequest,
                    contentDescription = club.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MokMidnight.copy(alpha = 0.86f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = club.accentColor.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, GoldLight),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = club.icon,
                                contentDescription = club.title,
                                tint = WarmWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    MokText(
                        text = club.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MokText(
                    text = club.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown.copy(alpha = 0.84f),
                    minLines = 2
                )
                Button(
                    onClick = onRequestMembership,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = club.accentColor,
                        contentColor = WarmWhite
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(club.joinButtonTestTag)
                ) {
                    MokText(
                        text = "درخواست عضویت",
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
fun ClubMembershipRequestDialog(
    target: ClubMembershipTarget,
    defaultFirstName: String = "",
    defaultLastName: String = "",
    defaultPhone: String = "",
    onDismiss: () -> Unit,
    onSubmitRequest: (
        firstName: String,
        lastName: String,
        phone: String,
        clubTitle: String,
        clubCategory: String,
        onResult: (Result<Unit>) -> Unit
    ) -> Unit
) {
    val sessionProfile = com.example.ui.components.LocalPortalSession.current
    val sanitizeIdentity: (String) -> String = { raw ->
        val clean = raw.trim()
        val lower = clean.lowercase()
        if (lower in setOf("مهمان", "mok", "مهمان mok", "کاربر مهمان", "بازدیدکننده مهمان mok", "بازدیدکننده مهمان")) "" else clean
    }
    val resolvedFirstName = sanitizeIdentity(defaultFirstName).ifBlank {
        if (sessionProfile.authenticated) sanitizeIdentity(sessionProfile.firstName) else ""
    }
    val resolvedLastName = sanitizeIdentity(defaultLastName).ifBlank {
        if (sessionProfile.authenticated) sanitizeIdentity(sessionProfile.lastName) else ""
    }
    val resolvedPhone = defaultPhone.trim().ifBlank {
        if (sessionProfile.authenticated) sessionProfile.phone.trim() else ""
    }
    var firstName by remember(target.id, resolvedFirstName) { mutableStateOf(resolvedFirstName) }
    var lastName by remember(target.id, resolvedLastName) { mutableStateOf(resolvedLastName) }
    var phone by remember(target.id, resolvedPhone) { mutableStateOf(resolvedPhone) }
    val hasAutofill = sessionProfile.authenticated && (resolvedFirstName.isNotBlank() || resolvedLastName.isNotBlank() || resolvedPhone.isNotBlank())

    var firstNameError by remember(target.id) { mutableStateOf<String?>(null) }
    var lastNameError by remember(target.id) { mutableStateOf<String?>(null) }
    var phoneError by remember(target.id) { mutableStateOf<String?>(null) }

    var isSubmitting by remember(target.id) { mutableStateOf(false) }
    var submitSuccess by remember(target.id) { mutableStateOf(false) }
    var submitErrorMessage by remember(target.id) { mutableStateOf<String?>(null) }

    val reduceMotion = LocalReduceMotion.current

    if (target.id.equals("general", ignoreCase = true)) {
        androidx.compose.runtime.LaunchedEffect(target.id) { onDismiss() }
        return
    }

    fun clearAndDismiss() {
        if (isSubmitting) return
        firstName = ""
        lastName = ""
        phone = ""
        firstNameError = null
        lastNameError = null
        phoneError = null
        submitErrorMessage = null
        submitSuccess = false
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = ::clearAndDismiss,
        containerColor = ParchmentCream,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.testTag("club_membership_dialog_${target.id}"),
        title = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = target.accentColor,
                        border = BorderStroke(1.dp, GoldAccent),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = target.icon,
                                contentDescription = target.title,
                                tint = WarmWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        MokText(
                            text = target.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "فرم درخواست عضویت",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        },
        text = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (submitSuccess) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SuccessGreen.copy(alpha = 0.12f),
                            border = BorderStroke(1.2.dp, SuccessGreen.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("club_membership_success_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "ارسال موفق",
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(40.dp)
                                )
                                MokText(
                                    text = CLUB_MEMBERSHIP_SUCCESS_MESSAGE,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal,
                                    textAlign = TextAlign.Center
                                )
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = FestivalAmber.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.55f))
                                ) {
                                    MokText(
                                        text = "وضعیت درخواست: $CLUB_MEMBERSHIP_INITIAL_STATUS_FA",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = target.accentColor.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, target.accentColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MokText(
                                text = "دسته‌بندی انتخاب‌شده: ${target.title} • وضعیت اولیه: $CLUB_MEMBERSHIP_INITIAL_STATUS_FA",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        MokText(
                            text = if (hasAutofill) {
                                "اطلاعات موجود از پروفایل شما به‌صورت خودکار پر شده است؛ ویرایش در این فرم فقط برای همین درخواست ثبت می‌شود."
                            } else {
                                "فقط اطلاعات لازم همین درخواست را وارد کنید؛ بدون نیاز به تکمیل پروفایل اصلی ثبت می‌شود."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold,
                            fontWeight = FontWeight.Normal
                        )

                        OutlinedTextField(
                            value = firstName,
                            onValueChange = {
                                firstName = it
                                firstNameError = null
                                submitErrorMessage = null
                            },
                            enabled = !isSubmitting,
                            label = { MokText("نام") },
                            placeholder = { MokText("نام خود را وارد کنید") },
                            singleLine = true,
                            isError = firstNameError != null,
                            supportingText = firstNameError?.let { err -> { MokText(err) } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("club_membership_first_name_input")
                        )

                        OutlinedTextField(
                            value = lastName,
                            onValueChange = {
                                lastName = it
                                lastNameError = null
                                submitErrorMessage = null
                            },
                            enabled = !isSubmitting,
                            label = { MokText("نام خانوادگی") },
                            placeholder = { MokText("نام خانوادگی خود را وارد کنید") },
                            singleLine = true,
                            isError = lastNameError != null,
                            supportingText = lastNameError?.let { err -> { MokText(err) } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("club_membership_last_name_input")
                        )

                        OutlinedTextField(
                            value = phone,
                            onValueChange = {
                                phone = it
                                phoneError = null
                                submitErrorMessage = null
                            },
                            enabled = !isSubmitting,
                            label = { MokText("شماره تماس") },
                            placeholder = { MokText("۰۹۱۲۳۴۵۶۷۸۹") },
                            singleLine = true,
                            isError = phoneError != null,
                            supportingText = phoneError?.let { err -> { MokText(err) } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("club_membership_phone_input")
                        )

                        if (submitErrorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("club_membership_error_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = "خطا",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    MokText(
                                        text = submitErrorMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
            confirmButton = {
                if (submitSuccess) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ClassicalNavy,
                            contentColor = WarmWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("club_membership_close_btn")
                    ) {
                        MokText("بستن", fontWeight = FontWeight.Normal)
                    }
                } else {
                    Button(
                        onClick = {
                            if (isSubmitting) return@Button
                            val cleanFirst = firstName.trim()
                            val cleanLast = lastName.trim()
                            val cleanPhoneRaw = phone.trim()

                            var hasError = false
                            if (cleanFirst.length < 2) {
                                firstNameError = "لطفاً نام خود را وارد کنید."
                                hasError = true
                            }
                            if (cleanLast.length < 2) {
                                lastNameError = "لطفاً نام خانوادگی خود را وارد کنید."
                                hasError = true
                            }
                            val validPhone = normalizeAndValidateIranianMobile(cleanPhoneRaw)
                            if (cleanPhoneRaw.isEmpty()) {
                                phoneError = "لطفاً شماره تماس خود را وارد کنید."
                                hasError = true
                            } else if (validPhone == null) {
                                phoneError = "شماره تماس معتبر نیست (نمونه: ۰۹۱۲۳۴۵۶۷۸۹)."
                                hasError = true
                            }
                            if (hasError || validPhone == null) return@Button

                            isSubmitting = true
                            submitErrorMessage = null
                            onSubmitRequest(
                                cleanFirst,
                                cleanLast,
                                validPhone,
                                target.title,
                                target.categoryLabel
                            ) { result ->
                                isSubmitting = false
                                result.fold(
                                    onSuccess = {
                                        submitSuccess = true
                                        submitErrorMessage = null
                                    },
                                    onFailure = {
                                        submitErrorMessage = CLUB_MEMBERSHIP_ERROR_MESSAGE
                                    }
                                )
                            }
                        },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = target.accentColor,
                            contentColor = WarmWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("club_membership_submit_btn")
                    ) {
                        if (isSubmitting) {
                            if (!reduceMotion) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = WarmWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            MokText("در حال ارسال...", fontWeight = FontWeight.Normal)
                        } else {
                            MokText("ارسال درخواست عضویت", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            },
            dismissButton = {
                if (!submitSuccess) {
                    TextButton(
                        onClick = ::clearAndDismiss,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("club_membership_cancel_btn")
                    ) {
                        MokText("انصراف", color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                }
            }
        )
}
