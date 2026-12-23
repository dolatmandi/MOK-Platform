package com.example.ui.components.chat

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppUser
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.GroupProductionRequest
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

@Composable
fun ChatRulesGateView(
    onAcceptChatRules: () -> Unit
) {
    var rulesChecked by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
            .testTag("chat_rules_gate_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BetmoSectionHeroCard(
            accentColor = StageBurgundy,
            backgroundImageRes = R.drawable.img_btmo_lobby
        ) {
            BetmoAccentBadge(text = "تعهد اخلاقی و هنری جامعه MOK", accentColor = StageBurgundy)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Gavel, contentDescription = null, tint = GoldLight)
                MokText("منشور ۷گانه فضای گفتگوی MOK", style = MaterialTheme.typography.titleLarge, color = GoldLight, fontWeight = FontWeight.Normal)
            }
            MokText(
                text = "پیش از ورود به اتاق‌های گفتگو، پیام‌های خصوصی و هماهنگی تولید آثار، پذیرش قوانین ۷گانه زیر الزامی است.",
                style = MaterialTheme.typography.bodySmall,
                color = WarmWhite.copy(alpha = 0.90f)
            )
        }

        MusicalRhythmDivider(accentColor = StageBurgundy)

        BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SeedData.chatRules7.forEach { rule ->
                    MokText(rule, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Checkbox(
                checked = rulesChecked,
                onCheckedChange = { rulesChecked = it },
                modifier = Modifier.testTag("chat_rules_checkbox")
            )
            MokText("تمامی قوانین ۷گانه را مطالعه کرده و متعهد به رعایت آن هستم.", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        }

        LuxuryGoldButton(
            onClick = onAcceptChatRules,
            enabled = rulesChecked,
            darkStyle = true,
            modifier = Modifier.fillMaxWidth().testTag("accept_chat_rules_btn")
        ) {
            MokText("پذیرش قوانین و ورود به گفتگو", fontWeight = FontWeight.Normal)
        }
    }
}

@Composable
fun CreateChatRoomDialog(
    onCreateRoom: (title: String, roomType: String, scopeKey: String) -> Unit,
    onCreateRoomExtended: ((title: String, roomType: String, scopeKey: String, memberIds: List<String>, description: String) -> Unit)?,
    onDismiss: () -> Unit
) {
    var roomTitle by remember { mutableStateOf("") }
    var roomType by remember { mutableStateOf("GROUP") }
    var roomDescription by remember { mutableStateOf("") }
    var memberIdsInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = { MokText("ایجاد گروه تخصصی یا گفتگوی خصوصی ۱ به ۱", color = TextPrimary, fontWeight = FontWeight.Normal) },
        text = {
            androidx.compose.foundation.layout.Column(
                modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = roomType == "GROUP", onClick = { roomType = "GROUP" }, label = { MokText("گروه هم‌نوازی") })
                    FilterChip(selected = roomType == "DM", onClick = { roomType = "DM" }, label = { MokText("گفتگوی خصوصی ۱ به ۱") })
                }
                OutlinedTextField(
                    value = roomTitle,
                    onValueChange = { roomTitle = it },
                    label = { MokText(if (roomType == "DM") "نام مخاطب یا نام کاربری برای گفتگوی خصوصی" else "عنوان گروه موسیقی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = roomDescription,
                    onValueChange = { roomDescription = it },
                    label = { MokText("توضیحات اتاق (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = memberIdsInput,
                    onValueChange = { memberIdsInput = it },
                    label = { MokText("شناسه یا نام کاربری اعضا با کاما (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (roomTitle.isNotBlank()) {
                        val parsedIds = memberIdsInput.split(',').map { it.trim() }.filter { it.isNotBlank() }
                        if (onCreateRoomExtended != null) {
                            onCreateRoomExtended(roomTitle, roomType, roomType.lowercase(), parsedIds, roomDescription.trim())
                        } else {
                            onCreateRoom(roomTitle, roomType, roomType.lowercase())
                        }
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
            ) { MokText("ایجاد") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { MokText("انصراف", color = DeepGold) } }
    )
}

@Composable
fun ChatRoomMembersDialog(
    activeRoom: ChatRoom,
    portalSession: PortalAuthSession,
    managedUsers: List<AppUser>,
    onManageMembers: (roomId: String, addUserId: String, removeUserId: String) -> Unit,
    onDismiss: () -> Unit
) {
    var addUserIdInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = { MokText("اعضای اتاق «${activeRoom.title}»", color = TextPrimary, fontWeight = FontWeight.Normal) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (activeRoom.memberIds.isEmpty()) {
                    MokText("فهرست اعضای اختصاصی ثبت نشده یا اتاق عمومی است.", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                } else {
                    activeRoom.memberIds.forEach { memberId ->
                        val matchedUser = managedUsers.firstOrNull { it.id == memberId }
                        val userName = when {
                            matchedUser != null && matchedUser.name.isNotBlank() ->
                                if (matchedUser.publicUsername.isNotBlank()) "${matchedUser.name} (@${matchedUser.publicUsername})"
                                else matchedUser.name
                            portalSession.isAdminOrOwner -> memberId
                            else -> "عضو اتاق"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MokText(userName, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
                            if (memberId != portalSession.userId && portalSession.isAdminOrOwner) {
                                TextButton(onClick = { onManageMembers(activeRoom.id, "", memberId) }) {
                                    MokText("حذف", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                if (portalSession.isAdminOrOwner) {
                    OutlinedTextField(
                        value = addUserIdInput,
                        onValueChange = { addUserIdInput = it },
                        label = { MokText("شناسه یا نام کاربری برای افزودن به اتاق") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (managedUsers.isNotEmpty()) {
                        managedUsers.take(5).forEach { u ->
                            if (u.id !in activeRoom.memberIds) {
                                val fallbackHandle = u.publicUsername.trim().removePrefix("@")
                                    .takeIf { it.isNotBlank() }?.let { "@$it" } ?: "عضو"
                                TextButton(onClick = { onManageMembers(activeRoom.id, u.id, "") }) {
                                    MokText("افزودن ${u.name.ifBlank { fallbackHandle }}", color = DeepGold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (portalSession.isAdminOrOwner) {
                Button(
                    onClick = {
                        if (addUserIdInput.isNotBlank()) {
                            onManageMembers(activeRoom.id, addUserIdInput.trim(), "")
                            addUserIdInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                ) { MokText("افزودن عضو") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { MokText("بستن") } }
    )
}

@Composable
fun ReportChatViolationDialog(
    target: ChatMessage,
    onSubmitReport: (roomId: String, messageId: String, userId: String, userName: String, reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = { MokText("گزارش تخلف از قوانین ۷گانه", color = TextPrimary, fontWeight = FontWeight.Normal) },
        text = {
            androidx.compose.foundation.layout.Column(
                modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MokText("کاربر: ${target.senderName}", style = MaterialTheme.typography.labelMedium, color = DeepGold)
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { MokText("دلیل تخلف") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (reason.isNotBlank()) {
                        onSubmitReport(
                            target.roomId,
                            target.id,
                            target.senderId.ifBlank { target.senderUsername },
                            target.senderName,
                            reason
                        )
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) { MokText("ثبت گزارش") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { MokText("انصراف") } }
    )
}

@Composable
fun TeamForumAccessDialog(
    teamForumAuthorizedUserIds: Set<String>,
    managedUsers: List<AppUser>,
    onUpdateTeamForumAccess: (userId: String, grant: Boolean) -> Unit,
    onDismiss: () -> Unit,
    teamForumMembers: List<com.example.data.model.TeamForumMemberRecord> = emptyList(),
    lookupResults: List<com.example.data.model.TeamForumUserLookupResult> = emptyList(),
    lookupLoading: Boolean = false,
    lookupError: String? = null,
    onLookupUsers: ((String) -> Unit)? = null,
    onClearLookup: (() -> Unit)? = null,
    onChangeMemberAccess: ((userId: String, action: String) -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = {
            onClearLookup?.invoke()
            onDismiss()
        },
        containerColor = WarmWhite,
        title = {
            MokText(
                text = "مدیریت دسترسی تالار هم‌اندیشی MOK",
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("team_forum_access_dialog")
            ) {
                com.example.ui.components.TeamForumAccessManagementSection(
                    teamForumAuthorizedUserIds = teamForumAuthorizedUserIds,
                    teamForumMembers = teamForumMembers,
                    managedUsers = managedUsers,
                    lookupResults = lookupResults,
                    lookupLoading = lookupLoading,
                    lookupError = lookupError,
                    onLookupUsers = onLookupUsers,
                    onClearLookup = onClearLookup,
                    onUpdateTeamForumAccess = onUpdateTeamForumAccess,
                    onChangeMemberAccess = onChangeMemberAccess,
                    inputTestTag = "team_forum_dialog_uid_input",
                    searchButtonTestTag = "team_forum_dialog_search_btn",
                    grantButtonTestTag = "team_forum_dialog_grant_btn",
                    revokeTagPrefix = "team_forum_dialog_revoke_",
                    disableTagPrefix = "team_forum_dialog_disable_",
                    enableTagPrefix = "team_forum_dialog_enable_"
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onClearLookup?.invoke()
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { MokText("بستن", color = DeepGold) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupProductionRequestTab(
    organizations: List<OrganizationItem>,
    groupProductions: List<GroupProductionRequest>,
    onSubmitGroupProduction: (
        title: String,
        membersSummary: String,
        organizationId: String,
        organizationTitle: String,
        activityType: String,
        genre: String,
        neededInstruments: String,
        projectDetails: String,
        rehearsalVenue: String
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var membersSummary by remember { mutableStateOf("") }
    var selectedOrg by remember(organizations) { mutableStateOf(organizations.firstOrNull()) }
    var orgExpanded by remember { mutableStateOf(false) }
    var activityType by remember { mutableStateOf("تولید قطعه مشترک") }
    var genre by remember { mutableStateOf("موسیقی سنتی") }
    var neededInstruments by remember { mutableStateOf("") }
    var projectDetails by remember { mutableStateOf("") }
    var rehearsalVenue by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WarmWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MokText(
                        text = "فرم درخواست تولید اثر گروهی (تحت نظارت تشکل تأییدشده)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "تمامی تولیدات آثار گروهی و هماهنگی تمرین‌ها باید تحت نظارت یکی از تشکل‌های رسمی جامعه موسیقی کرمانشاه ثبت و تأیید شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepGold
                    )
                    OutlinedTextField(value = title, onValueChange = { title = it; errorText = null }, label = { MokText("عنوان پروژه یا اثر گروهی") }, modifier = Modifier.fillMaxWidth().testTag("gp_title_input"))
                    OutlinedTextField(value = membersSummary, onValueChange = { membersSummary = it; errorText = null }, label = { MokText("اعضای گروه / همکاران") }, modifier = Modifier.fillMaxWidth().testTag("gp_members_input"))

                    ExposedDropdownMenuBox(
                        expanded = orgExpanded,
                        onExpandedChange = { orgExpanded = !orgExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedOrg?.name ?: "انتخاب تشکل ناظر",
                            onValueChange = {},
                            readOnly = true,
                            label = { MokText("تشکل مرتبط و ناظر") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = orgExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = orgExpanded, onDismissRequest = { orgExpanded = false }) {
                            organizations.forEach { org ->
                                DropdownMenuItem(
                                    text = { MokText(org.name) },
                                    onClick = { selectedOrg = org; orgExpanded = false }
                                )
                            }
                        }
                    }

                    OutlinedTextField(value = activityType, onValueChange = { activityType = it }, label = { MokText("نوع فعالیت (اجرا، ضبط، تمرین گروهی)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { MokText("سبک موسیقی") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = neededInstruments, onValueChange = { neededInstruments = it }, label = { MokText("سازها و تخصص‌های مورد نیاز") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rehearsalVenue, onValueChange = { rehearsalVenue = it }, label = { MokText("محل پیشنهادی تمرین (تالار / پلاتو تشکل)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = projectDetails, onValueChange = { projectDetails = it; errorText = null }, label = { MokText("توضیحات طرح و زمان‌بندی") }, minLines = 3, modifier = Modifier.fillMaxWidth().testTag("gp_details_input"))

                    if (errorText != null) {
                        MokText(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    LuxuryGoldButton(
                        onClick = {
                            if (title.isBlank() || selectedOrg == null || projectDetails.isBlank()) {
                                errorText = "لطفاً عنوان پروژه، تشکل ناظر و توضیحات طرح را تکمیل کنید."
                            } else {
                                onSubmitGroupProduction(
                                    title,
                                    membersSummary,
                                    selectedOrg!!.id,
                                    selectedOrg!!.name,
                                    activityType,
                                    genre,
                                    neededInstruments,
                                    projectDetails,
                                    rehearsalVenue
                                )
                                title = ""
                                membersSummary = ""
                                neededInstruments = ""
                                projectDetails = ""
                                rehearsalVenue = ""
                            }
                        },
                        darkStyle = true,
                        modifier = Modifier.fillMaxWidth().testTag("gp_submit_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = GoldAccent)
                        Spacer(Modifier.width(6.dp))
                        MokText("ارسال درخواست تولید گروهی", fontWeight = FontWeight.Normal)
                    }
                }
            }
        }

        if (groupProductions.isNotEmpty()) {
            item {
                MokText("پروژه‌های ثبت‌شده شما", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
            }
            items(groupProductions, key = { it.id }) { prod ->
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MokText("${prod.title} (${prod.status})", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                        MokText("تشکل ناظر: ${prod.organizationTitle} • سبک: ${prod.genre}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        MokText(prod.projectDetails, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        if (prod.adminNote.isNotBlank()) {
                            MokText("یادداشت مدیریت: ${prod.adminNote}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}
