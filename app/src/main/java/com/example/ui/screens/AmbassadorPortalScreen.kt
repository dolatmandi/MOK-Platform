package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ContactSettings
import com.example.data.model.LiaisonContact
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.data.model.UserRequest
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.components.UnifiedTwoIconMembershipCard
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

/**
 * BTMO Ambassador («سفیر») Portal & Direct Membership / Candidate Referral screen.
 * Connects schools, universities, institutes, and civic music organizations across Kermanshah.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbassadorPortalScreen(
    portalSession: PortalAuthSession,
    organizations: List<OrganizationItem>,
    requests: List<UserRequest>,
    contactSettings: ContactSettings,
    onSubmitAmbassadorReferral: (
        candidateName: String,
        candidatePhone: String,
        organizationId: String,
        targetTitle: String,
        instrument: String,
        notes: String
    ) -> Unit,
    onSubmitRequest: (
        userName: String,
        phone: String,
        requestType: String,
        targetTitle: String,
        description: String
    ) -> Unit,
    onOpenContact: () -> Unit,
    onSubmitAmbassadorWithLiaisons: (
        fullName: String,
        phone: String,
        orgName: String,
        orgType: String,
        schoolOrOrgName: String,
        liaisons: List<LiaisonContact>,
        notes: String
    ) -> Unit = { fullName, phone, orgName, orgType, schoolOrOrgName, liaisons, notes ->
        val liaisonText = liaisons.filter { it.fullName.isNotBlank() }.joinToString(" | ") {
            "${it.fullName} (پایه: ${it.gradeLevel}، کلاس: ${it.className}، سمت: ${it.responsibility})"
        }
        onSubmitRequest(
            fullName,
            phone,
            "AMBASSADOR_APPLICATION",
            "سفیر: $orgName",
            "نوع تشکل: $orgType | مدرسه/سازمان: $schoolOrOrgName | رابطین: $liaisonText | $notes"
        )
    },
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    isMembershipBusy: Boolean = false,
    onRequireAuthForMembership: () -> Unit = {},
    onSubmitUnifiedMembership: (
        requestKind: String,
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        nationalId: String,
        confirmOverwrite: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> }
) {
    val activeOrgs = organizations.filter { it.active }
    val referrals = requests.filter {
        it.requestType == "AMBASSADOR_REFERRAL" ||
            it.requestType == "AMBASSADOR_APPLICATION" ||
            it.requestType == "AMBASSADOR_LIAISON"
    }

    var candidateName by remember { mutableStateOf("") }
    var candidatePhone by remember { mutableStateOf("") }
    var instrument by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedOrg by remember(activeOrgs) { mutableStateOf(activeOrgs.firstOrNull()) }
    var orgExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showTrainingVideoNote by remember { mutableStateOf(false) }
    var showLiaisonApplicationForm by remember { mutableStateOf(false) }

    var ambassadorFullName by remember { mutableStateOf(portalSession.displayName) }
    var ambassadorPhone by remember { mutableStateOf(portalSession.phone) }
    LaunchedEffect(portalSession.userId, portalSession.displayName, portalSession.phone) {
        if (ambassadorFullName.isBlank() && portalSession.displayName.isNotBlank()) {
            ambassadorFullName = portalSession.displayName
        }
        if (ambassadorPhone.isBlank() && portalSession.phone.isNotBlank()) {
            ambassadorPhone = portalSession.phone
        }
    }
    var ambassadorIntent by remember { mutableStateOf("درخواست سفیر شدن") } // "درخواست سفیر شدن" or "درخواست همکاری با تیم"
    var ambassadorRoleChoice by remember { mutableStateOf("سفیر") } // "سفیر" or "رابط"
    var ambassadorCity by remember { mutableStateOf("") }
    var ambassadorHistory by remember { mutableStateOf("") }
    var ambassadorOrgName by remember { mutableStateOf("") }
    var ambassadorOrgType by remember { mutableStateOf("دانش‌آموزی") }
    var ambassadorSchoolOrOrg by remember { mutableStateOf("") }
    var ambassadorNotes by remember { mutableStateOf("") }
    var liaisonError by remember { mutableStateOf<String?>(null) }
    val liaisons = remember { mutableStateListOf(LiaisonContact()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("ambassador_portal_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = ContemporaryTeal,
                backgroundImageRes = R.drawable.img_btmo_corridor
            ) {
                BetmoAccentBadge(
                    text = "سفیران فرهنگی جامعه موسیقی",
                    accentColor = ContemporaryTeal
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = GoldLight)
                    Text(
                        text = "پورتال سفیران MOK و عضویت مستقیم",
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )
                }
                Text(
                    text = "سفیران MOK پل ارتباطی میان آموزشگاه‌ها، مدارس، دانشگاه‌ها و تشکل‌های موسیقی کرمانشاه هستند. اعضای دارای نقش سفیر می‌توانند هنرجویان، نوازندگان و متقاضیان جدید را مستقیماً به شبکه تشکل‌ها معرفی کنند.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.92f)
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GoldAccent.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, GoldAccent)
                ) {
                    Text(
                        text = if (portalSession.isAmbassador) {
                            "نقش فعال: ${portalSession.role.persianLabel} (دسترسی معرفی و ثبت‌نام مستقیم فعال)"
                        } else {
                            "وضعیت فعلی: ${portalSession.role.persianLabel} — امکان ثبت درخواست سفیر شدن یا عضویت مستقیم"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        item {
            UnifiedTwoIconMembershipCard(
                entitlementKey = "AMBASSADOR_PORTAL",
                sectionTitleFa = "عضویت و تمدید پورتال سفیران (۳۰ روزه)",
                sectionSubtitleFa = "دسترسی سفیران و معرفی تشکل‌ها با اعتبار ۳۰ روزه پس از بررسی و تأیید کارشناس فعال می‌شود.",
                overview = unifiedMembershipOverview,
                portalSession = portalSession,
                isBusy = isMembershipBusy,
                requiresNationalId = false,
                showBtmoBadge = false,
                onRequireAuth = onRequireAuthForMembership,
                onSubmitRequest = onSubmitUnifiedMembership,
                tagPrefix = "ambassador_portal"
            )
        }

        item {
            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(16.dp),
                borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ambassador_criteria_notice")
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "وضعیت پذیرش و انتخاب دوحالته «سفیر» یا «رابط»",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    Text(
                        text = "متقاضیان می‌توانند نقش خود را به‌صورت دوحالته («سفیر» یا «رابط») به همراه شهر و سابقه فعالیت ثبت کنند. ضوابط نهایی پذیرش، ارزیابی و سطح دسترسی پس از تأیید مدیریت ابلاغ می‌گردد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f)),
                onClick = { showTrainingVideoNote = !showTrainingVideoNote },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ambassador_training_video_card")
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LuxuryBlack,
                            border = BorderStroke(1.dp, GoldAccent),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.PlayCircle, contentDescription = null, tint = GoldLight)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ویدئوی معرفی و آموزش سفیران و رابطین",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            Text(
                                text = "آشنایی با شرح وظایف سفیر مدرسه/دانشگاه و نحوه معرفی رابطین پایه و کلاس",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown.copy(alpha = 0.8f)
                            )
                        }
                    }
                    AnimatedVisibility(visible = showTrainingVideoNote) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LuxuryBlack,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "جایگاه پخش ویدئوی توجیهی سفیران (در حال اتصال به آرشیو ویدئویی آپارات مدیریت): سفیر مسئول هماهنگی تشکل در مدرسه یا مرکز است و می‌تواند برای هر پایه و کلاس یک یا چند رابط معرفی کند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldLight,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        if (portalSession.isAmbassador || portalSession.isAdminSession) {
            item {
                StaggeredLuxuryReveal(index = 0) {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.GroupAdd, contentDescription = null, tint = ContemporaryTeal)
                                Text(
                                    text = "فرم معرفی و ثبت عضو جدید توسط سفیر",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                            }

                            OutlinedTextField(
                                value = candidateName,
                                onValueChange = { candidateName = it; validationError = null },
                                label = { Text("نام و نام خانوادگی متقاضی") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_candidate_name")
                            )

                            OutlinedTextField(
                                value = candidatePhone,
                                onValueChange = { candidatePhone = it; validationError = null },
                                label = { Text("شماره تماس متقاضی") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_candidate_phone")
                            )

                            ExposedDropdownMenuBox(
                                expanded = orgExpanded,
                                onExpandedChange = { orgExpanded = !orgExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = selectedOrg?.name ?: "انتخاب تشکل مقصد",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("تشکل مقصد") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = orgExpanded) },
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = orgExpanded,
                                    onDismissRequest = { orgExpanded = false }
                                ) {
                                    activeOrgs.forEach { org ->
                                        DropdownMenuItem(
                                            text = { Text(org.name) },
                                            onClick = {
                                                selectedOrg = org
                                                orgExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = instrument,
                                onValueChange = { instrument = it },
                                label = { Text("ساز یا تخصص موسیقایی") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_candidate_instrument")
                            )

                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it; validationError = null },
                                label = { Text("توضیحات معرفی و پیشنهاد همکاری") },
                                minLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_candidate_notes")
                            )

                            if (validationError != null) {
                                Text(
                                    text = validationError!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            LuxuryGoldButton(
                                onClick = {
                                    when {
                                        candidateName.trim().length < 2 ->
                                            validationError = "نام متقاضی را وارد کنید."
                                        candidatePhone.trim().length < 5 ->
                                            validationError = "شماره تماس معتبر وارد کنید."
                                        else -> {
                                            onSubmitAmbassadorReferral(
                                                candidateName,
                                                candidatePhone,
                                                selectedOrg?.id.orEmpty(),
                                                selectedOrg?.name.orEmpty().ifBlank { "معرفی سفیر MOK" },
                                                instrument,
                                                notes
                                            )
                                            candidateName = ""
                                            candidatePhone = ""
                                            instrument = ""
                                            notes = ""
                                        }
                                    }
                                },
                                darkStyle = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_submit_referral_btn")
                            ) {
                                Text("ثبت معرفی از طرف سفیر", fontWeight = FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                StaggeredLuxuryReveal(index = 0) {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Badge, contentDescription = null, tint = ContemporaryTeal)
                                Text(
                                    text = "درخواست عضویت در شبکه سفیران و معرفی رابطین",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            Text(
                                text = "اگر در مدرسه، دانشگاه، آموزشگاه یا تشکل موسیقی فعال هستید، می‌توانید اطلاعات تشکل و فهرست رابطین خود را به‌صورت یکجا ثبت کنید تا پس از بررسی مدیریت فعال شود.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            LuxuryGoldButton(
                                onClick = { showLiaisonApplicationForm = !showLiaisonApplicationForm },
                                darkStyle = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_apply_btn")
                            ) {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (showLiaisonApplicationForm) "بستن فرم سفیر و رابطین" else "ثبت درخواست سفیر و معرفی رابطین",
                                    fontWeight = FontWeight.Normal
                                )
                            }

                            AnimatedVisibility(visible = showLiaisonApplicationForm) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                        .testTag("ambassador_liaison_form"),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "نوع درخواست همکاری",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DeepGold,
                                        fontWeight = FontWeight.Normal
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(
                                            "درخواست سفیر شدن" to "ambassador_intent_ambassador",
                                            "درخواست همکاری با تیم" to "ambassador_intent_team"
                                        ).forEach { (intentOpt, intentTag) ->
                                            val selected = ambassadorIntent == intentOpt
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (selected) LuxuryBlack else CreamBg,
                                                border = BorderStroke(1.dp, if (selected) GoldAccent else DeepGold.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { ambassadorIntent = intentOpt }
                                                    .testTag(intentTag)
                                            ) {
                                                Text(
                                                    text = intentOpt,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) GoldLight else DarkBrown,
                                                    fontWeight = FontWeight.Normal,
                                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "انتخاب نقش (دوحالته)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DeepGold,
                                        fontWeight = FontWeight.Normal
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("سفیر" to "ambassador_role_ambassador", "رابط" to "ambassador_role_liaison").forEach { (roleOpt, roleTag) ->
                                            val selected = ambassadorRoleChoice == roleOpt
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (selected) ContemporaryTeal else CreamBg,
                                                border = BorderStroke(1.dp, if (selected) GoldAccent else DeepGold.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { ambassadorRoleChoice = roleOpt }
                                                    .testTag(roleTag)
                                            ) {
                                                Text(
                                                    text = "نقش: $roleOpt",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (selected) WarmWhite else DarkBrown,
                                                    fontWeight = FontWeight.Normal,
                                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = ambassadorFullName,
                                        onValueChange = { ambassadorFullName = it; liaisonError = null },
                                        label = { Text("نام و نام خانوادگی") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("ambassador_form_name")
                                    )
                                    OutlinedTextField(
                                        value = ambassadorPhone,
                                        onValueChange = { ambassadorPhone = it; liaisonError = null },
                                        label = { Text("شماره تماس") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("ambassador_form_phone")
                                    )
                                    OutlinedTextField(
                                        value = ambassadorCity,
                                        onValueChange = { ambassadorCity = it },
                                        label = { Text("شهر") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("ambassador_form_city")
                                    )
                                    OutlinedTextField(
                                        value = ambassadorHistory,
                                        onValueChange = { ambassadorHistory = it },
                                        label = { Text("سابقه فعالیت") },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth().testTag("ambassador_form_history")
                                    )
                                    OutlinedTextField(
                                        value = ambassadorOrgName,
                                        onValueChange = { ambassadorOrgName = it; liaisonError = null },
                                        label = { Text("نام تشکل") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("ambassador_form_org_name")
                                    )
                                    Text(
                                        text = "نوع تشکل",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DeepGold,
                                        fontWeight = FontWeight.Normal
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("دانش‌آموزی", "دانشجویی", "سایر").forEach { t ->
                                            val selected = ambassadorOrgType == t
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (selected) DarkBrown else CreamBg,
                                                border = BorderStroke(1.dp, if (selected) GoldAccent else DeepGold.copy(alpha = 0.4f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { ambassadorOrgType = t }
                                            ) {
                                                Text(
                                                    text = t,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) GoldLight else DarkBrown,
                                                    fontWeight = FontWeight.Normal,
                                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = ambassadorSchoolOrOrg,
                                        onValueChange = { ambassadorSchoolOrOrg = it; liaisonError = null },
                                        label = { Text("نام مدرسه / سازمان / دانشگاه") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("ambassador_form_school")
                                    )

                                    MusicalRhythmDivider(accentColor = ContemporaryTeal)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "رابطین معرفی‌شده (${liaisons.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Normal
                                        )
                                        OutlinedButton(
                                            onClick = { liaisons.add(LiaisonContact()) },
                                            border = BorderStroke(1.dp, ContemporaryTeal),
                                            modifier = Modifier.testTag("ambassador_add_liaison_btn")
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, tint = ContemporaryTeal)
                                            Spacer(Modifier.width(4.dp))
                                            Text("افزودن رابط", color = ContemporaryTeal)
                                        }
                                    }

                                    liaisons.forEachIndexed { lIdx, item ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = CreamBg,
                                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "رابط شماره ${lIdx + 1}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = DeepGold,
                                                        fontWeight = FontWeight.Normal
                                                    )
                                                    if (liaisons.size > 1) {
                                                        IconButton(
                                                            onClick = { liaisons.removeAt(lIdx) },
                                                            modifier = Modifier.testTag("remove_liaison_$lIdx")
                                                        ) {
                                                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف رابط", tint = StageBurgundy)
                                                        }
                                                    }
                                                }
                                                OutlinedTextField(
                                                    value = item.fullName,
                                                    onValueChange = { v -> liaisons[lIdx] = item.copy(fullName = v) },
                                                    label = { Text("نام و نام خانوادگی رابط") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth().testTag("liaison_name_$lIdx")
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedTextField(
                                                        value = item.gradeLevel,
                                                        onValueChange = { v -> liaisons[lIdx] = item.copy(gradeLevel = v) },
                                                        label = { Text("پایه تحصیلی") },
                                                        singleLine = true,
                                                        modifier = Modifier.weight(1f).testTag("liaison_grade_$lIdx")
                                                    )
                                                    OutlinedTextField(
                                                        value = item.className,
                                                        onValueChange = { v -> liaisons[lIdx] = item.copy(className = v) },
                                                        label = { Text("کلاس") },
                                                        singleLine = true,
                                                        modifier = Modifier.weight(1f).testTag("liaison_class_$lIdx")
                                                    )
                                                }
                                                OutlinedTextField(
                                                    value = item.responsibility,
                                                    onValueChange = { v -> liaisons[lIdx] = item.copy(responsibility = v) },
                                                    label = { Text("سمت / مسئولیت") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth().testTag("liaison_role_$lIdx")
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = ambassadorNotes,
                                        onValueChange = { ambassadorNotes = it },
                                        label = { Text("توضیحات تکمیلی (اختیاری)") },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    if (liaisonError != null) {
                                        Text(
                                            text = liaisonError!!,
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }

                                    LuxuryGoldButton(
                                        onClick = {
                                            when {
                                                ambassadorFullName.trim().length < 2 ->
                                                    liaisonError = "نام و نام خانوادگی سفیر را وارد کنید."
                                                ambassadorPhone.trim().length < 5 ->
                                                    liaisonError = "شماره تماس معتبر وارد کنید."
                                                ambassadorOrgName.trim().isEmpty() ->
                                                    liaisonError = "نام تشکل را وارد کنید."
                                                ambassadorSchoolOrOrg.trim().isEmpty() ->
                                                    liaisonError = "نام مدرسه یا سازمان را وارد کنید."
                                                else -> {
                                                    val combinedNotes = buildString {
                                                        append("نوع درخواست: $ambassadorIntent")
                                                        append(" | نقش انتخابی: $ambassadorRoleChoice")
                                                        if (ambassadorCity.isNotBlank()) append(" | شهر: ${ambassadorCity.trim()}")
                                                        if (ambassadorHistory.isNotBlank()) append(" | سابقه فعالیت: ${ambassadorHistory.trim()}")
                                                        if (ambassadorNotes.isNotBlank()) append(" | توضیحات: ${ambassadorNotes.trim()}")
                                                    }
                                                    onSubmitAmbassadorWithLiaisons(
                                                        ambassadorFullName,
                                                        ambassadorPhone,
                                                        ambassadorOrgName,
                                                        ambassadorOrgType,
                                                        ambassadorSchoolOrOrg,
                                                        liaisons.toList(),
                                                        combinedNotes
                                                    )
                                                    showLiaisonApplicationForm = false
                                                }
                                            }
                                        },
                                        darkStyle = true,
                                        modifier = Modifier.fillMaxWidth().testTag("ambassador_liaison_submit_btn")
                                    ) {
                                        Text("ارسال نهایی فرم سفیر و رابطین", fontWeight = FontWeight.Normal)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (referrals.isNotEmpty()) {
            item {
                MusicalRhythmDivider(accentColor = ContemporaryTeal)
                Text(
                    text = "سوابق معرفی و درخواست‌های سفیران",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
            itemsIndexed(referrals, key = { _, it -> it.id }) { index, req ->
                StaggeredLuxuryReveal(index = index) {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${req.userName} (${req.phone}) — ${req.status}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            Text(
                                text = "مقصد: ${req.targetTitle}${if (req.instrument.isNotBlank()) " • مرکز: ${req.instrument}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold
                            )
                            if (req.description.isNotBlank()) {
                                Text(req.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}
