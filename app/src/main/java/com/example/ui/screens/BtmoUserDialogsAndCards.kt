package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.BtmoCenterItem
import com.example.data.model.BtmoDisplayConfig
import com.example.data.model.BtmoDisplayItem
import com.example.data.model.BtmoNetworkRequest
import com.example.data.model.BtmoRequestStatus
import com.example.data.model.BtmoServiceType
import com.example.data.model.BtmoSubscriptionRecord
import com.example.data.model.BtmoSubscriptionStatus
import com.example.data.model.BtmoTrackType
import com.example.data.model.BtmoUserStatusBundle
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar

internal fun resolveBtmoDisplayIcon(iconKey: String): ImageVector =
    when (iconKey.trim().uppercase()) {
        "SCHOOL" -> Icons.Default.School
        "PERSON" -> Icons.Default.Person
        "HOW_TO_REG" -> Icons.Default.HowToReg
        "AUTORENEW" -> Icons.Default.Autorenew
        "SUPPORT_AGENT" -> Icons.Default.SupportAgent
        "BUSINESS" -> Icons.Default.Business
        "MUSIC_NOTE" -> Icons.Default.MusicNote
        "STAR" -> Icons.Default.Star
        else -> Icons.Default.Info
    }

@Composable
internal fun BtmoMembershipTracksSection(
    displayConfig: BtmoDisplayConfig,
    userStatus: BtmoUserStatusBundle,
    isAuthenticated: Boolean,
    selectedTrack: BtmoTrackType? = null,
    onSelectAcademy: () -> Unit,
    onSelectIndividual: () -> Unit
) {
    val trackItems = remember(displayConfig) {
        displayConfig.visibleItemsForKind("TRACK")
    }
    val customSections = remember(displayConfig) {
        displayConfig.visibleItemsForKind("CUSTOM_SECTION")
    }

    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("btmo_membership_tracks_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BetmoAccentBadge(text = "شبکه عضویت و خدمات BTMO", accentColor = ClassicalNavy)
            MokText(
                text = "مسیرهای عضویت در BTMO",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            MokText(
                text = "برای پیوستن و استفاده از خدمات شبکه BTMO، مسیر متناسب با خود را انتخاب کنید:",
                style = MaterialTheme.typography.bodySmall,
                color = DarkBrown.copy(alpha = 0.84f)
            )

            trackItems.forEach { trackItem ->
                val isIndividualTrack = trackItem.actionKey.equals("TRACK_INDIVIDUAL", ignoreCase = true) ||
                    trackItem.trackScope.equals("INDIVIDUAL", ignoreCase = true)
                val trackType = if (isIndividualTrack) BtmoTrackType.INDIVIDUAL else BtmoTrackType.ACADEMY
                val isSelected = selectedTrack == trackType
                val cardTag = if (isIndividualTrack) {
                    "btmo_track_individual_card"
                } else {
                    "btmo_track_academy_card"
                }
                val activeSub = if (isIndividualTrack) {
                    userStatus.individualSubscription
                } else {
                    userStatus.academySubscription
                }

                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val isHighlighted = isSelected || isPressed

                val cardBackgroundColor = if (isIndividualTrack) {
                    if (isHighlighted) CreamBg else WarmWhite
                } else {
                    if (isHighlighted) MokRoyalNavy else MokDeepNavy
                }
                val titleColor = if (isIndividualTrack) MokDeepNavy else WarmWhite
                val descriptionColor = if (isIndividualTrack) {
                    MokRoyalNavy.copy(alpha = 0.84f)
                } else {
                    WarmWhite.copy(alpha = 0.86f)
                }
                val iconTint = if (isIndividualTrack) MokDeepNavy else GoldLight
                val iconContainerColor = if (isIndividualTrack) {
                    if (isHighlighted) GoldAccent.copy(alpha = 0.16f) else MokDeepNavy.copy(alpha = 0.06f)
                } else {
                    if (isHighlighted) GoldAccent.copy(alpha = 0.24f) else WarmWhite.copy(alpha = 0.10f)
                }
                val iconBorderColor = if (isIndividualTrack) {
                    GoldAccent.copy(alpha = if (isHighlighted) 0.85f else 0.45f)
                } else {
                    GoldLight.copy(alpha = if (isHighlighted) 0.85f else 0.45f)
                }
                val cardBorderColor = if (isIndividualTrack) {
                    if (isHighlighted) GoldAccent else GoldAccent.copy(alpha = 0.62f)
                } else {
                    if (isHighlighted) GoldLight else GoldAccent.copy(alpha = 0.68f)
                }
                val cardBorderWidth = if (isHighlighted) 2.dp else 1.dp
                val trailingTint = if (isIndividualTrack) {
                    if (isHighlighted) DeepGold else MokDeepNavy.copy(alpha = 0.82f)
                } else {
                    if (isHighlighted) GoldLight else GoldAccent
                }
                val statusTextColor = if (isIndividualTrack) TraditionalJade else GoldLight
                val disabledTextColor = if (isIndividualTrack) StageBurgundy else GoldLight.copy(alpha = 0.88f)
                val statusBadgeBg = if (isIndividualTrack) {
                    GoldAccent.copy(alpha = 0.12f)
                } else {
                    GoldAccent.copy(alpha = 0.18f)
                }
                val statusBadgeBorder = if (isIndividualTrack) {
                    GoldHairline
                } else {
                    GoldAccent.copy(alpha = 0.5f)
                }

                Surface(
                    onClick = {
                        if (trackItem.enabled) {
                            if (isIndividualTrack) {
                                onSelectIndividual()
                            } else {
                                onSelectAcademy()
                            }
                        }
                    },
                    enabled = trackItem.enabled,
                    interactionSource = interactionSource,
                    shape = RoundedCornerShape(18.dp),
                    color = cardBackgroundColor,
                    tonalElevation = if (isHighlighted) 4.dp else 1.dp,
                    shadowElevation = if (isHighlighted) 6.dp else 2.dp,
                    border = BorderStroke(
                        width = cardBorderWidth,
                        color = cardBorderColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 96.dp)
                        .testTag(cardTag)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 96.dp)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (trackItem.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = trackItem.imageUrl,
                                contentDescription = trackItem.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = iconContainerColor,
                                border = BorderStroke(1.dp, iconBorderColor),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Icon(
                                    imageVector = resolveBtmoDisplayIcon(trackItem.iconKey),
                                    contentDescription = trackItem.title,
                                    tint = iconTint,
                                    modifier = Modifier
                                        .padding(11.dp)
                                        .size(24.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MokText(
                                text = trackItem.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = titleColor,
                                fontWeight = FontWeight.Normal
                            )
                            if (trackItem.description.isNotBlank()) {
                                MokText(
                                    text = trackItem.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = descriptionColor
                                )
                            }
                            if (!trackItem.enabled) {
                                MokText(
                                    text = "این مسیر موقتاً غیرفعال است",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = disabledTextColor,
                                    fontWeight = FontWeight.Normal
                                )
                            } else if (isAuthenticated && activeSub != null) {
                                val statusLabel = when (activeSub.status) {
                                    BtmoSubscriptionStatus.ACTIVE ->
                                        "اشتراک فعال (${JalaliCalendar.toPersianDigits(activeSub.daysRemaining.toString())} روز باقی‌مانده)"
                                    BtmoSubscriptionStatus.PENDING_APPROVAL -> "در انتظار تأیید کارشناس"
                                    BtmoSubscriptionStatus.EXPIRED -> "اشتراک منقضی‌شده"
                                    BtmoSubscriptionStatus.DEACTIVATED -> "غیرفعال"
                                    BtmoSubscriptionStatus.NONE -> ""
                                }
                                if (statusLabel.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = statusBadgeBg,
                                        border = BorderStroke(0.8.dp, statusBadgeBorder)
                                    ) {
                                        MokText(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusTextColor,
                                            fontWeight = FontWeight.Normal,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Icon(
                            imageVector = if (isSelected) {
                                Icons.Default.CheckCircle
                            } else {
                                Icons.AutoMirrored.Filled.ArrowForward
                            },
                            contentDescription = null,
                            tint = trailingTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            customSections.forEach { custom ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CreamBg,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btmo_custom_section_${custom.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (custom.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = custom.imageUrl,
                                contentDescription = custom.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Icon(
                                imageVector = resolveBtmoDisplayIcon(custom.iconKey),
                                contentDescription = custom.title,
                                tint = DeepGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            MokText(
                                text = custom.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            if (custom.description.isNotBlank()) {
                                MokText(
                                    text = custom.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown.copy(alpha = 0.82f)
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
internal fun BtmoIndividualPortalSection(
    displayConfig: BtmoDisplayConfig,
    userStatus: BtmoUserStatusBundle,
    isAuthenticated: Boolean,
    isSubmitting: Boolean,
    feedbackBanner: String,
    onBack: () -> Unit,
    onSelectService: (BtmoServiceType) -> Unit,
    onRequestDeleteIndividual: (individualId: String, reason: String) -> Unit
) {
    BackHandler(onBack = onBack)

    val serviceItems = remember(displayConfig) {
        displayConfig.visibleItemsForKind("SERVICE").filter { item ->
            item.trackScope.equals("ALL", ignoreCase = true) ||
                item.trackScope.equals(BtmoTrackType.INDIVIDUAL.wireValue, ignoreCase = true)
        }
    }
    val activeSub = userStatus.individualSubscription

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("btmo_individual_portal_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            OutlinedButton(
                onClick = onBack,
                border = BorderStroke(1.2.dp, DeepGold),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btmo_individual_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "بازگشت به بخش BTMO",
                    tint = DarkBrown
                )
                Spacer(Modifier.width(8.dp))
                MokText(
                    text = "بازگشت به صفحه BTMO",
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btmo_individual_portal_card"),
                borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BetmoAccentBadge(
                        text = "مسیر اختصاصی هنرجویان و متقاضیان BTMO",
                        accentColor = ClassicalNavy
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ClassicalNavy.copy(alpha = 0.12f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = ClassicalNavy,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                text = "درخواست عضویت هنرجو و متقاضی",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "در این بخش می‌توانید درخواست عضویت جدید ثبت کنید، اشتراک ۳۰ روزه خود را با حفظ روزهای باقی‌مانده تمدید نمایید یا درخواست مشاوره تخصصی ارسال کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown.copy(alpha = 0.84f)
                            )
                        }
                    }

                    if (isAuthenticated && activeSub != null) {
                        val subSummary = when (activeSub.status) {
                            BtmoSubscriptionStatus.ACTIVE ->
                                "اشتراک فعال هنرجو و متقاضی (${JalaliCalendar.toPersianDigits(activeSub.daysRemaining.toString())} روز باقی‌مانده)"
                            BtmoSubscriptionStatus.PENDING_APPROVAL -> "وضعیت عضویت فردی: در انتظار تأیید کارشناس BTMO"
                            BtmoSubscriptionStatus.EXPIRED -> "وضعیت عضویت فردی: منقضی‌شده (قابل تمدید ۳۰ روزه)"
                            BtmoSubscriptionStatus.DEACTIVATED -> "وضعیت عضویت فردی: غیرفعال"
                            BtmoSubscriptionStatus.NONE -> ""
                        }
                        if (subSummary.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ParchmentCream,
                                border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = TraditionalJade,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    MokText(
                                        text = subSummary,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btmo_individual_services_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MokText(
                        text = "خدمات اختصاصی هنرجو و متقاضی",
                        style = MaterialTheme.typography.titleSmall,
                        color = ClassicalNavy,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.testTag("btmo_selected_track_label")
                    )

                    serviceItems.forEach { svcItem ->
                        val svcType = when (svcItem.actionKey.trim().uppercase()) {
                            "SERVICE_RENEW" -> BtmoServiceType.RENEW
                            "SERVICE_CONSULT" -> BtmoServiceType.CONSULTATION
                            else -> BtmoServiceType.JOIN
                        }
                        val svcTag = when (svcType) {
                            BtmoServiceType.JOIN -> "btmo_service_join_btn"
                            BtmoServiceType.RENEW -> "btmo_service_renew_btn"
                            BtmoServiceType.CONSULTATION -> "btmo_service_consult_btn"
                        }
                        val hasPending = userStatus.requests.any {
                            it.trackType == BtmoTrackType.INDIVIDUAL &&
                                it.serviceType == svcType &&
                                (it.status == BtmoRequestStatus.NEW || it.status == BtmoRequestStatus.IN_REVIEW)
                        }

                        Surface(
                            onClick = {
                                if (svcItem.enabled && !isSubmitting) {
                                    onSelectService(svcType)
                                }
                            },
                            enabled = svcItem.enabled && !isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            color = WarmWhite,
                            border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag(svcTag)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (svcItem.imageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = svcItem.imageUrl,
                                        contentDescription = svcItem.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Icon(
                                        imageVector = resolveBtmoDisplayIcon(svcItem.iconKey),
                                        contentDescription = svcItem.title,
                                        tint = ClassicalNavy,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    MokText(
                                        text = svcItem.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                    if (svcItem.description.isNotBlank()) {
                                        MokText(
                                            text = svcItem.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DarkBrown.copy(alpha = 0.78f)
                                        )
                                    }
                                    if (!svcItem.enabled) {
                                        MokText(
                                            text = "غیرفعال توسط مدیریت",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StageBurgundy
                                        )
                                    } else if (hasPending && svcType != BtmoServiceType.CONSULTATION) {
                                        MokText(
                                            text = "یک درخواست در انتظار بررسی کارشناس ثبت شده است",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepGold,
                                            fontWeight = FontWeight.Normal
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = DeepGold
                                )
                            }
                        }
                    }
                }
            }
        }

        if (feedbackBanner.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.2.dp, ClassicalNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btmo_feedback_banner")
                ) {
                    MokText(
                        text = feedbackBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (isAuthenticated) {
            item {
                BtmoMyStatusCard(
                    userStatus = userStatus,
                    onRequestDeleteIndividual = onRequestDeleteIndividual
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
internal fun BtmoMyStatusCard(
    userStatus: BtmoUserStatusBundle,
    onRequestDeleteIndividual: (individualId: String, reason: String) -> Unit
) {
    val hasAny = userStatus.academySubscription != null ||
        userStatus.individualSubscription != null ||
        userStatus.individualProfile != null ||
        userStatus.requests.isNotEmpty()
    if (!hasAny) return

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deleteReason by remember { mutableStateOf("") }

    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("btmo_my_status_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BetmoAccentBadge(text = "وضعیت عضویت و درخواست‌های من در BTMO", accentColor = TraditionalJade)
            MokText(
                text = "گزارش اشتراک‌های ۳۰ روزه و سوابق شما",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )

            userStatus.academySubscription?.let { sub ->
                BtmoUserSubscriptionRow(
                    titlePrefix = "مسیر آموزشگاه و مرکز آموزشی",
                    sub = sub,
                    tag = "btmo_my_academy_sub_card"
                )
            }
            userStatus.individualSubscription?.let { sub ->
                BtmoUserSubscriptionRow(
                    titlePrefix = "مسیر هنرجو و متقاضی",
                    sub = sub,
                    tag = "btmo_my_individual_sub_card"
                )
            }

            userStatus.individualProfile?.let { profile ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ParchmentCream,
                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MokText(
                            text = "پروفایل عضو فردی: ${profile.resolvedName} (${profile.roleTitle})",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        if (profile.instrumentOrField.isNotBlank() || profile.city.isNotBlank()) {
                            MokText(
                                text = listOfNotNull(
                                    profile.instrumentOrField.takeIf { it.isNotBlank() }?.let { "رشته/ساز: $it" },
                                    profile.city.takeIf { it.isNotBlank() }?.let { "شهر: $it" }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown.copy(alpha = 0.8f)
                            )
                        }
                        if (profile.deleteRequested) {
                            MokText(
                                text = "درخواست حذف عضویت شما ثبت شده و در انتظار بررسی مدیریت است.",
                                style = MaterialTheme.typography.labelSmall,
                                color = StageBurgundy,
                                fontWeight = FontWeight.Normal
                            )
                        } else {
                            OutlinedButton(
                                onClick = { showDeleteConfirm = true },
                                border = BorderStroke(1.dp, StageBurgundy.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btmo_request_ind_delete_btn")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = StageBurgundy)
                                Spacer(Modifier.width(6.dp))
                                MokText("درخواست حذف عضویت فردی", color = StageBurgundy)
                            }
                        }
                    }
                }
            }

            if (userStatus.requests.isNotEmpty()) {
                HorizontalDivider(color = DeepGold.copy(alpha = 0.25f))
                MokText(
                    text = "آخرین درخواست‌های ثبت‌شده شما (${JalaliCalendar.toPersianDigits(userStatus.requests.size.toString())})",
                    style = MaterialTheme.typography.titleSmall,
                    color = ClassicalNavy,
                    fontWeight = FontWeight.Normal
                )
                userStatus.requests.take(6).forEach { req ->
                    BtmoUserRequestRow(req)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { MokText("درخواست حذف عضویت فردی", fontWeight = FontWeight.Normal) },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText(
                        text = "درخواست شما برای بررسی به مدیریت BTMO ارسال می‌شود و سوابق اشتراک قبلی حفظ می‌گردد.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = deleteReason,
                        onValueChange = { deleteReason = it },
                        label = { MokText("علت درخواست حذف (اختیاری)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val indId = userStatus.individualProfile?.id.orEmpty()
                        onRequestDeleteIndividual(indId, deleteReason.trim())
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StageBurgundy, contentColor = WarmWhite),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    MokText("ارسال درخواست حذف")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    MokText("انصراف")
                }
            }
        )
    }
}

@Composable
private fun BtmoUserSubscriptionRow(
    titlePrefix: String,
    sub: BtmoSubscriptionRecord,
    tag: String
) {
    val statusColor = when (sub.status) {
        BtmoSubscriptionStatus.ACTIVE -> TraditionalJade
        BtmoSubscriptionStatus.PENDING_APPROVAL -> ClassicalNavy
        BtmoSubscriptionStatus.EXPIRED, BtmoSubscriptionStatus.DEACTIVATED -> StageBurgundy
        BtmoSubscriptionStatus.NONE -> DarkBrown
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = "$titlePrefix — ${sub.entityTitle.ifBlank { "عضویت BTMO" }}",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
                MokText(
                    text = sub.status.titleFa,
                    style = MaterialTheme.typography.labelMedium,
                    color = statusColor,
                    fontWeight = FontWeight.Normal
                )
            }
            if (sub.startAtMs > 0L && sub.endAtMs > 0L) {
                val startStr = JalaliCalendar.formatEpochJalaliDate(sub.startAtMs)
                val endStr = JalaliCalendar.formatEpochJalaliDate(sub.endAtMs)
                MokText(
                    text = "شروع: $startStr  •  پایان: $endStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown.copy(alpha = 0.85f)
                )
            }
            if (sub.status == BtmoSubscriptionStatus.ACTIVE) {
                MokText(
                    text = "اعتبار باقی‌مانده: ${JalaliCalendar.toPersianDigits(sub.daysRemaining.toString())} روز",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (sub.isExpiringSoon) StageBurgundy else TraditionalJade,
                    fontWeight = FontWeight.Normal
                )
                if (sub.isExpiringSoon) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = StageBurgundy, modifier = Modifier.size(16.dp))
                        MokText(
                            text = "نزدیک به انقضا! با تمدید پیش از پایان، روزهای باقی‌مانده شما حفظ می‌شود.",
                            style = MaterialTheme.typography.labelSmall,
                            color = StageBurgundy
                        )
                    }
                }
            } else if (sub.status == BtmoSubscriptionStatus.DEACTIVATED && sub.deactivationReason.isNotBlank()) {
                MokText(
                    text = "دلیل غیرفعال‌سازی: ${sub.deactivationReason}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StageBurgundy
                )
            }
        }
    }
}

@Composable
private fun BtmoUserRequestRow(req: BtmoNetworkRequest) {
    val badgeColor = when (req.status) {
        BtmoRequestStatus.APPROVED -> TraditionalJade
        BtmoRequestStatus.REJECTED -> StageBurgundy
        BtmoRequestStatus.IN_REVIEW -> DeepGold
        BtmoRequestStatus.NEW -> ClassicalNavy
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ParchmentCream,
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("btmo_my_request_${req.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = req.categoryLabelFa,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
                MokText(
                    text = req.status.titleFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    fontWeight = FontWeight.Normal
                )
            }
            if (req.createdAtMs > 0L) {
                MokText(
                    text = "تاریخ ثبت: ${JalaliCalendar.formatEpochJalaliDate(req.createdAtMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkBrown.copy(alpha = 0.72f)
                )
            }
            if (req.adminNote.isNotBlank()) {
                MokText(
                    text = "پاسخ کارشناس: ${req.adminNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = badgeColor
                )
            }
        }
    }
}

@Composable
internal fun JoinBtmoIndividualDialog(
    initialFirstName: String,
    initialLastName: String,
    initialPhone: String,
    isAuthenticated: Boolean,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        firstName: String,
        lastName: String,
        phone: String,
        instrumentOrField: String,
        city: String,
        details: String
    ) -> Unit
) {
    var firstName by remember(initialFirstName) { mutableStateOf(initialFirstName) }
    var lastName by remember(initialLastName) { mutableStateOf(initialLastName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var instrumentOrField by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("کرمانشاه") }
    var details by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            com.example.ui.components.MokSafeDialogInsetsFrame(
                scrimAlpha = 0.50f,
                onDismissRequest = onDismiss
            ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, DeepGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp)
                    .widthIn(max = 560.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MokText(
                        text = "درخواست عضویت هنرجو و متقاضی",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "مسیر مستقل ویژه هنرجویان، کارآموزان، نوازندگان و سایر افرادی که به‌صورت فردی قصد عضویت در BTMO را دارند. اشتراک ۳۰ روزه پس از تأیید کارشناس فعال می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.85f)
                    )
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it; errorMsg = null },
                        label = { MokText("نام *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_ind_first_name_input")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it; errorMsg = null },
                        label = { MokText("نام خانوادگی *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_ind_last_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; errorMsg = null },
                        label = { MokText("شماره تماس *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_ind_phone_input")
                    )
                    OutlinedTextField(
                        value = instrumentOrField,
                        onValueChange = { instrumentOrField = it; errorMsg = null },
                        label = { MokText("ساز تخصصی یا رشته آموزشی موردنظر") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_ind_field_input")
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { MokText("شهر") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_ind_city_input")
                    )
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { MokText("توضیحات و سوابق (اختیاری)") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_ind_details_input")
                    )
                    if (!isAuthenticated) {
                        MokText(
                            text = "برای ارسال نهایی درخواست، پس از تأیید به صفحه ورود هدایت می‌شوید.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ClassicalNavy
                        )
                    }
                    if (errorMsg != null) {
                        MokText(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            MokText("انصراف", color = TextPrimary)
                        }
                        Button(
                            onClick = {
                                when {
                                    firstName.trim().length < 2 -> errorMsg = "نام معتبر وارد کنید."
                                    lastName.trim().length < 2 -> errorMsg = "نام خانوادگی معتبر وارد کنید."
                                    phone.trim().length < 7 -> errorMsg = "شماره تماس معتبر وارد کنید."
                                    else -> onSubmit(
                                        firstName.trim(),
                                        lastName.trim(),
                                        phone.trim(),
                                        instrumentOrField.trim(),
                                        city.trim(),
                                        details.trim()
                                    )
                                }
                            },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(containerColor = ClassicalNavy, contentColor = GoldLight),
                            modifier = Modifier
                                .weight(1.4f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btmo_ind_submit_btn")
                        ) {
                            MokText(if (isAuthenticated) "ثبت درخواست عضویت" else "ورود و ثبت درخواست", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
    }
        }
    }
}

@Composable
internal fun BtmoRenewalDialog(
    trackType: BtmoTrackType,
    currentSubscription: BtmoSubscriptionRecord?,
    initialName: String,
    initialPhone: String,
    centers: List<BtmoCenterItem>,
    isAuthenticated: Boolean,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        centerId: String,
        centerName: String,
        applicantName: String,
        phone: String,
        details: String
    ) -> Unit
) {
    var selectedCenterName by remember {
        mutableStateOf(
            currentSubscription?.entityTitle?.takeIf { trackType == BtmoTrackType.ACADEMY && it.isNotBlank() }
                ?: centers.firstOrNull()?.name.orEmpty()
        )
    }
    var applicantName by remember(initialName) { mutableStateOf(initialName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var details by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            com.example.ui.components.MokSafeDialogInsetsFrame(
                scrimAlpha = 0.50f,
                onDismissRequest = onDismiss,
                outerHorizontalPadding = 16.dp,
                outerVerticalPadding = 12.dp
            ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, DeepGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MokText(
                        text = "تمدید عضویت (${trackType.titleFa})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ParchmentCream,
                        border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = TraditionalJade, modifier = Modifier.size(18.dp))
                                MokText(
                                    text = "قانون محاسبه هوشمند تمدید ۳۰ روزه",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TraditionalJade,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            val explain = if (currentSubscription != null &&
                                currentSubscription.status == BtmoSubscriptionStatus.ACTIVE &&
                                currentSubscription.daysRemaining > 0
                            ) {
                                "اشتراک فعلی شما ${JalaliCalendar.toPersianDigits(currentSubscription.daysRemaining.toString())} روز اعتبار باقی‌مانده دارد. پس از تأیید کارشناس، ۳۰ روز جدید دقیقاً به انتهای اعتبار فعلی شما اضافه می‌شود (مجموع ${JalaliCalendar.toPersianDigits((currentSubscription.daysRemaining + 30).toString())} روز) و هیچ روزی از بین نمی‌رود."
                            } else {
                                "در صورت نداشتن اعتبار باقی‌مانده یا انقضای اشتراک، ۳۰ روز کامل از لحظه تأیید کارشناس برای شما فعال خواهد شد."
                            }
                            MokText(
                                text = explain,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }

                    if (trackType == BtmoTrackType.ACADEMY) {
                        OutlinedTextField(
                            value = selectedCenterName,
                            onValueChange = { selectedCenterName = it; errorMsg = null },
                            label = { MokText("نام آموزشگاه یا مرکز آموزشی") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btmo_renew_center_input")
                        )
                    }
                    OutlinedTextField(
                        value = applicantName,
                        onValueChange = { applicantName = it; errorMsg = null },
                        label = { MokText("نام و نام خانوادگی متقاضی") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_renew_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; errorMsg = null },
                        label = { MokText("شماره تماس *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_renew_phone_input")
                    )
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { MokText("توضیحات تکمیلی (اختیاری)") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_renew_details_input")
                    )
                    if (errorMsg != null) {
                        MokText(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            MokText("انصراف", color = TextPrimary)
                        }
                        Button(
                            onClick = {
                                if (phone.trim().length < 7) {
                                    errorMsg = "شماره تماس معتبر وارد کنید."
                                } else if (trackType == BtmoTrackType.ACADEMY && selectedCenterName.trim().length < 2) {
                                    errorMsg = "نام آموزشگاه یا مرکز را وارد کنید."
                                } else {
                                    val matchedId = centers.firstOrNull { it.name == selectedCenterName.trim() }?.id.orEmpty()
                                    onSubmit(
                                        matchedId,
                                        selectedCenterName.trim(),
                                        applicantName.trim(),
                                        phone.trim(),
                                        details.trim()
                                    )
                                }
                            },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                            modifier = Modifier
                                .weight(1.4f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btmo_renew_submit_btn")
                        ) {
                            MokText(if (isAuthenticated) "ثبت درخواست تمدید" else "ورود و تمدید", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
    }
        }
    }
}

@Composable
internal fun BtmoConsultationDialog(
    trackType: BtmoTrackType,
    initialFirstName: String,
    initialLastName: String,
    initialPhone: String,
    isAuthenticated: Boolean,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (firstName: String, lastName: String, phone: String) -> Unit
) {
    var firstName by remember(initialFirstName) { mutableStateOf(initialFirstName) }
    var lastName by remember(initialLastName) { mutableStateOf(initialLastName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            com.example.ui.components.MokSafeDialogInsetsFrame(
                scrimAlpha = 0.50f,
                onDismissRequest = onDismiss,
                outerHorizontalPadding = 16.dp,
                outerVerticalPadding = 12.dp
            ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, ClassicalNavy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MokText(
                        text = "درخواست مشاوره (${trackType.titleFa})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "نیازی به اشتراک فعال نیست. فقط نام، نام خانوادگی و شماره تماس خود را ثبت کنید تا کارشناسان BTMO با شما تماس بگیرند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.84f)
                    )
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it; errorMsg = null },
                        label = { MokText("نام *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_consult_first_name_input")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it; errorMsg = null },
                        label = { MokText("نام خانوادگی *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_consult_last_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; errorMsg = null },
                        label = { MokText("شماره تماس *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btmo_consult_phone_input")
                    )
                    if (errorMsg != null) {
                        MokText(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            MokText("انصراف", color = TextPrimary)
                        }
                        Button(
                            onClick = {
                                when {
                                    firstName.trim().length < 2 -> errorMsg = "نام معتبر وارد کنید."
                                    lastName.trim().length < 2 -> errorMsg = "نام خانوادگی معتبر وارد کنید."
                                    phone.trim().length < 7 -> errorMsg = "شماره تماس معتبر وارد کنید."
                                    else -> onSubmit(firstName.trim(), lastName.trim(), phone.trim())
                                }
                            },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(containerColor = ClassicalNavy, contentColor = GoldLight),
                            modifier = Modifier
                                .weight(1.4f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btmo_consult_submit_btn")
                        ) {
                            MokText(if (isAuthenticated) "ثبت درخواست مشاوره" else "ورود و ارسال مشاوره", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
    }
        }
    }
}
