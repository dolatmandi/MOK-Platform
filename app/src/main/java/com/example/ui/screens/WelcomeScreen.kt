package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.FloatingMusicalAtmosphere
import com.example.ui.components.LoopingVideoBackground
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.components.goldShimmerSweep
import com.example.ui.cms.MokCmsVisibilityBox
import com.example.ui.cms.mokCmsText
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

@Composable
fun WelcomeScreen(
    onContinue: (rememberSkip: Boolean) -> Unit,
    onOpenRegister: (() -> Unit)? = null,
    onOpenLogin: (() -> Unit)? = null
) {
    var dontShowAgain by remember { mutableStateOf(false) }

    val welcomeColors = com.example.ui.theme.rememberMokResolvedColors(
        componentId = "screen_welcome",
        sectionId = com.example.ui.theme.MokThemeSections.ACCESS,
        defaultContainerColor = MokDeepNavy,
        defaultBackgroundColor = MokMidnight
    )
    val effectiveScrim = when {
        welcomeColors.hasCustomGradient -> welcomeColors.surfaceGradientBrush() ?: Brush.verticalGradient(
            listOf(MokMidnight.copy(alpha = 0.68f), MokDeepNavy.copy(alpha = 0.62f), MokMidnight.copy(alpha = 0.88f))
        )
        welcomeColors.hasBackgroundOverride || welcomeColors.hasSurfaceOverride -> Brush.verticalGradient(
            listOf(
                welcomeColors.backgroundColor.copy(alpha = 0.72f),
                welcomeColors.containerColor.copy(alpha = 0.66f),
                welcomeColors.backgroundColor.copy(alpha = 0.90f)
            )
        )
        else -> Brush.verticalGradient(
            listOf(
                MokMidnight.copy(alpha = 0.68f),
                MokDeepNavy.copy(alpha = 0.62f),
                MokMidnight.copy(alpha = 0.88f)
            )
        )
    }

    LoopingVideoBackground(
        videoResId = R.raw.bg_piano_mok,
        fallbackImageRes = R.drawable.bg_piano_mok_poster,
        contentDescription = "پس‌زمینه موسیقی و پیانو MOK",
        testTagName = "welcome_piano_video_bg",
        scrimBrush = effectiveScrim
    ) {
        FloatingMusicalAtmosphere(darkTheme = true)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 560.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MokDeepNavy,
                    border = BorderStroke(1.8.dp, MetallicGoldBrush),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .size(84.dp)
                        .goldShimmerSweep()
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.mok_logo),
                        contentDescription = "لوگوی MOK",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                MokText(
                    text = "MOK",
                    fontFamily = CinzelFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldLight,
                    fontWeight = FontWeight.Normal
                )

                Spacer(modifier = Modifier.height(8.dp))

                MokText(
                    text = stringResource(R.string.btmo_welcome_title),
                    contentKey = "welcome.hero.title",
                    style = MaterialTheme.typography.headlineMedium,
                    color = WarmWhite,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))

                MokCmsVisibilityBox(
                    componentId = "screen_welcome",
                    titleFa = "کارت خوش‌آمدگویی MOK"
                ) {
                    BetmoLuxuryGlassCard(
                        shape = RoundedCornerShape(24.dp),
                        containerColor = WarmWhite.copy(alpha = 0.95f),
                        enableShimmer = false
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            MokText(
                                text = stringResource(R.string.btmo_welcome_body),
                                contentKey = "welcome.hero.desc",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary,
                                textAlign = TextAlign.Justify
                            )
                        StaggeredLuxuryReveal(index = 0) {
                            WelcomeHighlightRow(
                                icon = Icons.Default.Groups,
                                title = "آشنایی با تشکل‌ها و اجراهای موسیقی",
                                subtitle = "مجموعه‌ها، کنسرت‌ها، محصولات و رویدادها را بدون ثبت‌نام مرور کنید"
                            )
                        }
                        StaggeredLuxuryReveal(index = 1) {
                            WelcomeHighlightRow(
                                icon = Icons.Default.Apartment,
                                title = "انتخاب مسیر متناسب با علاقه و سطح شما",
                                subtitle = "تشکل‌های دانش‌آموزی، دانشجویی، شهروندی و آزاد با امکان عضویت هم‌زمان"
                            )
                        }
                        StaggeredLuxuryReveal(index = 2) {
                            WelcomeHighlightRow(
                                icon = Icons.Default.SupportAgent,
                                title = "خدمات تخصصی و راهنمایی در دسترس",
                                subtitle = "هر زمان نیاز داشتید، مرکز تخصصی MOK و پشتیبانی همراه شماست"
                            )
                        }
                    }
                }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MokDeepNavy.copy(alpha = 0.88f),
                border = BorderStroke(1.2.dp, MetallicGoldBrush),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(top = 18.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    // ۱. ورود آزاد و مشاهده بدون ثبت‌نام (ورود مستقیم به صفحه دسترسی‌ها)
                    LuxuryGoldButton(
                        onClick = { onContinue(dontShowAgain) },
                        darkStyle = false,
                        height = 54.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("welcome_start_button")
                    ) {
                        MokText(
                            text = "ورود آزاد و مشاهده بدون ثبت‌نام",
                            contentKey = "welcome.btn.enter",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Normal,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MokMidnight
                        )
                    }

                    // ۲. ثبت‌نام یا ورود یکپارچه
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenRegister?.invoke() ?: onContinue(dontShowAgain) },
                            border = BorderStroke(1.3.dp, GoldLight),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmWhite),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("welcome_register_button")
                        ) {
                            Icon(Icons.Default.HowToReg, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            MokText(
                                text = "ثبت‌نام",
                                contentKey = "welcome.btn.auth",
                                color = WarmWhite,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = { onOpenLogin?.invoke() ?: onContinue(dontShowAgain) },
                            border = BorderStroke(1.3.dp, GoldAccent),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmWhite),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("welcome_login_button")
                        ) {
                            Icon(Icons.Default.Login, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            MokText("ورود", color = WarmWhite, fontWeight = FontWeight.Normal, maxLines = 1)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = dontShowAgain,
                            onCheckedChange = { dontShowAgain = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = GoldAccent,
                                uncheckedColor = GoldLight,
                                checkmarkColor = MokMidnight
                            ),
                            modifier = Modifier.testTag("welcome_skip_checkbox")
                        )
                        MokText(
                            text = "در ورودهای بعدی مستقیماً وارد صفحه خانه شو",
                            contentKey = "welcome.skip.checkbox",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(GoldLight.copy(alpha = 0.28f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = DeepGold)
        }
        Column(modifier = Modifier.weight(1f)) {
            MokText(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
            MokText(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
