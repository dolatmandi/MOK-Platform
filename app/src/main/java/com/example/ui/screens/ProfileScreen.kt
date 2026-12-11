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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AngelsColorGroup
import com.example.data.model.ContactSettings
import com.example.data.model.GenreClub
import com.example.data.model.InstrumentHouse
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.UserRequest
import com.example.data.model.UserRequestStatus
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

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
    onUpdateProfileWithMeta: ((
        firstName: String,
        lastName: String,
        ageGroup: String,
        primaryInstrument: String,
        goalSummary: String,
        profileMeta: Map<String, String>
    ) -> Unit)? = null,
    onOpenStudentOnboarding: () -> Unit = {},
    smartMembershipProfile: com.example.data.model.SmartMembershipSubmission? = null,
    onOpenSmartMembership: ((showResults: Boolean) -> Unit)? = null
) {
    val activeOrgName = remember(portalSession.organizationId, organizations) {
        organizations.firstOrNull { it.id == portalSession.organizationId }?.name
            ?: if (portalSession.organizationId.isNotBlank()) portalSession.organizationId else "ثبت‌نشده"
    }

    var firstName by remember(portalSession.userId, portalSession.firstName) {
        mutableStateOf(portalSession.firstName)
    }
    var lastName by remember(portalSession.userId, portalSession.lastName) {
        mutableStateOf(portalSession.lastName)
    }
    var ageGroup by remember(portalSession.userId, portalSession.ageGroup) {
        mutableStateOf(portalSession.ageGroup)
    }
    var primaryInstrument by remember(portalSession.userId, portalSession.primaryInstrument) {
        mutableStateOf(portalSession.primaryInstrument)
    }
    var goalSummary by remember(portalSession.userId, portalSession.goalSummary) {
        mutableStateOf(portalSession.goalSummary)
    }
    var nationalId by remember(portalSession.userId, portalSession.profileMeta) {
        mutableStateOf(portalSession.profileMeta["nationalId"].orEmpty())
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val joinedClubNames = remember(joinedClubIds, clubs) {
        clubs.filter { it.id in joinedClubIds }.map { it.name.ifBlank { it.genreName } }
    }
    val selectedHouseName = remember(selectedHouseId, houses) {
        houses.firstOrNull { it.id == selectedHouseId }?.name
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .testTag("profile_screen_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(accentColor = ClassicalNavy) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(GoldLight.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "آواتار پروفایل کاربری",
                            tint = GoldLight,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BetmoAccentBadge(
                            text = if (portalSession.authenticated) portalSession.roleLabel else "حساب مهمان",
                            accentColor = GoldAccent
                        )
                        Text(
                            text = if (portalSession.authenticated) {
                                portalSession.displayName.ifBlank { portalSession.username.ifBlank { "کاربر MOK" } }
                            } else {
                                "بازدیدکننده مهمان MOK"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = WarmWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("profile_display_name")
                        )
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
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "مشاهده بخش‌های عمومی بدون ثبت‌نام آزاد است. برای ذخیره پروفایل، پیگیری درخواست‌ها و امکانات عضویت می‌توانید وارد حساب خود شوید یا ثبت‌نام کنید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkBrown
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
                                Text("ورود", fontWeight = FontWeight.Bold)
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
                                Text("ثبت‌نام", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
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
                        Text(
                            text = "خلاصه حساب کاربری و مشخصات هویتی",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        ProfileInfoRow(
                            "نام و نام خانوادگی",
                            portalSession.displayName.ifBlank { "$firstName $lastName".trim().ifBlank { "ثبت‌نشده" } }
                        )
                        ProfileInfoRow("شماره موبایل", portalSession.phone.ifBlank { "ثبت‌نشده" })
                        ProfileInfoRow("کد ملی", nationalId.ifBlank { "ثبت‌نشده" })
                        ProfileInfoRow("دسته‌بندی عضویت", portalSession.position.titleFa)
                        ProfileInfoRow("سطح کاربری", portalSession.roleLabel)
                        ProfileInfoRow("تشکل فعال", activeOrgName)
                        ProfileInfoRow("وضعیت Angels", portalSession.angelsStatus.titleFa)
                        if (portalSession.angelsColorGroup != AngelsColorGroup.NONE) {
                            ProfileInfoRow("گروه رنگی", portalSession.angelsColorGroup.titleFa)
                        }
                    }
                }
            }

            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_memberships_card"),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "عضویت‌ها و گروه‌های فعال",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedHouseName != null) {
                            ProfileInfoRow("سرای نوازندگان انتخابی", selectedHouseName)
                        }
                        if (joinedClubNames.isNotEmpty()) {
                            ProfileInfoRow("کلوب‌های عضو", joinedClubNames.joinToString("، "))
                        }
                        orgMemberships.forEach { membership ->
                            val orgTitle = organizations.firstOrNull { it.id == membership.organizationId }?.name
                                ?: membership.organizationId
                            val statusFa = com.example.data.model.OrganizationMembershipStatus.labelFa(membership.status)
                            val codeSuffix = if (membership.status.equals("APPROVED", ignoreCase = true) && membership.oneTimeCode.isNotBlank()) {
                                " • کد تأیید: ${membership.oneTimeCode}"
                            } else ""
                            ProfileInfoRow(
                                label = orgTitle,
                                value = if (membership.subUnit.isNotBlank()) "${membership.subUnit} ($statusFa)$codeSuffix" else "$statusFa$codeSuffix"
                            )
                        }
                        if (selectedHouseName == null && joinedClubNames.isEmpty() && orgMemberships.isEmpty()) {
                            Text(
                                text = "هنوز عضویتی در سراها، کلوب‌ها یا تشکل‌ها ثبت نشده است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown.copy(alpha = 0.72f)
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
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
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
                                                color = DarkBrown,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = UserRequestStatus.labelFa(req.status),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DeepGold,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (req.status.equals("APPROVED", ignoreCase = true) && req.oneTimeCode.isNotBlank()) {
                                            Text(
                                                text = "کد ۶ رقمی یک‌بارمصرف: ${req.oneTimeCode}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TraditionalJade,
                                                fontWeight = FontWeight.Bold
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

            if (portalSession.isAdminSession) {
                item {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "حساب مدیریت فعال است",
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "مدیریت محتوا، درخواست‌ها و تنظیمات سیستم از طریق پنل مدیریت انجام می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown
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
                                Text("ورود به پنل مدیریت", fontWeight = FontWeight.Bold, color = LuxuryBlack)
                            }
                        }
                    }
                }
            } else {
                item {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_edit_card"),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = DeepGold)
                                Text(
                                    text = "مشخصات و ویرایش پروفایل",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedTextField(
                                value = firstName,
                                onValueChange = { firstName = it; validationError = null },
                                label = { Text("نام") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_first_name_input")
                            )

                            OutlinedTextField(
                                value = lastName,
                                onValueChange = { lastName = it; validationError = null },
                                label = { Text("نام خانوادگی") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_last_name_input")
                            )

                            Text(
                                text = "رده سنی / مقطع فعالیت",
                                style = MaterialTheme.typography.labelLarge,
                                color = DarkBrown,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("کودک/نوجوان", "دانش‌آموزی", "دانشجویی", "بزرگسال").forEach { grp ->
                                    FilterChip(
                                        selected = ageGroup == grp,
                                        onClick = { ageGroup = if (ageGroup == grp) "" else grp },
                                        label = { Text(grp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = DarkBrown,
                                            selectedLabelColor = GoldLight
                                        ),
                                        modifier = Modifier.testTag("profile_age_chip_$grp")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = nationalId,
                                onValueChange = { nationalId = it },
                                label = { Text("کد ملی (اختیاری)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_national_id_input")
                            )

                            OutlinedTextField(
                                value = primaryInstrument,
                                onValueChange = { primaryInstrument = it },
                                label = { Text("ساز تخصصی یا حوزه علاقه") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_instrument_input")
                            )

                            OutlinedTextField(
                                value = goalSummary,
                                onValueChange = { goalSummary = it },
                                label = { Text("هدف از فعالیت در جامعه موسیقی") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_goal_input")
                            )

                            if (!validationError.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = validationError!!,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            LuxuryGoldButton(
                                onClick = {
                                    if (firstName.trim().length < 2 || lastName.trim().length < 2) {
                                        validationError = "نام و نام خانوادگی معتبر وارد کنید."
                                    } else if (onUpdateProfileWithMeta != null) {
                                        onUpdateProfileWithMeta(
                                            firstName.trim(),
                                            lastName.trim(),
                                            ageGroup.trim(),
                                            primaryInstrument.trim(),
                                            goalSummary.trim(),
                                            mapOf("nationalId" to nationalId.trim())
                                        )
                                    } else {
                                        onUpdateProfile(
                                            firstName.trim(),
                                            lastName.trim(),
                                            ageGroup.trim(),
                                            primaryInstrument.trim(),
                                            goalSummary.trim()
                                        )
                                    }
                                },
                                darkStyle = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_save_btn")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, tint = GoldLight)
                                Spacer(Modifier.width(8.dp))
                                Text("ذخیره تغییرات پروفایل", fontWeight = FontWeight.Bold)
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TraditionalJade, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "تغییرات مستقیماً روی حساب شما ذخیره می‌شود.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (onOpenSmartMembership != null) {
            item {
                SmartMembershipEntryCard(
                    savedProfile = smartMembershipProfile,
                    onOpenWizard = { onOpenSmartMembership(false) },
                    onOpenResults = { onOpenSmartMembership(true) },
                    accent = ClassicalNavy,
                    testTagPrefix = "profile_smart_membership"
                )
            }
        }

        item {
            val sMeta = portalSession.profileMeta
            val studentStatus = sMeta["student_onboarding_status"].orEmpty()
            val hasStudentData = studentStatus.isNotBlank() ||
                !sMeta["student_school"].isNullOrBlank() ||
                !sMeta["student_grade"].isNullOrBlank()
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_student_onboarding_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.2.dp, TraditionalJade.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "پرونده هوشمند دانش‌آموزی MOK",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    if (hasStudentData) {
                        val statusFa = if (studentStatus == "PARTIAL") "ثبت موقت (در انتظار تکمیل)" else "تکمیل‌شده"
                        ProfileInfoRow("وضعیت ثبت‌نام", statusFa)
                        sMeta["student_grade"]?.takeIf { it.isNotBlank() }?.let {
                            ProfileInfoRow("پایه تحصیلی", it)
                        }
                        sMeta["student_school"]?.takeIf { it.isNotBlank() }?.let {
                            ProfileInfoRow("مدرسه / هنرستان", it)
                        }
                        sMeta["student_instrument"]?.takeIf { it.isNotBlank() }?.let {
                            ProfileInfoRow("ساز / رشته موسیقی", it)
                        }
                        sMeta["student_ambassador_interest"]?.takeIf { it.isNotBlank() }?.let {
                            ProfileInfoRow("سفیر مدرسه", if (it == "YES") "علاقه‌مند" else "خیر")
                        }
                    } else {
                        Text(
                            text = "دانش‌آموزان می‌توانند مسیر تخصصی گروه‌نوازی، ARC MUSIC، آموزش پایه یا سفیر مدرسه را به‌صورت مرحله‌ای ثبت کنند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown.copy(alpha = 0.85f)
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenStudentOnboarding,
                        border = BorderStroke(1.2.dp, TraditionalJade),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_student_onboarding_btn")
                    ) {
                        Text(
                            text = if (hasStudentData) "ویرایش یا تکمیل ثبت‌نام دانش‌آموزی" else "شروع ثبت‌نام هوشمند دانش‌آموزی",
                            color = TraditionalJade,
                            fontWeight = FontWeight.Bold
                        )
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
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "کاهش انیمیشن و حرکت‌ها",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkBrown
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
                                color = DarkBrown,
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
                            Text("تیکت‌ها", color = DarkBrown, maxLines = 1)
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
                            Text("خروج از حساب کاربری", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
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
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = DarkBrown, fontWeight = FontWeight.SemiBold)
    }
}
