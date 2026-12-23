package com.example.ui.components.socialspace

import com.example.ui.cms.MokText

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.BtmoGateMembershipStatus
import com.example.data.model.BtmoMembershipGateState
import com.example.data.model.SocialSpaceOverview
import com.example.data.model.SocialSpaceStaffSummary
import com.example.ui.screens.ProfileAvatarImage

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SocialSpaceHeader(
    overview: SocialSpaceOverview,
    isAuthenticated: Boolean,
    isMutating: Boolean,
    onlineCount: Int,
    @DrawableRes fallbackBackdropRes: Int,
    palette: SocialSpacePalette,
    onPrimaryMembershipClick: () -> Unit,
    onLeaveClick: () -> Unit,
    onEditInfoClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onShareClick: () -> Unit,
    onOpenFullChatClick: () -> Unit,
    onOpenRulesClick: () -> Unit,
    onOpenSupportClick: () -> Unit,
    onStaffClick: (SocialSpaceStaffSummary) -> Unit,
    btmoMembershipGate: BtmoMembershipGateState? = null,
    isAdminSession: Boolean = false,
    onOpenBtmoMembership: () -> Unit = {},
    onRefreshBtmoGate: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var descriptionExpanded by remember(overview.spaceKey) { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    val statusColor = activityStatusColor(overview.activityStatus, palette)
    val memStatus = overview.myMembership.status.uppercase()
    val isPending = memStatus == "PENDING" || memStatus == "UNDER_REVIEW"
    val isBlocked = overview.myMembership.isBlocked || memStatus == "BLOCKED"
    val isActiveMember = overview.myMembership.isActive && !isBlocked
    val canResubmit = (memStatus == "REVOKED" || memStatus == "REJECTED" || memStatus == "EXPIRED") &&
        (overview.myMembership.allowResubmit || memStatus == "EXPIRED")
    val normType = overview.sectionType.uppercase()
    val isBtmoGatedSpace = normType == "CLUB" || normType == "HOUSE"
    val isBtmoApproved = btmoMembershipGate?.canApplyForPerformance == true
    val isBtmoLocked = isBtmoGatedSpace && !isAdminSession && !isBtmoApproved

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("social_space_header"),
        shape = RoundedCornerShape(22.dp),
        color = palette.cardBackground,
        border = BorderStroke(1.dp, palette.cardBorder),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cover banner with overlapping logo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                Image(
                    painter = painterResource(id = fallbackBackdropRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                val bannerUrl = overview.bannerUrl.ifBlank { overview.logoUrl }
                if (bannerUrl.isNotBlank()) {
                    AsyncImage(
                        model = bannerUrl,
                        contentDescription = "تصویر بنر ${overview.name}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.22f),
                                    Color.Black.copy(alpha = 0.68f)
                                )
                            )
                        )
                )

                // Top-start category chip & top-end 3-dot overflow menu
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.48f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        MokText(
                            text = overview.categoryLabelFa,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Box {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.45f)
                        ) {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.testTag("social_space_more_menu_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "منوی اقدامات بیشتر",
                                    tint = Color.White
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            if (overview.permissions.canManageInfo) {
                                DropdownMenuItem(
                                    text = { MokText("ویرایش اطلاعات مجموعه") },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onEditInfoClick()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { MokText("به‌روزرسانی اطلاعات") },
                                leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onRefreshClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { MokText("اشتراک‌گذاری مشخصات") },
                                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onShareClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { MokText("باز کردن گفتگو تمام‌صفحه") },
                                leadingIcon = { Icon(Icons.Default.Forum, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenFullChatClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { MokText("قوانین مجموعه") },
                                leadingIcon = { Icon(Icons.Default.Gavel, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenRulesClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { MokText("تماس و پشتیبانی") },
                                leadingIcon = { Icon(Icons.Default.SupportAgent, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenSupportClick()
                                }
                            )
                            if (isActiveMember || isPending) {
                                DropdownMenuItem(
                                    text = { MokText(if (isPending) "لغو درخواست عضویت" else "خروج از مجموعه", color = palette.danger) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = palette.danger) },
                                    onClick = {
                                        menuExpanded = false
                                        onLeaveClick()
                                    }
                                )
                            }
                        }
                    }
                }

                // Bottom row inside banner: circular logo + name + activity status
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(palette.cardBackground)
                            .border(2.5.dp, Color.White.copy(alpha = 0.92f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (overview.logoUrl.isNotBlank()) {
                            ProfileAvatarImage(
                                avatarUrl = overview.logoUrl,
                                modifier = Modifier.fillMaxSize(),
                                applyDefaultTag = false
                            )
                        } else {
                            Image(
                                painter = painterResource(id = fallbackBackdropRes),
                                contentDescription = "لوگوی ${overview.name}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MokText(
                            text = overview.name.ifBlank { "مجموعه اجتماعی" },
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Normal,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("social_space_name")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = statusColor.copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.7f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(statusColor)
                                    )
                                    MokText(
                                        text = overview.activityStatusLabelFa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                            if (overview.subtitle.isNotBlank()) {
                                MokText(
                                    text = overview.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Body: description, stats, membership CTA, managers strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (overview.description.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { descriptionExpanded = !descriptionExpanded }
                    ) {
                        MokText(
                            text = overview.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            maxLines = if (descriptionExpanded) 20 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (overview.description.length > 110) {
                            MokText(
                                text = if (descriptionExpanded) "نمایش کمتر" else "مشاهده بیشتر...",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.activeBlue,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                // Stats & dynamic membership action
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeaderStatChip(
                        icon = Icons.Default.Group,
                        label = "${formatPersianNumber(overview.memberCount)} عضو",
                        palette = palette,
                        highlighted = true
                    )
                    if (onlineCount > 0) {
                        HeaderStatChip(
                            icon = null,
                            dotColor = palette.success,
                            label = "${formatPersianNumber(onlineCount)} آنلاین",
                            palette = palette
                        )
                    }
                    HeaderStatChip(
                        icon = Icons.Default.Campaign,
                        label = "${formatPersianNumber(overview.announcementsCount)} اطلاعیه",
                        palette = palette
                    )
                    if (overview.permissions.role.rank > 0) {
                        val (bg, fg) = roleBadgeColors(overview.permissions.role, palette)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = bg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(14.dp)
                                )
                                MokText(
                                    text = "نقش شما: ${overview.permissions.roleLabelFa}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fg,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                // Primary Membership CTA (or locked BTMO card for Clubs & Music Houses)
                if (isBtmoLocked) {
                    val gateStatus = btmoMembershipGate?.status ?: BtmoGateMembershipStatus.NOT_REGISTERED
                    val isHouse = normType == "HOUSE"
                    val baseLockedText = if (isHouse) {
                        "برای پیوستن به ${overview.name}، ابتدا باید در BTMO عضو شوید."
                    } else {
                        "برای پیوستن به این کلوب، ابتدا باید در BTMO عضو شوید."
                    }
                    val lockedDetailText = when {
                        btmoMembershipGate?.isLoading == true -> "در حال بررسی وضعیت عضویت شما در BTMO..."
                        gateStatus == BtmoGateMembershipStatus.PENDING ->
                            "درخواست عضویت شما در BTMO ثبت شده و در انتظار بررسی کارشناس است."
                        gateStatus == BtmoGateMembershipStatus.REJECTED -> {
                            val r = btmoMembershipGate?.rejectionReason.orEmpty()
                            if (r.isNotBlank()) "درخواست عضویت شما در BTMO تأیید نشده است. دلیل: $r"
                            else "درخواست عضویت شما در BTMO تأیید نشده است."
                        }
                        gateStatus == BtmoGateMembershipStatus.SUSPENDED ->
                            btmoMembershipGate?.deactivationReason.orEmpty().ifBlank {
                                "عضویت BTMO شما در حال حاضر تعلیق یا منقضی شده است."
                            }
                        else -> baseLockedText
                    }
                    val lockedBtnLabel = when (gateStatus) {
                        BtmoGateMembershipStatus.PENDING -> "پیگیری در BTMO"
                        BtmoGateMembershipStatus.REJECTED -> "اصلاح در BTMO"
                        BtmoGateMembershipStatus.SUSPENDED -> "بررسی در BTMO"
                        else -> "ورود به BTMO"
                    }
                    val lockedAccent = when (gateStatus) {
                        BtmoGateMembershipStatus.PENDING -> palette.warning
                        BtmoGateMembershipStatus.REJECTED, BtmoGateMembershipStatus.SUSPENDED -> palette.danger
                        else -> palette.activeBlue
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("social_space_btmo_locked_card"),
                        shape = RoundedCornerShape(16.dp),
                        color = palette.cardBackground,
                        border = BorderStroke(1.dp, lockedAccent.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "قفل عضویت BTMO",
                                    tint = lockedAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                MokText(
                                    text = "ورود و عضویت (قفل‌شده)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            MokText(
                                text = lockedDetailText,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onOpenBtmoMembership,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("social_space_btmo_membership_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = lockedAccent,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    MokText(lockedBtnLabel, fontWeight = FontWeight.Normal)
                                }
                                OutlinedButton(
                                    onClick = onRefreshBtmoGate,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("social_space_btmo_refresh_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, palette.cardBorder),
                                    contentPadding = PaddingValues(horizontal = 12.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "بررسی مجدد وضعیت BTMO",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val btnModifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("social_space_membership_btn")
                    when {
                        !isAuthenticated -> {
                            Button(
                                onClick = onPrimaryMembershipClick,
                                modifier = btnModifier,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.activeBlue,
                                    contentColor = palette.onActiveBlue
                                )
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                MokText("ورود برای عضویت", fontWeight = FontWeight.Normal)
                            }
                        }
                        isBlocked -> {
                            OutlinedButton(
                                onClick = {},
                                enabled = false,
                                modifier = btnModifier,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.5f))
                            ) {
                                Icon(Icons.Default.Block, contentDescription = null, tint = palette.danger, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                MokText("مسدودشده", color = palette.danger, fontWeight = FontWeight.Normal)
                            }
                        }
                        isActiveMember -> {
                            OutlinedButton(
                                onClick = onLeaveClick,
                                enabled = !isMutating,
                                modifier = btnModifier,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.danger)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                MokText("خروج از مجموعه", fontWeight = FontWeight.Normal)
                            }
                        }
                        isPending -> {
                            OutlinedButton(
                                onClick = onLeaveClick,
                                enabled = !isMutating,
                                modifier = btnModifier,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.warning)
                            ) {
                                Icon(Icons.Default.HourglassTop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                MokText("در انتظار تأیید", fontWeight = FontWeight.Normal)
                            }
                        }
                        canResubmit -> {
                            Button(
                                onClick = onPrimaryMembershipClick,
                                enabled = !isMutating,
                                modifier = btnModifier,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.activeBlue,
                                    contentColor = palette.onActiveBlue
                                )
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                MokText("درخواست مجدد", fontWeight = FontWeight.Normal)
                            }
                        }
                        overview.permissions.role.rank >= 40 -> {
                            Surface(
                                modifier = btnModifier,
                                shape = RoundedCornerShape(14.dp),
                                color = palette.activeBlueContainer
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = palette.activeBlue, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    MokText(
                                        text = overview.permissions.roleLabelFa,
                                        color = palette.activeBlue,
                                        fontWeight = FontWeight.Normal,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                        else -> {
                            Button(
                                onClick = onPrimaryMembershipClick,
                                enabled = !isMutating,
                                modifier = btnModifier,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.activeBlue,
                                    contentColor = palette.onActiveBlue
                                )
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                MokText("عضویت در مجموعه", fontWeight = FontWeight.Normal)
                            }
                        }
                    }

                    if (overview.permissions.canManageInfo) {
                        OutlinedButton(
                            onClick = onEditInfoClick,
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.activeBlue.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش اطلاعات مجموعه", tint = palette.activeBlue, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                }

                // Managers & Responsible Staff strip
                if (overview.managers.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MokText(
                            text = "مدیران و مسئولان مجموعه",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textMuted,
                            fontWeight = FontWeight.Normal
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(overview.managers, key = { "${it.role}_${it.displayName}_${it.publicUsername}_${it.actorId}" }) { staff ->
                                val (badgeBg, badgeFg) = roleBadgeColors(staff.role, palette)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.subtleSurface,
                                    border = BorderStroke(1.dp, palette.cardBorder),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onStaffClick(staff) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(badgeBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (staff.avatarUrl.isNotBlank()) {
                                                ProfileAvatarImage(
                                                    avatarUrl = staff.avatarUrl,
                                                    modifier = Modifier.fillMaxSize(),
                                                    applyDefaultTag = false
                                                )
                                            } else {
                                                MokText(
                                                    text = staff.displayName.take(1).ifBlank { "م" },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = badgeFg,
                                                    fontWeight = FontWeight.Normal
                                                )
                                            }
                                        }
                                        Column {
                                            MokText(
                                                text = staff.displayName.ifBlank { "مدیر" },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.textPrimary,
                                                fontWeight = FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            MokText(
                                                text = staff.customTitle.ifBlank { staff.roleLabelFa },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = badgeFg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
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
    }
}

@Composable
private fun HeaderStatChip(
    label: String,
    palette: SocialSpacePalette,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    dotColor: Color? = null,
    highlighted: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (highlighted) palette.activeBlueContainer else palette.subtleSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlighted) palette.activeBlue else palette.textSecondary,
                    modifier = Modifier.size(14.dp)
                )
            } else if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            MokText(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) palette.activeBlue else palette.textPrimary,
                fontWeight = FontWeight.Normal
            )
        }
    }
}
