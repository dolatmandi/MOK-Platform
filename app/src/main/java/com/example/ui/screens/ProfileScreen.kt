package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import android.net.Uri
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.LinearProgressIndicator
import com.example.ui.components.ProfileAvatarFullscreenViewerDialog
import com.example.ui.components.PublicUsernameEditDialog
import com.example.ui.components.TelegramAvatarActionSheetDialog
import com.example.data.model.ActiveAccountMode
import com.example.data.model.AngelsColorGroup
import com.example.data.model.AngelsStatus
import com.example.data.model.ContactSettings
import com.example.data.model.GenreClub
import com.example.data.model.InstrumentHouse
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.OrganizationMembershipStatus
import com.example.data.model.PortalAuthSession
import com.example.data.model.ProfilePhotoUploadState
import com.example.data.model.SmartMembershipSubmission
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.data.model.UserPosition
import com.example.data.model.UserRequest
import com.example.data.model.UserRequestStatus
import com.example.data.model.UserRole
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.ProfileUnifiedMembershipCard
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.IdentityValidators
import java.io.ByteArrayOutputStream

data class FullProfileUpdatePayload(
    val firstName: String,
    val lastName: String,
    val phone: String,
    val position: UserPosition,
    val organizationId: String,
    val role: UserRole,
    val angelsStatus: AngelsStatus,
    val ageGroup: String,
    val primaryInstrument: String,
    val goalSummary: String,
    val avatarUrl: String? = null,
    val city: String = "",
    val specialty: String = "",
    val bio: String = ""
)

private fun normalizeProfileDigits(raw: String): String {
    val sb = StringBuilder(raw.length)
    for (ch in raw.trim()) {
        when (ch) {
            in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
            in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    portalSession: PortalAuthSession,
    organizations: List<OrganizationItem>,
    contactSettings: ContactSettings,
    reduceMotion: Boolean,
    unreadNotificationsCount: Int,
    onToggleReduceMotion: (Boolean) -> Unit,
    onUpdateProfile: (
        firstName: String,
        lastName: String,
        ageGroup: String,
        primaryInstrument: String,
        goalSummary: String
    ) -> Unit,
    onOpenAuth: (registerMode: Boolean) -> Unit,
    onSignOut: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenTickets: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenContact: () -> Unit,
    requests: List<UserRequest> = emptyList(),
    joinedClubIds: Set<String> = emptySet(),
    clubs: List<GenreClub> = emptyList(),
    houses: List<InstrumentHouse> = emptyList(),
    selectedHouseId: String? = null,
    orgMemberships: List<OrganizationMembershipItem> = emptyList(),
    spaceMemberships: List<SpaceSubscriptionMember> = emptyList(),
    onUpdateProfileWithMeta: ((
        firstName: String,
        lastName: String,
        ageGroup: String,
        primaryInstrument: String,
        goalSummary: String,
        profileMeta: Map<String, String>
    ) -> Unit)? = null,
    onUpdateFullProfile: ((FullProfileUpdatePayload, onDone: (Boolean) -> Unit) -> Unit)? = null,
    onOpenStudentOnboarding: () -> Unit = {},
    smartMembershipProfile: SmartMembershipSubmission? = null,
    onOpenSmartMembership: ((showResults: Boolean) -> Unit)? = null,
    onUploadAvatarBytes: ((fileName: String, bytes: ByteArray, mimeType: String, fallbackDataUri: String, onUploaded: (String) -> Unit) -> Unit)? = null,
    profilePhotoUploadState: ProfilePhotoUploadState = ProfilePhotoUploadState.Idle,
    onSetSingleAvatarUri: ((Uri) -> Unit)? = null,
    onDeleteSingleAvatar: (() -> Unit)? = null,
    onUpdatePublicUsername: ((newUsername: String, onDone: (Boolean, String?) -> Unit) -> Unit)? = null,
    onShowFeedbackMessage: ((String) -> Unit)? = null,
    onRetryProfilePhotoUpload: (() -> Unit)? = null,
    onDismissProfilePhotoError: (() -> Unit)? = null,
    onOpenAboutUs: () -> Unit = {},
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    isUnifiedMembershipLoading: Boolean = false,
    onRefreshUnifiedMemberships: () -> Unit = {},
    onSubmitUnifiedMembershipRequest: (entitlementKey: String, note: String) -> Unit = { _, _ -> },
    activeAccountMode: ActiveAccountMode = if (portalSession.authenticated) ActiveAccountMode.MAIN else ActiveAccountMode.GUEST,
    hasSavedMainAccount: Boolean = portalSession.authenticated,
    isAccountSwitching: Boolean = false,
    accountSwitchError: String? = null,
    onSwitchAccountMode: ((ActiveAccountMode) -> Unit)? = null,
    onClearAccountSwitchError: (() -> Unit)? = null
) {
    val activeOrgName = remember(portalSession.organizationId, organizations) {
        organizations.firstOrNull { it.id == portalSession.organizationId }?.name
            ?: if (portalSession.organizationId.isNotBlank()) portalSession.organizationId else "ثبت‌نشده"
    }

    var showEditDialog by remember { mutableStateOf(false) }
    var showAvatarOptionsDialog by remember { mutableStateOf(false) }
    var showAvatarFullscreenDialog by remember { mutableStateOf(false) }
    var showUsernameEditDialog by remember { mutableStateOf(false) }
    var showAccountSwitcherDialog by remember { mutableStateOf(false) }

    val singleAvatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSetSingleAvatarUri?.invoke(uri)
        }
    }

    val joinedClubNames = remember(joinedClubIds, clubs) {
        clubs.filter { it.id in joinedClubIds }.map { it.name.ifBlank { it.genreName } }
    }
    val selectedHouseName = remember(selectedHouseId, houses) {
        houses.firstOrNull { it.id == selectedHouseId }?.name
    }
    val approvedMembershipRequests = remember(requests, orgMemberships) {
        val orgTitles = orgMemberships.map { m ->
            organizations.firstOrNull { it.id == m.organizationId }?.name ?: m.organizationId
        }.toSet()
        requests.filter { req ->
            req.status.equals("APPROVED", ignoreCase = true) &&
                req.requestType.uppercase() in setOf("MEMBERSHIP", "ANGELS", "POSITION_SPECIALIZED", "POSITION_ATLAS", "BAND") &&
                req.targetTitle.isNotBlank() &&
                req.targetTitle !in orgTitles
        }
    }
    val hasExplicitAccountOrg = portalSession.organizationId.isNotBlank() &&
        orgMemberships.none { it.organizationId == portalSession.organizationId }

    val hasAnyMembership = selectedHouseName != null ||
        joinedClubNames.isNotEmpty() ||
        orgMemberships.isNotEmpty() ||
        spaceMemberships.isNotEmpty() ||
        approvedMembershipRequests.isNotEmpty() ||
        hasExplicitAccountOrg

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.ui.theme.mokScreenBackgroundFallback())
                .testTag("profile_screen_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (accountSwitchError != null) {
                item(key = "profile_account_switch_error") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_account_switch_error")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = accountSwitchError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { onClearAccountSwitchError?.invoke() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("بستن", color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                }
            }

            item {
                BetmoSectionHeroCard(
                    accentColor = ClassicalNavy,
                    overlayAction = {
                        IconButton(
                            onClick = {
                                if (!isAccountSwitching) {
                                    onClearAccountSwitchError?.invoke()
                                    showAccountSwitcherDialog = true
                                }
                            },
                            enabled = !isAccountSwitching,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .testTag("profile_switch_account_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = WarmWhite.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.55f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isAccountSwitching) {
                                        CircularProgressIndicator(
                                            color = GoldLight,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.SwapHoriz,
                                            contentDescription = "تغییر حساب",
                                            tint = GoldLight,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(GoldLight.copy(alpha = 0.22f))
                                .then(
                                    if (portalSession.authenticated) Modifier.clickable { showAvatarOptionsDialog = true }
                                    else Modifier
                                )
                                .testTag("profile_avatar_box"),
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileAvatarImage(
                                avatarUrl = portalSession.resolvedAvatarUrl,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (portalSession.authenticated) {
                                Surface(
                                    shape = CircleShape,
                                    color = MokDeepNavy,
                                    border = BorderStroke(1.dp, GoldLight),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.CameraAlt,
                                            contentDescription = "مدیریت تصویر پروفایل",
                                            tint = GoldLight,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 48.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            BetmoAccentBadge(
                                text = if (portalSession.authenticated) portalSession.roleLabel else "حساب مهمان",
                                accentColor = GoldAccent
                            )
                            Text(
                                text = if (portalSession.authenticated) {
                                    portalSession.displayName.ifBlank { portalSession.resolvedPublicUsername.ifBlank { "کاربر MOK" } }
                                } else {
                                    "بازدیدکننده مهمان MOK"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = WarmWhite,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.testTag("profile_display_name")
                            )
                            if (portalSession.authenticated && portalSession.resolvedPublicUsername.isNotBlank()) {
                                Text(
                                    text = portalSession.formattedPublicUsername,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GoldLight,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.testTag("profile_public_username_badge")
                                )
                            }
                            if (portalSession.phone.isNotBlank()) {
                                Text(
                                    text = "شماره موبایل: ${portalSession.phone}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GoldLight.copy(alpha = 0.90f)
                                )
                            }
                        }
                    }
                }
            }

            if (!portalSession.authenticated) {
                item {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_guest_card"),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "ورود یا ثبت‌نام یکپارچه",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            Text(
                                text = "مشاهده بخش‌های عمومی بدون ثبت‌نام آزاد است. برای ذخیره پروفایل، پیگیری درخواست‌ها و امکانات عضویت می‌توانید وارد حساب خود شوید یا ثبت‌نام کنید.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LuxuryGoldButton(
                                    onClick = { onOpenAuth(false) },
                                    darkStyle = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_login_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, tint = GoldLight)
                                    Spacer(Modifier.width(6.dp))
                                    Text("ورود", fontWeight = FontWeight.Normal)
                                }
                                OutlinedButton(
                                    onClick = { onOpenAuth(true) },
                                    border = BorderStroke(1.3.dp, DarkBrown),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkBrown),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("profile_register_btn")
                                ) {
                                    Text("ثبت‌نام", fontWeight = FontWeight.Normal)
                                }
                            }
                        }
                    }
                }
            } else {
                if (!portalSession.resolvedHasProfileCreated || portalSession.profileCompletionPercent < 100) {
                    item {
                        val hasAnyProfile = portalSession.resolvedHasProfileCreated
                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_optional_completion_banner"),
                            shape = RoundedCornerShape(18.dp),
                            borderStroke = BorderStroke(1.2.dp, DeepGold.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (hasAnyProfile) {
                                            "پروفایل اختیاری (${com.example.util.JalaliCalendar.toPersianDigits(portalSession.profileCompletionPercent.toString())}٪ تکمیل‌شده)"
                                        } else {
                                            "تشکیل پروفایل (کاملاً اختیاری)"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                                Text(
                                    text = if (hasAnyProfile) {
                                        "در صورت تمایل می‌توانید سایر فیلدها را به‌صورت تدریجی تکمیل یا ویرایش کنید. در فرم‌های درخواست نیز اطلاعات فعلی پروفایل شما به‌صورت خودکار پر می‌شوند."
                                    } else {
                                        "بدون نیاز به تشکیل پروفایل می‌توانید از امکانات برنامه استفاده کنید. هر زمان مایل بودید، پروفایل خود را به دلخواه و به‌صورت تدریجی ایجاد کنید."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown.copy(alpha = 0.85f)
                                )
                                Button(
                                    onClick = { showEditDialog = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DarkBrown,
                                        contentColor = GoldLight
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("profile_complete_identity_btn")
                                ) {
                                    Text(
                                        text = if (hasAnyProfile) "تکمیل / ویرایش پروفایل" else "ایجاد پروفایل اختیاری",
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_status_summary_card"),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "خلاصه حساب کاربری و مشخصات پروفایل",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { showEditDialog = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("profile_edit_open_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "ویرایش مشخصات کاربری",
                                        tint = DeepGold
                                    )
                                }
                            }
                            ProfileInfoRow(
                                "نام و نام خانوادگی",
                                portalSession.displayName.ifBlank {
                                    "${portalSession.firstName} ${portalSession.lastName}".trim().ifBlank { "ثبت‌نشده" }
                                }
                            )
                            ProfileInfoRow("شماره تماس", portalSession.phone.ifBlank { "ثبت‌نشده" })
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "نام کاربری عمومی",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown.copy(alpha = 0.72f),
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = portalSession.formattedPublicUsername.ifBlank { "تعیین‌نشده" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DeepGold,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.testTag("profile_public_username_value")
                                    )
                                    if (onUpdatePublicUsername != null) {
                                        TextButton(
                                            onClick = { showUsernameEditDialog = true },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("profile_edit_username_btn")
                                        ) {
                                            Icon(Icons.Default.AlternateEmail, contentDescription = null, tint = DeepGold, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(2.dp))
                                            Text("تغییر", color = TextPrimary, fontWeight = FontWeight.Normal)
                                        }
                                    }
                                }
                            }
                            if (portalSession.resolvedCity.isNotBlank()) {
                                ProfileInfoRow("شهر", portalSession.resolvedCity)
                            }
                            if (portalSession.resolvedSpecialty.isNotBlank()) {
                                ProfileInfoRow("تخصص / گرایش", portalSession.resolvedSpecialty)
                            }
                            if (portalSession.primaryInstrument.isNotBlank()) {
                                ProfileInfoRow("ساز تخصصی", portalSession.primaryInstrument)
                            }
                            if (portalSession.resolvedBio.isNotBlank()) {
                                ProfileInfoRow("معرفی / هدف", portalSession.resolvedBio)
                            }
                            if (portalSession.isAdminOrOwner) {
                                ProfileInfoRow("شناسه داخلی سیستم (فقط مدیریت)", portalSession.userId)
                            }
                            ProfileInfoRow("دسته‌بندی عضویت", portalSession.position.titleFa)
                            ProfileInfoRow("سطح کاربری", portalSession.roleLabel)
                            ProfileInfoRow("تشکل فعال", activeOrgName)
                            ProfileInfoRow("وضعیت عضویت", portalSession.angelsStatus.titleFa)
                            if (portalSession.angelsColorGroup != AngelsColorGroup.NONE) {
                                ProfileInfoRow("گروه رنگی", portalSession.angelsColorGroup.titleFa)
                            }
                        }
                    }
                }

                if (portalSession.authenticated && !portalSession.isAdminSession) {
                    item(key = "profile_unified_membership_section") {
                        ProfileUnifiedMembershipCard(
                            overview = unifiedMembershipOverview,
                            isLoading = isUnifiedMembershipLoading,
                            onRefresh = onRefreshUnifiedMemberships,
                            onOpenTickets = onOpenTickets,
                            onRequestEntitlement = onSubmitUnifiedMembershipRequest
                        )
                    }
                }

                if (profilePhotoUploadState is ProfilePhotoUploadState.Uploading || profilePhotoUploadState is ProfilePhotoUploadState.Error) {
                    item {
                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_avatar_upload_status_card"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                when (profilePhotoUploadState) {
                                    is ProfilePhotoUploadState.Uploading -> {
                                        LinearProgressIndicator(
                                            progress = { profilePhotoUploadState.progress.coerceIn(0f, 1f) },
                                            color = DeepGold,
                                            trackColor = GoldHairline,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                        )
                                        Text(
                                            text = profilePhotoUploadState.message,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepGold,
                                            fontWeight = FontWeight.Normal
                                        )
                                    }
                                    is ProfilePhotoUploadState.Error -> {
                                        Text(
                                            text = profilePhotoUploadState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (profilePhotoUploadState.canRetry) {
                                                OutlinedButton(
                                                    onClick = { onRetryProfilePhotoUpload?.invoke() },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("profile_photo_retry_btn")
                                                ) {
                                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("تلاش مجدد", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                            TextButton(
                                                onClick = { onDismissProfilePhotoError?.invoke() },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("بستن", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                    ProfilePhotoUploadState.Idle -> Unit
                                }
                            }
                        }
                    }
                }

                if (!portalSession.isAdminSession) {
                    item {
                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_memberships_card"),
                            shape = RoundedCornerShape(20.dp),
                            cardId = "profile_memberships_card"
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Groups, contentDescription = null, tint = DeepGold)
                                    Text(
                                        text = "عضویت‌ها و گروه‌های فعال",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                                if (selectedHouseName != null) {
                                    ProfileInfoRow("سرای نوازندگان انتخابی", selectedHouseName)
                                }
                                if (joinedClubNames.isNotEmpty()) {
                                    ProfileInfoRow("کلوب‌های عضو", joinedClubNames.joinToString("، "))
                                }
                                if (hasExplicitAccountOrg) {
                                    ProfileInfoRow("تشکل فعال حساب", activeOrgName)
                                }
                                spaceMemberships.forEach { space ->
                                    val statusFa = when (space.effectiveStatus()) {
                                        "ACTIVE" -> "عضویت فعال"
                                        "PENDING_APPROVAL" -> "در انتظار تأیید"
                                        "REJECTED" -> "ردشده"
                                        "REVOKED", "CANCELLED" -> "لغوشده"
                                        else -> space.statusTitleFa()
                                    }
                                    val typeFa = if (space.targetType.equals("HOUSE", ignoreCase = true)) "سرا" else "کلوب"
                                    ProfileInfoRow(
                                        label = "${space.targetTitle} ($typeFa)",
                                        value = statusFa
                                    )
                                }
                                orgMemberships.forEach { membership ->
                                    val orgTitle = organizations.firstOrNull { it.id == membership.organizationId }?.name
                                        ?: membership.organizationId
                                    val statusFa = OrganizationMembershipStatus.labelFa(membership.status)
                                    val codeSuffix = if (membership.status.equals("APPROVED", ignoreCase = true) && membership.oneTimeCode.isNotBlank()) {
                                        " • کد تأیید: ${membership.oneTimeCode}"
                                    } else ""
                                    ProfileInfoRow(
                                        label = orgTitle,
                                        value = if (membership.subUnit.isNotBlank()) "${membership.subUnit} ($statusFa)$codeSuffix" else "$statusFa$codeSuffix"
                                    )
                                }
                                approvedMembershipRequests.forEach { req ->
                                    ProfileInfoRow(
                                        label = req.targetTitle,
                                        value = UserRequestStatus.labelFa(req.status)
                                    )
                                }
                                if (!hasAnyMembership) {
                                    Text(
                                        text = "هنوز عضویتی در سراها، کلوب‌ها یا تشکل‌ها ثبت نشده است.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DarkBrown.copy(alpha = 0.72f),
                                        modifier = Modifier.testTag("profile_memberships_empty")
                                    )
                                }
                            }
                        }
                    }

                    item {
                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_requests_history_card"),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "پیگیری درخواست‌ها و سوابق (${requests.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                if (requests.isEmpty()) {
                                    Text(
                                        text = "هنوز درخواستی از این حساب ثبت نشده است.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DarkBrown.copy(alpha = 0.72f)
                                    )
                                } else {
                                    requests.take(8).forEach { req ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = CreamBg,
                                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = req.targetTitle.ifBlank { req.requestType },
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = TextPrimary,
                                                        fontWeight = FontWeight.Normal,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = UserRequestStatus.labelFa(req.status),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = DeepGold,
                                                        fontWeight = FontWeight.Normal
                                                    )
                                                }
                                                if (req.status.equals("APPROVED", ignoreCase = true) && req.oneTimeCode.isNotBlank()) {
                                                    Text(
                                                        text = "کد ۶ رقمی یک‌بارمصرف: ${req.oneTimeCode}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = TraditionalJade,
                                                        fontWeight = FontWeight.Normal
                                                    )
                                                }
                                                if (req.reviewNotes.isNotBlank()) {
                                                    Text(
                                                        text = "پاسخ مدیریت: ${req.reviewNotes}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = TraditionalJade
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "حساب مدیریت فعال است",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                Text(
                                    text = "نشست مدیریت شما به‌صورت امن ذخیره شده است. مدیریت محتوا، درخواست‌ها و تنظیمات سیستم از طریق پنل مدیریت انجام می‌شود.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                                LuxuryGoldButton(
                                    onClick = onOpenAdmin,
                                    darkStyle = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_open_admin_btn")
                                ) {
                                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = LuxuryBlack)
                                    Spacer(Modifier.width(8.dp))
                                    Text("ورود به پنل مدیریت", fontWeight = FontWeight.Normal, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }

            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "امکانات حساب و تنظیمات",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "کاهش انیمیشن و حرکت‌ها",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Switch(
                                checked = reduceMotion,
                                onCheckedChange = onToggleReduceMotion,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = WarmWhite,
                                    checkedTrackColor = DeepGold
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenNotifications,
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("profile_notifications_btn")
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (unreadNotificationsCount > 0) "اعلان‌ها ($unreadNotificationsCount)" else "اعلان‌ها",
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenTickets,
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("profile_tickets_btn")
                            ) {
                                Icon(Icons.Default.SupportAgent, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تیکت‌ها", color = TextPrimary, maxLines = 1)
                            }
                        }

                        if (portalSession.authenticated) {
                            OutlinedButton(
                                onClick = onSignOut,
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_signout_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = com.example.ui.cms.mokCmsText("profile.btn.logout", "خروج از حساب کاربری"),
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }


            item {
                BetmoLuxuryGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    onClick = onOpenAboutUs,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .testTag("profile_about_us_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MokDeepNavy,
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "درباره ما",
                                    tint = GoldLight,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "درباره ما",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.testTag("profile_about_us_label")
                            )
                            Text(
                                text = "معرفی رسمی MOK، بنیان‌گذار و چشم‌انداز مجموعه",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown.copy(alpha = 0.72f)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = DeepGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            // Note: News and Active Event banners are intentionally excluded from User Profile screen.
        }
    }

    if (showAccountSwitcherDialog) {
        MokAccountSwitcherDialog(
            activeAccountMode = if (portalSession.authenticated) ActiveAccountMode.MAIN else ActiveAccountMode.GUEST,
            currentMainSession = if (portalSession.authenticated) portalSession else null,
            hasSavedMainAccount = hasSavedMainAccount || portalSession.authenticated,
            isSwitching = isAccountSwitching,
            errorMessage = accountSwitchError,
            onSelectMainAccount = {
                showAccountSwitcherDialog = false
                if (hasSavedMainAccount || portalSession.authenticated) {
                    if (onSwitchAccountMode != null) {
                        onSwitchAccountMode(ActiveAccountMode.MAIN)
                    }
                } else {
                    onOpenAuth(false)
                }
            },
            onSelectGuestMode = {
                showAccountSwitcherDialog = false
                if (onSwitchAccountMode != null) {
                    onSwitchAccountMode(ActiveAccountMode.GUEST)
                }
            },
            onDismiss = { showAccountSwitcherDialog = false }
        )
    }

    if (showEditDialog && portalSession.authenticated) {
        ProfileEditDialog(
            portalSession = portalSession,
            organizations = organizations,
            onUploadAvatarBytes = onUploadAvatarBytes,
            onDismiss = { showEditDialog = false },
            onSave = { payload, done ->
                if (onUpdateFullProfile != null) {
                    onUpdateFullProfile(payload) { ok ->
                        if (ok) showEditDialog = false
                        done(ok)
                    }
                } else {
                    if (onUpdateProfileWithMeta != null) {
                        onUpdateProfileWithMeta(
                            payload.firstName,
                            payload.lastName,
                            payload.ageGroup,
                            payload.primaryInstrument,
                            payload.goalSummary,
                            emptyMap()
                        )
                    } else {
                        onUpdateProfile(
                            payload.firstName,
                            payload.lastName,
                            payload.ageGroup,
                            payload.primaryInstrument,
                            payload.goalSummary
                        )
                    }
                    showEditDialog = false
                    done(true)
                }
            }
        )
    }

    if (showAvatarOptionsDialog && portalSession.authenticated) {
        TelegramAvatarActionSheetDialog(
            avatarUrl = portalSession.resolvedAvatarUrl,
            displayName = portalSession.displayName.ifBlank { portalSession.resolvedPublicUsername },
            publicUsername = portalSession.resolvedPublicUsername,
            isUploading = profilePhotoUploadState is ProfilePhotoUploadState.Uploading,
            onViewFullScreen = { showAvatarFullscreenDialog = true },
            onChangePhoto = {
                singleAvatarPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDeletePhoto = { onDeleteSingleAvatar?.invoke() },
            onFeedbackMessage = { msg -> onShowFeedbackMessage?.invoke(msg) },
            onDismiss = { showAvatarOptionsDialog = false }
        )
    }

    if (showAvatarFullscreenDialog && portalSession.resolvedAvatarUrl.isNotBlank()) {
        ProfileAvatarFullscreenViewerDialog(
            avatarUrl = portalSession.resolvedAvatarUrl,
            displayName = portalSession.displayName.ifBlank { portalSession.resolvedPublicUsername },
            publicUsername = portalSession.resolvedPublicUsername,
            canEdit = true,
            onChangePhoto = {
                singleAvatarPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDeletePhoto = { onDeleteSingleAvatar?.invoke() },
            onFeedbackMessage = { msg -> onShowFeedbackMessage?.invoke(msg) },
            onDismiss = { showAvatarFullscreenDialog = false }
        )
    }

    if (showUsernameEditDialog && portalSession.authenticated && onUpdatePublicUsername != null) {
        PublicUsernameEditDialog(
            currentUsername = portalSession.resolvedPublicUsername,
            onSaveUsername = onUpdatePublicUsername,
            onDismiss = { showUsernameEditDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileEditDialog(
    portalSession: PortalAuthSession,
    organizations: List<OrganizationItem>,
    onUploadAvatarBytes: ((fileName: String, bytes: ByteArray, mimeType: String, fallbackDataUri: String, onUploaded: (String) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (FullProfileUpdatePayload, onDone: (Boolean) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val canEditAdminFields = portalSession.isAdminSession && !portalSession.mustChangePassword
    var firstName by remember(portalSession) {
        mutableStateOf(
            portalSession.firstName.ifBlank {
                portalSession.displayName.split(" ").firstOrNull().orEmpty()
            }
        )
    }
    var lastName by remember(portalSession) {
        mutableStateOf(
            portalSession.lastName.ifBlank {
                portalSession.displayName.split(" ").drop(1).joinToString(" ")
            }
        )
    }
    var phone by remember(portalSession) { mutableStateOf(portalSession.phone) }
    var position by remember(portalSession) { mutableStateOf(portalSession.position) }
    var role by remember(portalSession) { mutableStateOf(portalSession.role) }
    var organizationId by remember(portalSession) { mutableStateOf(portalSession.organizationId) }
    var angelsStatus by remember(portalSession) { mutableStateOf(portalSession.angelsStatus) }
    var ageGroup by remember(portalSession) { mutableStateOf(portalSession.ageGroup) }
    var primaryInstrument by remember(portalSession) { mutableStateOf(portalSession.primaryInstrument) }
    var goalSummary by remember(portalSession) { mutableStateOf(portalSession.goalSummary) }
    var city by remember(portalSession) { mutableStateOf(portalSession.resolvedCity) }
    var specialty by remember(portalSession) { mutableStateOf(portalSession.resolvedSpecialty) }
    var bio by remember(portalSession) { mutableStateOf(portalSession.resolvedBio) }
    var avatarUrl by remember(portalSession) { mutableStateOf(portalSession.resolvedAvatarUrl) }
    var avatarUploading by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            val compressedBytes = if (decoded != null) {
                val maxSide = 280
                val scale = minOf(maxSide.toFloat() / decoded.width.coerceAtLeast(1), maxSide.toFloat() / decoded.height.coerceAtLeast(1), 1f)
                val scaled = Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                ByteArrayOutputStream().use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                    out.toByteArray()
                }
            } else {
                rawBytes
            }
            val dataUri = "data:image/jpeg;base64," + Base64.encodeToString(compressedBytes, Base64.NO_WRAP)
            avatarUrl = dataUri
            if (onUploadAvatarBytes != null) {
                avatarUploading = true
                onUploadAvatarBytes(
                    "avatar_${System.currentTimeMillis()}.jpg",
                    compressedBytes,
                    "image/jpeg",
                    dataUri
                ) { resolved ->
                    avatarUrl = resolved
                    avatarUploading = false
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        containerColor = WarmWhite,
        title = {
            Text(
                text = "ویرایش مشخصات کاربری",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                        .testTag("profile_edit_dialog"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Profile Avatar Customization Bar
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CreamBg,
                        border = BorderStroke(1.dp, GoldHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_avatar_editor_section")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MokDeepNavy),
                                contentAlignment = Alignment.Center
                            ) {
                                ProfileAvatarImage(
                                    avatarUrl = avatarUrl,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "تصویر پروفایل",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        enabled = !avatarUploading,
                                        onClick = {
                                            avatarPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        border = BorderStroke(1.dp, DeepGold),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("profile_pick_avatar_btn")
                                    ) {
                                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = DeepGold, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (avatarUploading) "بارگذاری..." else if (avatarUrl.isBlank()) "انتخاب تصویر" else "تغییر",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary
                                        )
                                    }
                                    if (avatarUrl.isNotBlank()) {
                                        IconButton(
                                            onClick = { avatarUrl = "" },
                                            modifier = Modifier.testTag("profile_remove_avatar_btn")
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "حذف تصویر پروفایل",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = "تمامی فیلدها اختیاری هستند؛ می‌توانید پروفایل را به‌صورت تدریجی و مرحله‌به‌مرحله ذخیره کنید.",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGold
                    )
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it; validationError = null },
                        label = { Text("نام (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_first_name_input")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it; validationError = null },
                        label = { Text("نام خانوادگی (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_last_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; validationError = null },
                        label = { Text("شماره تماس (مثال: 0918xxxxxxx)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_phone_input")
                    )

                    Text(
                        text = "دسته‌بندی عضویت",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UserPosition.entries.forEach { pos ->
                            FilterChip(
                                selected = position == pos,
                                onClick = { position = pos },
                                label = { Text(pos.titleFa, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DarkBrown,
                                    selectedLabelColor = GoldLight
                                ),
                                modifier = Modifier.testTag("profile_position_${pos.key}")
                            )
                        }
                    }

                    Text(
                        text = "تشکل فعال",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = organizationId.isBlank(),
                            onClick = { organizationId = "" },
                            label = { Text("بدون تشکل", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DarkBrown,
                                selectedLabelColor = GoldLight
                            ),
                            modifier = Modifier.testTag("profile_org_none")
                        )
                        organizations.forEach { org ->
                            FilterChip(
                                selected = organizationId == org.id,
                                onClick = { organizationId = org.id },
                                label = { Text(org.name, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DarkBrown,
                                    selectedLabelColor = GoldLight
                                ),
                                modifier = Modifier.testTag("profile_org_${org.id}")
                            )
                        }
                    }

                    HorizontalDivider(color = GoldHairline)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!canEditAdminFields) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = DeepGold, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "سطح کاربری",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    if (canEditAdminFields) {
                        val editableRoles = remember(portalSession.isOwner) {
                            if (portalSession.isOwner) UserRole.entries.filter { it != UserRole.GUEST }
                            else UserRole.entries.filter { it != UserRole.GUEST && it != UserRole.OWNER }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            editableRoles.forEach { r ->
                                FilterChip(
                                    selected = role == r,
                                    onClick = { role = r },
                                    label = { Text(r.persianLabel, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DarkBrown,
                                        selectedLabelColor = GoldLight
                                    ),
                                    modifier = Modifier.testTag("profile_role_${r.backendValue}")
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CreamBg,
                            border = BorderStroke(1.dp, GoldHairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_role_readonly")
                        ) {
                            Text(
                                text = "${role.persianLabel} (تغییر سطح کاربری فقط توسط مدیریت مجاز است)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!canEditAdminFields) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = DeepGold, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "وضعیت عضویت",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    if (canEditAdminFields) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AngelsStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = angelsStatus == st,
                                    onClick = { angelsStatus = st },
                                    label = { Text(st.titleFa, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DarkBrown,
                                        selectedLabelColor = GoldLight
                                    ),
                                    modifier = Modifier.testTag("profile_angels_${st.key}")
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CreamBg,
                            border = BorderStroke(1.dp, GoldHairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_angels_readonly")
                        ) {
                            Text(
                                text = "${angelsStatus.titleFa} (تأیید وضعیت عضویت توسط مدیریت انجام می‌شود)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("شهر (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_city_input")
                    )
                    OutlinedTextField(
                        value = specialty,
                        onValueChange = { specialty = it },
                        label = { Text("تخصص / گرایش موسیقی (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_specialty_input")
                    )
                    OutlinedTextField(
                        value = primaryInstrument,
                        onValueChange = { primaryInstrument = it },
                        label = { Text("ساز تخصصی یا حوزه علاقه (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_instrument_input")
                    )
                    OutlinedTextField(
                        value = goalSummary,
                        onValueChange = { goalSummary = it },
                        label = { Text("هدف از فعالیت در جامعه موسیقی (اختیاری)") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_goal_input")
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("بیوگرافی و معرفی کوتاه (اختیاری)") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_bio_input")
                    )

                    if (!validationError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_edit_error")
                        ) {
                            Text(
                                text = validationError!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !saving,
                onClick = {
                    val cleanFirst = firstName.trim()
                    val cleanLast = lastName.trim()
                    val rawPhoneTrimmed = phone.trim()
                    val normalizedPhone = if (rawPhoneTrimmed.isNotEmpty()) {
                        IdentityValidators.normalizeIranianMobile(rawPhoneTrimmed)
                    } else null

                    when {
                        rawPhoneTrimmed.isNotEmpty() && normalizedPhone == null -> {
                            validationError = "در صورت وارد کردن شماره تماس، باید ۱۱ رقم و با 09 شروع شود."
                        }
                        else -> {
                            saving = true
                            onSave(
                                FullProfileUpdatePayload(
                                    firstName = cleanFirst,
                                    lastName = cleanLast,
                                    phone = normalizedPhone.orEmpty(),
                                    position = position,
                                    organizationId = organizationId.trim(),
                                    role = if (canEditAdminFields) role else portalSession.role,
                                    angelsStatus = if (canEditAdminFields) angelsStatus else portalSession.angelsStatus,
                                    ageGroup = ageGroup.trim(),
                                    primaryInstrument = primaryInstrument.trim(),
                                    goalSummary = goalSummary.trim(),
                                    avatarUrl = avatarUrl.trim(),
                                    city = city.trim(),
                                    specialty = specialty.trim(),
                                    bio = bio.trim()
                                )
                            ) {
                                saving = false
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                modifier = Modifier.testTag("profile_save_btn")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (saving) "در حال ذخیره..." else "ذخیره تغییرات")
            }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) {
                Text("انصراف", color = TextPrimary)
            }
        }
    )
}

@Composable
fun ProfileAvatarImage(
    avatarUrl: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    applyDefaultTag: Boolean = true
) {
    val clean = avatarUrl.trim()
    val decodedBitmap = remember(clean) {
        if (clean.startsWith("data:image/") && clean.contains("base64,")) {
            runCatching {
                val b64 = clean.substringAfter("base64,")
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        } else null
    }
    val imgModifier = if (applyDefaultTag) modifier.testTag("profile_avatar_custom_image") else modifier
    when {
        decodedBitmap != null -> {
            Image(
                bitmap = decodedBitmap,
                contentDescription = "تصویر پروفایل کاربری",
                contentScale = contentScale,
                modifier = imgModifier
            )
        }
        clean.isNotBlank() -> {
            AsyncImage(
                model = clean,
                contentDescription = "تصویر پروفایل کاربری",
                contentScale = contentScale,
                modifier = imgModifier
            )
        }
        else -> {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "آواتار پروفایل کاربری",
                tint = GoldLight,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = DarkBrown.copy(alpha = 0.72f))
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
    }
}

@Composable
private fun MokAccountSwitcherDialog(
    activeAccountMode: ActiveAccountMode,
    currentMainSession: PortalAuthSession?,
    hasSavedMainAccount: Boolean,
    isSwitching: Boolean,
    errorMessage: String?,
    onSelectMainAccount: () -> Unit,
    onSelectGuestMode: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false, onClick = {})
                        .testTag("account_switcher_sheet")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "انتخاب نوع حساب",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                Text(
                                    text = "جابه‌جایی سریع میان حساب اصلی و حالت مهمان بدون خروج",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown.copy(alpha = 0.72f)
                                )
                            }
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("بستن", color = DeepGold)
                            }
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        val isMainSelected = activeAccountMode == ActiveAccountMode.MAIN && currentMainSession != null
                        val isGuestSelected = activeAccountMode == ActiveAccountMode.GUEST

                        // Option A: Main Account (never leaks private Main Account info while Guest Mode is active)
                        Surface(
                            onClick = {
                                if (!isSwitching && !isMainSelected) onSelectMainAccount() else if (!isSwitching) onDismiss()
                            },
                            enabled = !isSwitching,
                            shape = RoundedCornerShape(16.dp),
                            color = if (isMainSelected) MokDeepNavy.copy(alpha = 0.08f) else CreamBg,
                            border = BorderStroke(
                                width = if (isMainSelected) 1.5.dp else 1.dp,
                                color = if (isMainSelected) TraditionalJade else GoldHairline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 68.dp)
                                .testTag("account_switcher_option_main")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(MokDeepNavy),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isMainSelected && currentMainSession.resolvedAvatarUrl.isNotBlank()) {
                                        ProfileAvatarImage(
                                            avatarUrl = currentMainSession.resolvedAvatarUrl,
                                            modifier = Modifier.fillMaxSize(),
                                            applyDefaultTag = false
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = "حساب اصلی",
                                            tint = GoldLight,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (isMainSelected) {
                                            currentMainSession.displayName.ifBlank {
                                                currentMainSession.resolvedPublicUsername.ifBlank { "حساب اصلی" }
                                            }
                                        } else {
                                            "حساب اصلی"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                    Text(
                                        text = when {
                                            isMainSelected -> "${currentMainSession.roleLabel} • جلسه فعال"
                                            hasSavedMainAccount -> "بازگشت بدون نیاز به ورود مجدد"
                                            else -> "ورود یا ثبت‌نام برای استفاده از امکانات حساب"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkBrown.copy(alpha = 0.72f)
                                    )
                                }
                                if (isMainSelected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "فعال",
                                        tint = TraditionalJade,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        // Option B: Existing Guest Mode
                        Surface(
                            onClick = {
                                if (!isSwitching && !isGuestSelected) onSelectGuestMode() else if (!isSwitching) onDismiss()
                            },
                            enabled = !isSwitching,
                            shape = RoundedCornerShape(16.dp),
                            color = if (isGuestSelected) GoldAccent.copy(alpha = 0.14f) else CreamBg,
                            border = BorderStroke(
                                width = if (isGuestSelected) 1.5.dp else 1.dp,
                                color = if (isGuestSelected) DeepGold else GoldHairline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 68.dp)
                                .testTag("account_switcher_option_guest")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(GoldAccent.copy(alpha = 0.24f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PersonOutline,
                                        contentDescription = "حساب مهمان",
                                        tint = DeepGold,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "حساب مهمان",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                    Text(
                                        text = "مرور عمومی بدون ثبت‌نام • ایزوله از حساب اصلی",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkBrown.copy(alpha = 0.72f)
                                    )
                                }
                                if (isGuestSelected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "فعال",
                                        tint = DeepGold,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        if (isSwitching) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    color = DeepGold,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "در حال تغییر حساب...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

