package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Nightlife
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SmartAccessEvaluation
import com.example.data.model.SmartAccessSection
import com.example.data.model.SmartMembershipCategory
import com.example.data.model.SmartMembershipSubmission
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

internal fun categoryAccentColor(category: SmartMembershipCategory): Color = when (category) {
    SmartMembershipCategory.STUDENT -> TraditionalJade
    SmartMembershipCategory.UNIVERSITY -> ClassicalNavy
    SmartMembershipCategory.FREE_CITIZEN -> ContemporaryTeal
    SmartMembershipCategory.EXTERNAL_MUSICIAN -> StageBurgundy
}

internal fun categoryIcon(category: SmartMembershipCategory): ImageVector = when (category) {
    SmartMembershipCategory.STUDENT -> Icons.Default.School
    SmartMembershipCategory.UNIVERSITY -> Icons.Default.AccountBalance
    SmartMembershipCategory.FREE_CITIZEN -> Icons.Default.Groups
    SmartMembershipCategory.EXTERNAL_MUSICIAN -> Icons.Default.MusicNote
}

internal fun sectionVisualSpec(section: SmartAccessSection): Pair<ImageVector, Color> = when (section) {
    SmartAccessSection.ATLAS_MEMBERSHIP -> Icons.Default.Explore to ClassicalNavy
    SmartAccessSection.GENERAL_CLUB -> Icons.Default.Groups to TraditionalJade
    SmartAccessSection.SPECIALIZED_CLUB -> Icons.Default.LibraryMusic to StageBurgundy
    SmartAccessSection.WORKSHOPS -> Icons.Default.School to ContemporaryTeal
    SmartAccessSection.BTMO_INTRO -> Icons.Default.Info to MokDeepNavy
    SmartAccessSection.EVENT_WINDOW -> Icons.Default.Event to FestivalAmber
    SmartAccessSection.AMBASSADOR_PORTAL -> Icons.Default.Campaign to DeepGold
    SmartAccessSection.GOLDEN_ANGELS_PORTAL -> Icons.Default.Star to FestivalAmber
    SmartAccessSection.SUGGESTIONS -> Icons.Default.Lightbulb to TraditionalJade
    SmartAccessSection.GROUP_PLAYING -> Icons.Default.MusicNote to StageBurgundy
    SmartAccessSection.CONTEST -> Icons.Default.EmojiEvents to DeepGold
    SmartAccessSection.FREE_THINKING_CHAIRS -> Icons.Default.Forum to ClassicalNavy
    SmartAccessSection.MUSIC_CLINIC -> Icons.Default.MedicalServices to ContemporaryTeal
    SmartAccessSection.ART_MUSIC -> Icons.Default.AutoAwesome to StageBurgundy
    SmartAccessSection.KERMANSHAH_MUSIC_NIGHTS -> Icons.Default.Nightlife to MokDeepNavy
    SmartAccessSection.NEWS -> Icons.Default.Newspaper to ClassicalNavy
    SmartAccessSection.HALL -> Icons.Default.Stadium to DeepGold
    SmartAccessSection.CLUBS -> Icons.Default.Groups to TraditionalJade
    SmartAccessSection.SARAYE_NAVAZANDEGAN -> Icons.Default.Home to StageBurgundy
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartMembershipResultsSection(
    submission: SmartMembershipSubmission,
    evaluation: SmartAccessEvaluation,
    onOpenSection: (SmartAccessSection) -> Unit,
    onEditAnswers: () -> Unit,
    onEditCategoryOrInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = categoryAccentColor(submission.category)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("smart_results_page"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BetmoLuxuryGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("smart_results_header_card"),
            shape = RoundedCornerShape(20.dp),
            borderStroke = BorderStroke(1.4.dp, SuccessGreen.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SuccessGreen.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = "دسترسی‌های فعال‌شده شما",
                            tint = SuccessGreen,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        MokText(
                            text = "دسترسی‌های فعال‌شده شما",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.testTag("smart_results_title")
                        )
                        MokText(
                            text = "${submission.category.titleFa} • ${evaluation.activatedSections.size} بخش فعال",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MokText(
                            text = "نام و نام خانوادگی: ${submission.demographics.fullName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "شماره تماس: ${submission.demographics.normalizedPhone()} | سن: ${submission.demographics.normalizedAge()} | جنسیت: ${submission.demographics.gender}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        if (submission.instrumentAndStyleSummary.isNotBlank()) {
                            MokText(
                                text = submission.instrumentAndStyleSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = ClassicalNavy,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        if (submission.submittedAtText.isNotBlank()) {
                            MokText(
                                text = "تاریخ ثبت و همگام‌سازی: ${submission.submittedAtText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold
                            )
                        }
                    }
                }

                MokText(
                    text = "توجه: فعال‌سازی دسترسی به معنای امکان ورود مستقیم به بخش‌های زیر است و عضویت خودکار در باشگاه‌ها، پورتال‌ها یا خرید خدمات را انجام نمی‌دهد.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onEditAnswers,
                        border = BorderStroke(1.2.dp, DeepGold),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("smart_results_edit_answers_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        MokText("ویرایش پاسخ‌ها", color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                    OutlinedButton(
                        onClick = onEditCategoryOrInfo,
                        border = BorderStroke(1.2.dp, accent),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("smart_results_edit_profile_btn")
                    ) {
                        MokText("تغییر تشکل / مشخصات", color = accent, fontWeight = FontWeight.Normal)
                    }
                }
            }
        }

        if (evaluation.activatedSections.isEmpty()) {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("smart_results_empty_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MokText(
                        text = "هنوز هیچ دسترسی فعالی انتخاب نشده است",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "بر اساس پاسخ‌های «خیر» شما در پرسشنامه، بخشی فعال نشده است. هر زمان که مایل باشید می‌توانید پاسخ‌های خود را ویرایش کنید تا بخش‌های مرتبط با علاقه‌مندی شما فعال شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    LuxuryGoldButton(
                        onClick = onEditAnswers,
                        darkStyle = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_results_empty_edit_btn")
                    ) {
                        MokText("ویرایش پاسخ‌های پرسشنامه", color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                }
            }
        } else {
            evaluation.activatedSections.forEachIndexed { idx, section ->
                val grantingNums = evaluation.grantingQuestionsBySection[section].orEmpty()
                StaggeredLuxuryReveal(index = idx) {
                    SmartAccessSectionCard(
                        section = section,
                        grantingQuestionNumbers = grantingNums,
                        onEnterSection = { onOpenSection(section) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartAccessSectionCard(
    section: SmartAccessSection,
    grantingQuestionNumbers: List<Int>,
    onEnterSection: () -> Unit
) {
    val (iconVec, accent) = sectionVisualSpec(section)
    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smart_access_card_${section.key}"),
        shape = RoundedCornerShape(18.dp),
        borderStroke = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = iconVec,
                        contentDescription = section.titleFa,
                        tint = accent,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MokText(
                        text = section.titleFa,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = section.destinationPathFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Normal
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SuccessGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "فعال",
                            tint = SuccessGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        MokText(
                            text = "فعال",
                            style = MaterialTheme.typography.labelSmall,
                            color = SuccessGreen,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }

            MokText(
                text = section.shortDescriptionFa,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )

            if (grantingQuestionNumbers.isNotEmpty()) {
                MokText(
                    text = "فعال‌شده بر اساس پاسخ مثبت به سوال ${grantingQuestionNumbers.joinToString(" و ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            LuxuryGoldButton(
                onClick = onEnterSection,
                darkStyle = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("smart_access_enter_btn_${section.key}")
            ) {
                MokText("ورود به بخش", fontWeight = FontWeight.Normal, color = GoldLight)
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "ورود به ${section.titleFa}",
                    tint = GoldLight,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun SmartMembershipEntryCard(
    savedProfile: SmartMembershipSubmission?,
    onOpenWizard: () -> Unit,
    onOpenResults: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = TraditionalJade,
    categoryTitleHint: String? = null,
    testTagPrefix: String = "smart_entry"
) {
    BetmoLuxuryGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card"),
        shape = RoundedCornerShape(20.dp),
        borderStroke = BorderStroke(1.4.dp, GoldAccent.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "پروفایل هوشمند عضویت در تشکل‌های MOK",
                        tint = accent,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BetmoAccentBadge(
                        text = categoryTitleHint ?: "سیستم هوشمند ارزیابی و دسترسی",
                        accentColor = accent
                    )
                    Spacer(Modifier.height(2.dp))
                    MokText(
                        text = "پروفایل هوشمند عضویت در تشکل‌های MOK",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }
            }

            MokText(
                text = if (savedProfile != null) {
                    "پروفایل هوشمند شما در «${savedProfile.category.titleFa}» ثبت شده و ${savedProfile.activatedSections.size} دسترسی مرتبط فعال است."
                } else {
                    "با تکمیل اطلاعات فردی و پاسخ به ۱۳ پرسش هوشمند، دسترسی‌های متناسب با علایق و سابقه موسیقی شما به‌صورت خودکار فعال می‌شود."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LuxuryGoldButton(
                    onClick = onOpenWizard,
                    darkStyle = false,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_open_wizard_btn")
                ) {
                    MokText(
                        text = if (savedProfile != null) "تکمیل / ویرایش پرسشنامه" else "شروع پروفایل هوشمند",
                        fontWeight = FontWeight.Normal,
                        color = TextPrimary
                    )
                }
                if (savedProfile != null) {
                    OutlinedButton(
                        onClick = onOpenResults,
                        border = BorderStroke(1.2.dp, accent),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_open_results_btn")
                    ) {
                        MokText("دسترسی‌های من (${savedProfile.activatedSections.size})", fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
    }
}
