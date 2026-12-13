package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AboutUsDarkNavy
import com.example.ui.theme.AboutUsMidnightNavy
import com.example.ui.theme.AboutUsMutedGold
import com.example.ui.theme.AboutUsSoftWarmGray
import com.example.ui.theme.AboutUsWarmIvory
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.LocalReduceMotion

private data class MokActivityItem(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector
)

private val mokActivities = listOf(
    MokActivityItem(
        id = "organizations",
        title = "تشکل‌ها:",
        description = "بستری برای شکل‌گیری، معرفی و فعالیت تشکل‌های دانش‌آموزی، دانشجویی، شهروندی و مجموعه‌های فرهنگی و هنری.",
        icon = Icons.Outlined.Groups
    ),
    MokActivityItem(
        id = "clubs",
        title = "کلوب‌ها:",
        description = "فضایی برای گردهمایی افراد دارای علایق و دغدغه‌های مشترک، تبادل نظر و شکل‌گیری ارتباطات اختصاصی.",
        icon = Icons.Outlined.Forum
    ),
    MokActivityItem(
        id = "ensembles",
        title = "گروه‌های نوازی:",
        description = "بستری برای معرفی، دسته‌بندی و ارتباط میان گروه‌های موسیقی، سبک‌ها و رده‌های سنی مختلف.",
        icon = Icons.Outlined.LibraryMusic
    ),
    MokActivityItem(
        id = "events",
        title = "اجراها و رویدادها:",
        description = "فضایی برای معرفی برنامه‌ها، فعالیت‌ها، اجراها و رویدادهای فرهنگی و هنری.",
        icon = Icons.Outlined.Event
    ),
    MokActivityItem(
        id = "workshops",
        title = "کارگاه‌ها و برنامه‌های آموزشی:",
        description = "فرصتی برای یادگیری، انتقال تجربه، رشد مهارت‌ها و توسعه توانمندی‌های فردی و گروهی.",
        icon = Icons.Outlined.School
    ),
    MokActivityItem(
        id = "news",
        title = "اخبار و اطلاع‌رسانی:",
        description = "راهی برای دنبال‌کردن تازه‌ترین اخبار، فعالیت‌ها و اتفاقات مرتبط با مجموعه.",
        icon = Icons.Outlined.Newspaper
    )
)

@Composable
fun AboutUsScreen(
    onBack: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val reduceMotion = LocalReduceMotion.current
    val entryAlpha = remember { Animatable(if (reduceMotion) 1f else 0.94f) }
    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            entryAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(AboutUsMidnightNavy)
                .graphicsLayer { alpha = entryAlpha.value }
                .testTag("about_us_root")
        ) {
            val isWideScreen = maxWidth >= 600.dp
            val isNarrowScreen = maxWidth < 360.dp
            val horizontalPadding = when {
                isWideScreen -> 28.dp
                isNarrowScreen -> 12.dp
                else -> 16.dp
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("about_us_list"),
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = 14.dp,
                    bottom = 88.dp
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Editorial Back Header
                item(key = "about_us_header") {
                    EditorialColumnContainer {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = onBack,
                                shape = RoundedCornerShape(12.dp),
                                color = AboutUsDarkNavy,
                                border = BorderStroke(1.dp, AboutUsMutedGold.copy(alpha = 0.42f)),
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("about_us_back_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "بازگشت",
                                        tint = AboutUsWarmIvory,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "بازگشت",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AboutUsWarmIvory,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Text(
                                text = "MOK",
                                fontFamily = CinzelFontFamily,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    letterSpacing = 4.sp,
                                    textDirection = TextDirection.Ltr
                                ),
                                color = AboutUsMutedGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // 1. Two-Column Founder Introduction (always side-by-side on mobile & tablet)
                item(key = "about_us_founder_two_column") {
                    EditorialColumnContainer {
                        val portraitWeight = if (isWideScreen) 0.30f else 0.37f
                        val infoWeight = 1f - portraitWeight
                        val cardPadding = if (isNarrowScreen) 12.dp else 16.dp
                        val columnGap = if (isNarrowScreen) 10.dp else 14.dp

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = AboutUsDarkNavy,
                            border = BorderStroke(1.dp, AboutUsMutedGold.copy(alpha = 0.40f)),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("about_us_founder_section")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(cardPadding),
                                horizontalArrangement = Arrangement.spacedBy(columnGap),
                                verticalAlignment = Alignment.Top
                            ) {
                                // Area A – Compact Founder Portrait (35-40% width)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, AboutUsMutedGold.copy(alpha = 0.70f)),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .weight(portraitWeight)
                                        .aspectRatio(3f / 4f)
                                        .testTag("about_us_founder_photo_frame")
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.founder_soheil_dolatmandi),
                                        contentDescription = "سهیل دولتمندی — برنامه‌ساز و بنیان‌گذار MOK",
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.TopCenter,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(11.dp))
                                            .testTag("about_us_founder_photo")
                                    )
                                }

                                // Area B – Founder Identity & Statement (60-65% width, displayed once)
                                Column(
                                    modifier = Modifier
                                        .weight(infoWeight)
                                        .testTag("about_us_founder_info_column"),
                                    verticalArrangement = Arrangement.spacedBy(if (isNarrowScreen) 6.dp else 8.dp)
                                ) {
                                    Text(
                                        text = "سهیل دولتمندی",
                                        style = (if (isNarrowScreen) {
                                            MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 22.sp)
                                        } else {
                                            MaterialTheme.typography.headlineSmall.copy(lineHeight = 26.sp)
                                        }),
                                        color = AboutUsWarmIvory,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("about_us_founder_name")
                                    )

                                    Text(
                                        text = "برنامه‌ساز و بنیان‌گذار MOK",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            lineHeight = 18.sp
                                        ),
                                        color = AboutUsSoftWarmGray,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.testTag("about_us_founder_title")
                                    )

                                    HorizontalDivider(
                                        color = AboutUsMutedGold.copy(alpha = 0.30f),
                                        thickness = 1.dp,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )

                                    Text(
                                        text = "سخنی ماندگار",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AboutUsMutedGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("about_us_statement_heading")
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = AboutUsMidnightNavy,
                                        border = BorderStroke(1.dp, AboutUsMutedGold.copy(alpha = 0.32f)),
                                        shadowElevation = 0.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(IntrinsicSize.Min)
                                                .padding(horizontal = 10.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(2.5.dp)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(AboutUsMutedGold)
                                            )
                                            Text(
                                                text = "«هر اندیشه‌ای می‌تواند آغازگر یک اتفاق بزرگ باشد؛ اگر فرصتی برای شکوفایی پیدا کند.»",
                                                style = (if (isNarrowScreen) {
                                                    MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp)
                                                } else {
                                                    MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp)
                                                }),
                                                color = AboutUsWarmIvory,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("about_us_statement_quote")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Official MOK Introduction
                item(key = "about_us_introduction") {
                    EditorialColumnContainer {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = AboutUsDarkNavy,
                            border = BorderStroke(1.dp, AboutUsMutedGold.copy(alpha = 0.32f)),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("about_us_intro_section")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 22.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = AboutUsMidnightNavy,
                                        border = BorderStroke(1.dp, AboutUsMutedGold.copy(alpha = 0.55f)),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.mok_logo),
                                            contentDescription = "نشان رسمی MOK",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(4.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(1.dp)
                                            .background(AboutUsMutedGold.copy(alpha = 0.25f))
                                    )
                                }

                                Text(
                                    text = "MOK | موک بستری برای هم‌اندیشی، هم‌آفرینی و شکوفایی استعدادها",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        lineHeight = 30.sp
                                    ),
                                    color = AboutUsWarmIvory,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("about_us_intro_heading")
                                )

                                GoldOrnamentDivider()

                                EditorialBodyParagraph(
                                    text = "MOK؛ فراتر از یک اپلیکیشن، دریچه‌ای به سوی یک جامعه فرهنگی، هنری و اجتماعی پویا است.",
                                    highlightInk = true
                                )
                                EditorialBodyParagraph(
                                    text = "موک با هدف ایجاد بستری یکپارچه برای گردهم‌آوردن افراد، استعدادها، هنرمندان، علاقه‌مندان و گروه‌های فعال فرهنگی و اجتماعی شکل گرفته است؛ فضایی که در آن ارتباط، تعامل، یادگیری، خلاقیت و همکاری، زمینه‌ساز شکل‌گیری تجربه‌هایی ارزشمند و فرصت‌هایی تازه می‌شوند."
                                )
                                EditorialBodyParagraph(
                                    text = "ما در MOK باور داریم که هر فرد، استعدادی ارزشمند، هر ایده، ظرفیتی برای رشد و هر ارتباط سازنده، فرصتی برای خلق اتفاقی بزرگ‌تر است."
                                )
                                EditorialBodyParagraph(
                                    text = "موک تلاش می‌کند با فراهم‌کردن فضایی منسجم و تعاملی، فاصله میان افراد، گروه‌ها و مجموعه‌های مختلف را کمتر کند و زمینه‌ای برای معرفی توانمندی‌ها، شکل‌گیری همکاری‌های تازه و گسترش فعالیت‌های فرهنگی، هنری و اجتماعی فراهم آورد."
                                )
                            }
                        }
                    }
                }

                // 3. «در MOK چه می‌گذرد؟» & Six Activity Categories
                item(key = "about_us_activities_header") {
                    EditorialColumnContainer {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .testTag("about_us_activities_section"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "در MOK چه می‌گذرد؟",
                                style = MaterialTheme.typography.headlineSmall,
                                color = AboutUsWarmIvory,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("about_us_activities_heading")
                            )
                            Text(
                                text = "در موک، بخش‌های مختلفی برای مشارکت، ارتباط و فعالیت در نظر گرفته شده است:",
                                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                                color = AboutUsSoftWarmGray
                            )
                        }
                    }
                }

                if (isWideScreen) {
                    items(
                        count = (mokActivities.size + 1) / 2,
                        key = { rowIdx -> "about_us_activity_row_$rowIdx" }
                    ) { rowIdx ->
                        val pair = mokActivities.drop(rowIdx * 2).take(2)
                        EditorialColumnContainer {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { item ->
                                    ActivityCategoryCard(
                                        item = item,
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
                    items(
                        count = mokActivities.size,
                        key = { idx -> "about_us_activity_${mokActivities[idx].id}" }
                    ) { idx ->
                        val item = mokActivities[idx]
                        EditorialColumnContainer {
                            ActivityCategoryCard(
                                item = item,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 4. «چشم‌انداز ما»
                item(key = "about_us_vision") {
                    EditorialColumnContainer {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = AboutUsDarkNavy,
                            border = BorderStroke(1.dp, AboutUsMutedGold.copy(alpha = 0.42f)),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("about_us_vision_section")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 22.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(22.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(AboutUsMutedGold)
                                    )
                                    Text(
                                        text = "چشم‌انداز ما",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = AboutUsWarmIvory,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("about_us_vision_heading")
                                    )
                                }

                                EditorialBodyParagraph(
                                    text = "چشم‌انداز MOK، ایجاد جامعه‌ای پویا، مشارکت‌محور و خلاق است؛ جامعه‌ای که در آن استعدادها دیده شوند، ایده‌ها فرصت ظهور پیدا کنند، همکاری‌ها شکل بگیرند و مسیر رشد و پیشرفت برای افراد و مجموعه‌ها هموارتر شود."
                                )
                                EditorialBodyParagraph(
                                    text = "ما معتقدیم فرهنگ و هنر زمانی شکوفاتر می‌شوند که افراد فرصت ارتباط، مشارکت و خلق مشترک داشته باشند."
                                )

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AboutUsMidnightNavy,
                                    border = BorderStroke(1.dp, AboutUsMutedGold.copy(alpha = 0.38f)),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "MOK برای ارتباط‌گرفتن، برای آموختن، برای ساختن و برای کنار هم رشدکردن است.",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            lineHeight = 26.sp
                                        ),
                                        color = AboutUsMutedGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. «به جامعه MOK بپیوندید»
                item(key = "about_us_join") {
                    EditorialColumnContainer {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = AboutUsDarkNavy,
                            border = BorderStroke(1.dp, AboutUsMutedGold.copy(alpha = 0.32f)),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("about_us_join_section")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 22.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = "به جامعه MOK بپیوندید",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = AboutUsWarmIvory,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("about_us_join_heading")
                                )

                                HorizontalDivider(
                                    color = AboutUsMutedGold.copy(alpha = 0.32f),
                                    thickness = 1.dp
                                )

                                EditorialBodyParagraph(
                                    text = "اگر به فرهنگ، هنر، موسیقی، یادگیری، خلاقیت و فعالیت‌های اجتماعی علاقه‌مند هستید، موک می‌تواند نقطه شروع ارتباط شما با دنیایی از افراد، ایده‌ها و فرصت‌های تازه باشد."
                                )

                                Text(
                                    text = "MOK؛ جایی برای دیده‌شدن استعدادها، شنیده‌شدن ایده‌ها و شکل‌گرفتن اتفاق‌های ماندگار.",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        lineHeight = 25.sp
                                    ),
                                    color = AboutUsMutedGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // 6. Final Section – «همراهی شما، سرمایه ارزشمند MOK»
                item(key = "about_us_closing") {
                    EditorialColumnContainer {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = AboutUsDarkNavy,
                            border = BorderStroke(1.dp, AboutUsMutedGold.copy(alpha = 0.55f)),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("about_us_closing_section")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 22.dp, vertical = 26.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                GoldOrnamentDivider(
                                    lineColor = AboutUsMutedGold.copy(alpha = 0.38f),
                                    diamondColor = AboutUsMutedGold
                                )

                                Text(
                                    text = "همراهی شما، سرمایه ارزشمند MOK",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        lineHeight = 30.sp
                                    ),
                                    color = AboutUsMutedGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("about_us_closing_heading")
                                )

                                Text(
                                    text = "ما همواره پذیرای انتقادات سازنده و پیشنهادهای ارزشمند شما هستیم. باور داریم که با همراهی، همفکری و مشارکت شما بزرگواران، می‌توانیم این پلتفرم را روزبه‌روز توسعه دهیم و به جایگاه‌هایی والاتر و شایسته‌تر برسانیم.",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        lineHeight = 28.sp
                                    ),
                                    color = AboutUsWarmIvory
                                )

                                Text(
                                    text = "MOK با همراهی شما رشد می‌کند و با اندیشه‌های شما آینده‌ای روشن‌تر می‌سازد.",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        lineHeight = 28.sp
                                    ),
                                    color = AboutUsSoftWarmGray
                                )

                                HorizontalDivider(
                                    color = AboutUsMutedGold.copy(alpha = 0.28f),
                                    thickness = 1.dp
                                )

                                Text(
                                    text = "از اینکه بخشی از جامعه MOK هستید، سپاسگزاریم.",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        lineHeight = 26.sp
                                    ),
                                    color = AboutUsWarmIvory,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("about_us_closing_thanks")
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
private fun EditorialColumnContainer(
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
    ) {
        content()
    }
}

@Composable
private fun ActivityCategoryCard(
    item: MokActivityItem,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AboutUsDarkNavy,
        border = BorderStroke(1.dp, AboutUsMutedGold.copy(alpha = 0.28f)),
        shadowElevation = 0.dp,
        modifier = modifier.testTag("about_us_activity_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AboutUsMidnightNavy,
                border = BorderStroke(1.dp, AboutUsMutedGold.copy(alpha = 0.48f)),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = AboutUsMutedGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AboutUsWarmIvory,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 23.sp
                    ),
                    color = AboutUsSoftWarmGray
                )
            }
        }
    }
}

@Composable
private fun EditorialBodyParagraph(
    text: String,
    highlightInk: Boolean = false
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge.copy(
            lineHeight = 27.sp
        ),
        color = if (highlightInk) AboutUsWarmIvory else AboutUsSoftWarmGray,
        fontWeight = if (highlightInk) FontWeight.SemiBold else FontWeight.Normal
    )
}

@Composable
private fun GoldOrnamentDivider(
    lineColor: Color = AboutUsMutedGold.copy(alpha = 0.30f),
    diamondColor: Color = AboutUsMutedGold
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
    ) {
        val midY = size.height / 2f
        val midX = size.width / 2f
        val gap = 12.dp.toPx()

        drawLine(
            color = lineColor,
            start = Offset(0f, midY),
            end = Offset((midX - gap).coerceAtLeast(0f), midY),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = lineColor,
            start = Offset((midX + gap).coerceAtMost(size.width), midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx()
        )

        val d = 4.dp.toPx()
        val diamond = Path().apply {
            moveTo(midX, midY - d)
            lineTo(midX + d, midY)
            lineTo(midX, midY + d)
            lineTo(midX - d, midY)
            close()
        }
        drawPath(path = diamond, color = diamondColor)
    }
}
