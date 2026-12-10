package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppUser
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubPerformanceWorkflow
import com.example.data.model.ClubSubscriptionConfig
import com.example.data.model.HouseSubscriptionConfig
import com.example.data.model.InstrumentHouse
import com.example.data.model.ManagedHallBanner
import com.example.data.model.SpaceArchiveComment
import com.example.data.model.SpacePieceProposal
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.Venue
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldLight
import com.example.ui.theme.TraditionalJade
import com.example.util.JalaliCalendar

@Stable
class AdminSpaceSubscriptionsState {
    var activeSubTab by mutableStateOf("HOUSES_CFG")
    var membershipFilter by mutableStateOf("ALL") // ALL, HOUSE, CLUB, PENDING, ACTIVE, EXPIRED
    var execRequestKindFilter by mutableStateOf("ALL") // ALL, EXECUTION, MUSIC_IDEA
    var execRequestClubFilter by mutableStateOf("ALL") // ALL or clubId
    var editingHouseConfig by mutableStateOf<Pair<InstrumentHouse, HouseSubscriptionConfig>?>(null)
    var editingClubConfig by mutableStateOf<Pair<Venue, ClubSubscriptionConfig>?>(null)
    var reviewingMembership by mutableStateOf<SpaceSubscriptionMember?>(null)
    var showGrantMembershipDialog by mutableStateOf(false)
    var reviewingExecRequest by mutableStateOf<ClubExecutiveRequest?>(null)
    var publishingExecVideo by mutableStateOf<ClubExecutiveRequest?>(null)
    var editingHallBanner by mutableStateOf<ManagedHallBanner?>(null)
    var showHallBannerDialog by mutableStateOf(false)
}

@Composable
fun rememberAdminSpaceSubscriptionsState(): AdminSpaceSubscriptionsState = remember {
    AdminSpaceSubscriptionsState()
}

fun LazyListScope.adminSpaceSubscriptionsSection(
    state: AdminSpaceSubscriptionsState,
    houses: List<InstrumentHouse>,
    venues: List<Venue>,
    houseConfigs: List<HouseSubscriptionConfig>,
    clubConfigs: List<ClubSubscriptionConfig>,
    memberships: List<SpaceSubscriptionMember>,
    execRequests: List<ClubExecutiveRequest>,
    hallBanners: List<ManagedHallBanner>,
    onDeleteHallBanner: (String) -> Unit,
    pieceProposals: List<SpacePieceProposal> = emptyList(),
    archiveComments: List<SpaceArchiveComment> = emptyList(),
    onDeleteSpaceMembership: ((String) -> Unit)? = null,
    onDeletePieceProposal: ((String) -> Unit)? = null,
    onDeleteArchiveComment: ((String) -> Unit)? = null
) {
    val clubs = venues.filter { it.venueType.equals("CLUB", ignoreCase = true) }

    item {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "HOUSES_CFG" to "تعرفه خانه‌ها (${houses.size})",
                "CLUBS_CFG" to "تنظیمات کلوب‌ها (${clubs.size})",
                "MEMBERSHIPS" to "اعضای اشتراکی (${memberships.size})",
                "EXEC_REQUESTS" to "درخواست‌های اجرا (${execRequests.size})",
                "PIECE_PROPOSALS" to "پیشنهاد قطعات (${pieceProposals.size})",
                "ARCHIVE_COMMENTS" to "نظرات آرشیو (${archiveComments.size})",
                "HALLS_INFRA" to "زیرساخت تالارها (${hallBanners.size})"
            ).forEach { (key, title) ->
                FilterChip(
                    selected = state.activeSubTab == key,
                    onClick = { state.activeSubTab = key },
                    label = { Text(title) },
                    modifier = Modifier.testTag("admin_space_subtab_$key")
                )
            }
        }
    }

    when (state.activeSubTab) {
        "HOUSES_CFG" -> {
            items(houses, key = { "admin_hcfg_${it.id}" }) { house ->
                val cfg = houseConfigs.firstOrNull { it.houseId == house.id }
                    ?: HouseSubscriptionConfig(houseId = house.id)
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(house.name, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                            Text(
                                text = "مبلغ: ${cfg.monthlyFeeText.ifBlank { "تنظیم‌نشده" }} | کارت: ${cfg.cardNumber.ifBlank { "تنظیم‌نشده" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "مدت: ${cfg.durationDays} روز | وضعیت: ${if (cfg.subscriptionEnabled) "فعال" else "غیرفعال"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold
                            )
                        }
                        IconButton(onClick = { state.editingHouseConfig = house to cfg }) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش تعرفه خانه", tint = DeepGold)
                        }
                    }
                }
            }
        }

        "CLUBS_CFG" -> {
            items(clubs, key = { "admin_ccfg_${it.id}" }) { club ->
                val cfg = clubConfigs.firstOrNull { it.clubId == club.id }
                    ?: ClubSubscriptionConfig(clubId = club.id)
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(club.name, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                            Text(
                                text = "ظرفیت: ${if (cfg.capacityCount > 0) "${cfg.capacityCount} نفر" else "—"} | مبلغ: ${cfg.monthlyFeeText.ifBlank { "تنظیم‌نشده" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "کارت: ${cfg.cardNumber.ifBlank { "تنظیم‌نشده" }} | صاحب حساب: ${cfg.accountHolderName.ifBlank { "—" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold
                            )
                        }
                        IconButton(onClick = { state.editingClubConfig = club to cfg }) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش کلوب", tint = DeepGold)
                        }
                    }
                }
            }
        }

        "MEMBERSHIPS" -> {
            item {
                Button(
                    onClick = { state.showGrantMembershipDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("فعال‌سازی یا اعطای مستقیم اشتراک برای کاربر")
                }
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "ALL" to "همه (${memberships.size})",
                        "HOUSE" to "خانه‌ها",
                        "CLUB" to "کلوب‌ها",
                        "PENDING" to "در انتظار تأیید",
                        "ACTIVE" to "فعال",
                        "EXPIRED" to "منقضی"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = state.membershipFilter == key,
                            onClick = { state.membershipFilter = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("admin_mem_filter_$key")
                        )
                    }
                }
            }
            val filteredMemberships = memberships.filter { mem ->
                val eff = mem.effectiveStatus()
                when (state.membershipFilter) {
                    "HOUSE" -> mem.targetType.equals("HOUSE", true)
                    "CLUB" -> mem.targetType.equals("CLUB", true)
                    "PENDING" -> eff == "PENDING_APPROVAL" || eff == "PENDING_PAYMENT"
                    "ACTIVE" -> eff == "ACTIVE"
                    "EXPIRED" -> eff == "EXPIRED"
                    else -> true
                }
            }
            if (filteredMemberships.isEmpty()) {
                item {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                        Text(
                            text = if (memberships.isEmpty()) "هنوز درخواست یا عضویت اشتراکی ثبت نشده است." else "موردی مطابق فیلتر انتخاب‌شده یافت نشد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkBrown,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(filteredMemberships, key = { "admin_mem_${it.id}" }) { mem ->
                    BetmoLuxuryGlassCard(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("admin_space_mem_${mem.id}")
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${mem.userName.ifBlank { mem.userId }} • ${mem.targetTitle}", style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${if (mem.targetType == "HOUSE") "خانه ساز" else "کلوب"} | تلفن: ${mem.phone.ifBlank { "—" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepGold
                                    )
                                }
                                SpaceMembershipStatusPill(membership = mem)
                            }
                            if (mem.paymentReference.isNotBlank()) {
                                Text("شماره پیگیری پرداخت: ${mem.paymentReference}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                            }
                            if (mem.expiresAtEpochMs > 0L) {
                                Text(
                                    text = "تاریخ انقضا: ${JalaliCalendar.formatEpochJalaliDate(mem.expiresAtEpochMs)} (${mem.remainingDays()} روز مانده)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TraditionalJade
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { state.reviewingMembership = mem },
                                    border = BorderStroke(1.dp, DeepGold),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("مدیریت / تأیید / تمدید عضویت", color = DarkBrown)
                                }
                                if (onDeleteSpaceMembership != null) {
                                    IconButton(
                                        onClick = { onDeleteSpaceMembership(mem.id) },
                                        modifier = Modifier.testTag("admin_delete_mem_${mem.id}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف عضویت", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        "EXEC_REQUESTS" -> {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "ALL" to "همه (${execRequests.size})",
                            "EXECUTION" to "درخواست‌های اجرایی (${execRequests.count { !it.requestKind.equals("MUSIC_IDEA", true) }})",
                            "MUSIC_IDEA" to "پیشنهادهای موسیقایی (${execRequests.count { it.requestKind.equals("MUSIC_IDEA", true) }})"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = state.execRequestKindFilter == key,
                                onClick = { state.execRequestKindFilter = key },
                                label = { Text(label) },
                                modifier = Modifier.testTag("admin_exec_kind_$key")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = state.execRequestClubFilter == "ALL",
                            onClick = { state.execRequestClubFilter = "ALL" },
                            label = { Text("همه کلوب‌ها") },
                            modifier = Modifier.testTag("admin_exec_club_ALL")
                        )
                        clubs.forEach { club ->
                            FilterChip(
                                selected = state.execRequestClubFilter == club.id,
                                onClick = { state.execRequestClubFilter = club.id },
                                label = { Text(club.name) },
                                modifier = Modifier.testTag("admin_exec_club_${club.id}")
                            )
                        }
                    }
                }
            }
            val filteredRequests = execRequests.filter { req ->
                val kindOk = when (state.execRequestKindFilter) {
                    "EXECUTION" -> !req.requestKind.equals("MUSIC_IDEA", true)
                    "MUSIC_IDEA" -> req.requestKind.equals("MUSIC_IDEA", true)
                    else -> true
                }
                val clubOk = state.execRequestClubFilter == "ALL" || req.clubId == state.execRequestClubFilter
                kindOk && clubOk
            }
            if (filteredRequests.isEmpty()) {
                item {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                        Text(
                            text = if (execRequests.isEmpty()) {
                                "هنوز درخواست اجرا یا پیشنهاد موسیقایی از سوی اعضای کلوب‌ها ثبت نشده است."
                            } else {
                                "درخواست یا پیشنهادی با فیلترهای انتخاب‌شده یافت نشد."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkBrown,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(filteredRequests, key = { "admin_creq_${it.id}" }) { req ->
                    val isIdea = req.requestKind.equals("MUSIC_IDEA", true)
                    BetmoLuxuryGlassCard(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("admin_exec_req_card_${req.id}")
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(req.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(req.statusTitleFa(), style = MaterialTheme.typography.labelMedium, color = DeepGold, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "${if (isIdea) "پیشنهاد موسیقایی" else "درخواست اجرا"} • ${req.clubTitle} • ${req.userName} (${req.phone.ifBlank { "—" }})",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.78f)
                            )
                            if (req.stageNumber() > 0) {
                                Text(
                                    text = "مرحله ${JalaliCalendar.toPersianDigits(req.stageNumber().toString())} از ۹: ${req.statusTitleFa()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TraditionalJade,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (req.ensembleName.isNotBlank() || req.groupMembersSummary.isNotBlank()) {
                                Text(
                                    text = listOf(req.ensembleName, req.groupMembersSummary).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepGold
                                )
                            }
                            if (req.description.isNotBlank()) {
                                Text(req.description, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                            }
                            if (req.hallAssignment.isNotBlank() || req.scheduledDateTimeText.isNotBlank()) {
                                Text(
                                    text = "تالار: ${req.hallAssignment.ifBlank { "—" }} | زمان: ${req.scheduledDateTimeText.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown.copy(alpha = 0.85f)
                                )
                            }
                            if (req.needsFilming) {
                                Text("نیاز به فیلم‌برداری و ضبط دارد • تجهیزات: ${req.equipmentNeeds.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { state.reviewingExecRequest = req },
                                    border = BorderStroke(1.dp, DeepGold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("admin_review_exec_${req.id}")
                                ) {
                                    Text("مراحل ۹گانه و پشتیبانی", color = DarkBrown)
                                }
                                if (!isIdea) {
                                    Button(
                                        onClick = { state.publishingExecVideo = req },
                                        colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = GoldLight),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_publish_exec_video_${req.id}")
                                    ) {
                                        Text("انتشار فیلم در آرشیو")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        "PIECE_PROPOSALS" -> {
            if (pieceProposals.isEmpty()) {
                item {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                        Text(
                            text = "هنوز پیشنهاد قطعه یا فراخوان هم‌نوازی ثبت نشده است.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkBrown,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(pieceProposals, key = { "admin_prop_${it.id}" }) { prop ->
                    BetmoLuxuryGlassCard(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("admin_proposal_card_${prop.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("${prop.pieceTitle} (${prop.statusTitleFa()})", style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                                Text("${prop.spaceTitle} • پیشنهاددهنده: ${prop.proposerName}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                if (prop.neededInstruments.isNotEmpty()) {
                                    Text("سازها: ${prop.neededInstruments.joinToString("، ")} • علاقه‌مندان: ${prop.interestedUserIds.size}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                                }
                            }
                            if (onDeletePieceProposal != null) {
                                IconButton(
                                    onClick = { onDeletePieceProposal(prop.id) },
                                    modifier = Modifier.testTag("admin_delete_proposal_${prop.id}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف پیشنهاد", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        "ARCHIVE_COMMENTS" -> {
            if (archiveComments.isEmpty()) {
                item {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                        Text(
                            text = "هنوز نظری برای فیلم‌های آرشیو کلوب‌ها ثبت نشده است.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkBrown,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(archiveComments, key = { "admin_acomment_${it.id}" }) { comment ->
                    BetmoLuxuryGlassCard(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("admin_archive_comment_${comment.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("${comment.userName} • ${comment.createdAtText}", style = MaterialTheme.typography.labelSmall, color = DeepGold, fontWeight = FontWeight.Bold)
                                Text(comment.body, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                                Text("پسند: ${comment.likedByUserIds.size}${if (comment.parentCommentId.isNotBlank()) " • پاسخ به نظر" else ""}", style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
                            }
                            if (onDeleteArchiveComment != null) {
                                IconButton(
                                    onClick = { onDeleteArchiveComment(comment.id) },
                                    modifier = Modifier.testTag("admin_delete_comment_${comment.id}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف نظر", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        else -> {
            item {
                Surface(
                    color = FestivalAmber.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "توجه: زیرساخت تالارها و بنرهای اجرا آماده ثبت و ویرایش توسط مدیریت است؛ اما نمایش تالارها در بخش عمومی کاربران تا زمان اعلام و فعال‌سازی نهایی مدیریت پنهان می‌ماند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            item {
                Button(
                    onClick = {
                        state.editingHallBanner = null
                        state.showHallBannerDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("افزودن رکورد زیرساخت تالار")
                }
            }
            items(hallBanners, key = { "admin_hbanner_${it.id}" }) { banner ->
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(banner.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${banner.eventDateTimeText.ifBlank { "بدون تاریخ" }} | ${if (banner.active) "آماده انتشار" else "پیش‌نویس"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold
                            )
                            if (banner.address.isNotBlank()) {
                                Text(banner.address, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                            }
                        }
                        Row {
                            IconButton(onClick = {
                                state.editingHallBanner = banner
                                state.showHallBannerDialog = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = DeepGold)
                            }
                            IconButton(onClick = { onDeleteHallBanner(banner.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSpaceSubscriptionsDialogs(
    state: AdminSpaceSubscriptionsState,
    houses: List<InstrumentHouse>,
    venues: List<Venue>,
    managedUsers: List<AppUser>,
    onSaveHouseConfig: (HouseSubscriptionConfig) -> Unit,
    onSaveClubConfig: (ClubSubscriptionConfig) -> Unit,
    onUpdateMembershipStatus: (membershipId: String, newStatus: String, durationDays: Int, adminNote: String) -> Unit,
    onGrantMembership: (
        targetType: String,
        targetId: String,
        targetTitle: String,
        userId: String,
        userName: String,
        phone: String,
        durationDays: Int,
        adminNote: String
    ) -> Unit,
    onUpdateExecRequestStatus: (requestId: String, status: String, adminNote: String) -> Unit,
    onSaveHallBanner: (ManagedHallBanner) -> Unit,
    onUpdateExecRequestWorkflow: ((
        requestId: String,
        status: String,
        adminNote: String,
        trainingSupportNote: String,
        hallAssignment: String,
        scheduledDateTimeText: String,
        equipmentNeeds: String
    ) -> Unit)? = null,
    onPublishExecRequestVideo: ((
        requestId: String,
        clubId: String,
        clubTitle: String,
        videoTitle: String,
        videoUrl: String,
        performersSummary: String,
        description: String
    ) -> Unit)? = null
) {
    state.editingHouseConfig?.let { (house, initial) ->
        var fee by remember(house.id) { mutableStateOf(initial.monthlyFeeText) }
        var card by remember(house.id) { mutableStateOf(initial.cardNumber) }
        var accountHolder by remember(house.id) { mutableStateOf(initial.accountHolderName) }
        var contactMethod by remember(house.id) { mutableStateOf(initial.contactMethod) }
        var days by remember(house.id) { mutableStateOf(initial.durationDays.toString()) }
        var enabled by remember(house.id) { mutableStateOf(initial.subscriptionEnabled) }

        AlertDialog(
            onDismissRequest = { state.editingHouseConfig = null },
            title = { Text("تعرفه عضویت ${house.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fee,
                        onValueChange = { fee = it },
                        label = { Text("مبلغ اشتراک ماهانه") },
                        placeholder = { Text("مثال: ۲۰۰,۰۰۰ تومان") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = card,
                        onValueChange = { card = it },
                        label = { Text("شماره کارت بانکی") },
                        placeholder = { Text("شماره کارت ۱۶ رقمی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = accountHolder,
                        onValueChange = { accountHolder = it },
                        label = { Text("نام صاحب حساب (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = contactMethod,
                        onValueChange = { contactMethod = it },
                        label = { Text("راه ارتباطی / پیگیری (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = days,
                        onValueChange = { days = it.filter { ch -> ch.isDigit() } },
                        label = { Text("مدت اشتراک (روز)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = enabled, onCheckedChange = { enabled = it })
                        Text("پذیرش عضویت اشتراکی فعال باشد", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveHouseConfig(
                        initial.copy(
                            houseId = house.id,
                            monthlyFeeText = fee.trim(),
                            cardNumber = card.trim(),
                            accountHolderName = accountHolder.trim(),
                            contactMethod = contactMethod.trim(),
                            durationDays = days.toIntOrNull()?.coerceIn(1, 365) ?: 30,
                            subscriptionEnabled = enabled
                        )
                    )
                    state.editingHouseConfig = null
                }) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { state.editingHouseConfig = null }) { Text("انصراف") }
            }
        )
    }

    state.editingClubConfig?.let { (club, initial) ->
        var fee by remember(club.id) { mutableStateOf(initial.monthlyFeeText) }
        var card by remember(club.id) { mutableStateOf(initial.cardNumber) }
        var holder by remember(club.id) { mutableStateOf(initial.accountHolderName) }
        var contact by remember(club.id) { mutableStateOf(initial.contactMethod) }
        var capacity by remember(club.id) { mutableStateOf(if (initial.capacityCount > 0) initial.capacityCount.toString() else "") }
        var days by remember(club.id) { mutableStateOf(initial.durationDays.toString()) }
        var active by remember(club.id) { mutableStateOf(initial.active) }

        AlertDialog(
            onDismissRequest = { state.editingClubConfig = null },
            title = { Text("تنظیمات ${club.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = capacity,
                        onValueChange = { capacity = it.filter { ch -> ch.isDigit() } },
                        label = { Text("ظرفیت پذیرش هر نشست (نفر)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fee,
                        onValueChange = { fee = it },
                        label = { Text("مبلغ اشتراک ماهانه") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = card,
                        onValueChange = { card = it },
                        label = { Text("شماره کارت") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = holder,
                        onValueChange = { holder = it },
                        label = { Text("نام صاحب حساب") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = contact,
                        onValueChange = { contact = it },
                        label = { Text("راه ارتباطی / پیگیری") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = days,
                        onValueChange = { days = it.filter { ch -> ch.isDigit() } },
                        label = { Text("مدت اعتبار (روز)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = active, onCheckedChange = { active = it })
                        Text("کلوب در بخش اجراها نمایش داده شود", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveClubConfig(
                        initial.copy(
                            clubId = club.id,
                            monthlyFeeText = fee.trim(),
                            cardNumber = card.trim(),
                            accountHolderName = holder.trim(),
                            contactMethod = contact.trim(),
                            capacityCount = capacity.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                            durationDays = days.toIntOrNull()?.coerceIn(1, 365) ?: 30,
                            active = active
                        )
                    )
                    state.editingClubConfig = null
                }) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { state.editingClubConfig = null }) { Text("انصراف") }
            }
        )
    }

    state.reviewingMembership?.let { mem ->
        var adminNote by remember(mem.id) { mutableStateOf(mem.adminNote) }
        var durationDays by remember(mem.id) { mutableStateOf("30") }

        AlertDialog(
            onDismissRequest = { state.reviewingMembership = null },
            title = { Text("مدیریت عضویت ${mem.userName}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${mem.targetTitle} • وضعیت فعلی: ${mem.statusTitleFa()}", style = MaterialTheme.typography.bodySmall)
                    if (mem.paymentReference.isNotBlank()) {
                        Text("ارجاع پرداخت: ${mem.paymentReference}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                    if (mem.notes.isNotBlank()) {
                        Text("توضیحات کاربر: ${mem.notes}", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(
                        value = durationDays,
                        onValueChange = { durationDays = it.filter { ch -> ch.isDigit() } },
                        label = { Text("مدت فعال‌سازی / تمدید (روز)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = adminNote,
                        onValueChange = { adminNote = it },
                        label = { Text("یادداشت مدیریت") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    HorizontalDivider()
                    val days = durationDays.toIntOrNull()?.coerceIn(1, 365) ?: 30
                    Button(
                        onClick = {
                            onUpdateMembershipStatus(mem.id, "ACTIVE", days, adminNote.trim())
                            state.reviewingMembership = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("تأیید و فعال‌سازی / تمدید ($days روز)") }
                    OutlinedButton(
                        onClick = {
                            onUpdateMembershipStatus(mem.id, "PENDING_APPROVAL", days, adminNote.trim())
                            state.reviewingMembership = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("قرار دادن در انتظار تأیید") }
                    OutlinedButton(
                        onClick = {
                            onUpdateMembershipStatus(mem.id, "EXPIRED", days, adminNote.trim())
                            state.reviewingMembership = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("علامت‌گذاری به‌عنوان منقضی") }
                    OutlinedButton(
                        onClick = {
                            onUpdateMembershipStatus(mem.id, "CANCELLED", days, adminNote.trim())
                            state.reviewingMembership = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("لغو عضویت") }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { state.reviewingMembership = null }) { Text("بستن") }
            }
        )
    }

    if (state.showGrantMembershipDialog) {
        val clubs = venues.filter { it.venueType.equals("CLUB", true) }
        var targetType by remember { mutableStateOf("HOUSE") }
        var selectedTargetId by remember { mutableStateOf(houses.firstOrNull()?.id.orEmpty()) }
        var userId by remember { mutableStateOf(managedUsers.firstOrNull()?.let { it.userId.ifBlank { it.id } }.orEmpty()) }
        var userName by remember { mutableStateOf(managedUsers.firstOrNull()?.name.orEmpty()) }
        var phone by remember { mutableStateOf(managedUsers.firstOrNull()?.phone.orEmpty()) }
        var days by remember { mutableStateOf("30") }
        var note by remember { mutableStateOf("فعال‌سازی مستقیم توسط مدیریت") }

        AlertDialog(
            onDismissRequest = { state.showGrantMembershipDialog = false },
            title = { Text("اعطای مستقیم اشتراک", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = targetType == "HOUSE",
                            onClick = {
                                targetType = "HOUSE"
                                selectedTargetId = houses.firstOrNull()?.id.orEmpty()
                            },
                            label = { Text("خانه ساز") }
                        )
                        FilterChip(
                            selected = targetType == "CLUB",
                            onClick = {
                                targetType = "CLUB"
                                selectedTargetId = clubs.firstOrNull()?.id.orEmpty()
                            },
                            label = { Text("کلوب") }
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (targetType == "HOUSE") {
                            houses.forEach { h ->
                                FilterChip(
                                    selected = selectedTargetId == h.id,
                                    onClick = { selectedTargetId = h.id },
                                    label = { Text(h.name) }
                                )
                            }
                        } else {
                            clubs.forEach { c ->
                                FilterChip(
                                    selected = selectedTargetId == c.id,
                                    onClick = { selectedTargetId = c.id },
                                    label = { Text(c.name) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = userId,
                        onValueChange = { userId = it },
                        label = { Text("شناسه کاربر (userId)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = userName,
                        onValueChange = { userName = it },
                        label = { Text("نام کاربر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("تلفن") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = days,
                        onValueChange = { days = it.filter { ch -> ch.isDigit() } },
                        label = { Text("مدت اعتبار (روز)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("توضیح مدیریت") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val title = if (targetType == "HOUSE") {
                            houses.firstOrNull { it.id == selectedTargetId }?.name ?: selectedTargetId
                        } else {
                            clubs.firstOrNull { it.id == selectedTargetId }?.name ?: selectedTargetId
                        }
                        if (selectedTargetId.isNotBlank() && (userId.isNotBlank() || userName.isNotBlank())) {
                            onGrantMembership(
                                targetType,
                                selectedTargetId,
                                title,
                                userId.trim().ifBlank { phone.trim() },
                                userName.trim().ifBlank { userId.trim() },
                                phone.trim(),
                                days.toIntOrNull()?.coerceIn(1, 365) ?: 30,
                                note.trim()
                            )
                            state.showGrantMembershipDialog = false
                        }
                    }
                ) { Text("فعال‌سازی اشتراک") }
            },
            dismissButton = {
                TextButton(onClick = { state.showGrantMembershipDialog = false }) { Text("انصراف") }
            }
        )
    }

    state.reviewingExecRequest?.let { req ->
        var status by remember(req.id) { mutableStateOf(req.status) }
        var note by remember(req.id) { mutableStateOf(req.adminNote) }
        var trainingNote by remember(req.id) { mutableStateOf(req.trainingSupportNote) }
        var hallAssignment by remember(req.id) { mutableStateOf(req.hallAssignment) }
        var scheduledDate by remember(req.id) { mutableStateOf(req.scheduledDateTimeText) }
        var equipmentNeeds by remember(req.id) { mutableStateOf(req.equipmentNeeds) }

        val stageChips = ClubPerformanceWorkflow.nineStages.map { it.key to it.labelFa } + listOf(
            "NEEDS_INFO" to "درخواست تکمیل اطلاعات",
            "REJECTED" to "ردشده"
        )

        AlertDialog(
            onDismissRequest = { state.reviewingExecRequest = null },
            modifier = Modifier.testTag("admin_exec_workflow_dialog"),
            title = { Text("مدیریت ۹ مرحله‌ای: ${req.title}", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("${req.clubTitle} • ${req.userName}", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                    stageChips.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { (st, lbl) ->
                                FilterChip(
                                    selected = status.equals(st, ignoreCase = true),
                                    onClick = { status = st },
                                    label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.weight(1f).testTag("admin_exec_stage_chip_$st")
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    OutlinedTextField(
                        value = trainingNote,
                        onValueChange = { trainingNote = it },
                        label = { Text("یادداشت آموزش و آماده‌سازی تیم MOK") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("admin_exec_training_input")
                    )
                    OutlinedTextField(
                        value = equipmentNeeds,
                        onValueChange = { equipmentNeeds = it },
                        label = { Text("وضعیت تجهیزات صوتی و فنی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_exec_equipment_input")
                    )
                    OutlinedTextField(
                        value = hallAssignment,
                        onValueChange = { hallAssignment = it },
                        label = { Text("نام تالار / محل برگزاری") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_exec_hall_input")
                    )
                    OutlinedTextField(
                        value = scheduledDate,
                        onValueChange = { scheduledDate = it },
                        label = { Text("تاریخ و ساعت تعیین‌شده اجرا") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_exec_schedule_input")
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("پاسخ و توضیح مدیریت به گروه") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("admin_exec_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onUpdateExecRequestWorkflow != null) {
                            onUpdateExecRequestWorkflow(
                                req.id,
                                status,
                                note.trim(),
                                trainingNote.trim(),
                                hallAssignment.trim(),
                                scheduledDate.trim(),
                                equipmentNeeds.trim()
                            )
                        } else {
                            onUpdateExecRequestStatus(req.id, status, note.trim())
                        }
                        state.reviewingExecRequest = null
                    },
                    modifier = Modifier.testTag("admin_exec_save_workflow_btn")
                ) { Text("ذخیره مرحله و پشتیبانی") }
            },
            dismissButton = {
                TextButton(onClick = { state.reviewingExecRequest = null }) { Text("انصراف") }
            }
        )
    }

    state.publishingExecVideo?.let { req ->
        var videoTitle by remember(req.id) { mutableStateOf("فیلم اجرای ${req.title}") }
        var videoUrl by remember(req.id) { mutableStateOf(req.publishedVideoUrl) }
        var performers by remember(req.id) {
            mutableStateOf(listOf(req.ensembleName, req.groupMembersSummary).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { req.userName })
        }
        var description by remember(req.id) { mutableStateOf(req.description) }

        AlertDialog(
            onDismissRequest = { state.publishingExecVideo = null },
            modifier = Modifier.testTag("admin_publish_video_dialog"),
            title = { Text("انتشار فیلم در آرشیو ${req.clubTitle}", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = videoTitle,
                        onValueChange = { videoTitle = it },
                        label = { Text("عنوان ویدئوی اجرا *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_publish_video_title")
                    )
                    OutlinedTextField(
                        value = videoUrl,
                        onValueChange = { videoUrl = it },
                        label = { Text("نشانی پخش فیلم (https://...) *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_publish_video_url")
                    )
                    OutlinedTextField(
                        value = performers,
                        onValueChange = { performers = it },
                        label = { Text("نام گروه و اعضای اجراکننده") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("توضیحات اجرا") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (videoTitle.trim().length >= 2 && videoUrl.trim().isNotBlank() && onPublishExecRequestVideo != null) {
                            onPublishExecRequestVideo(
                                req.id,
                                req.clubId,
                                req.clubTitle,
                                videoTitle.trim(),
                                videoUrl.trim(),
                                performers.trim(),
                                description.trim()
                            )
                            state.publishingExecVideo = null
                        }
                    },
                    enabled = videoTitle.trim().length >= 2 && videoUrl.trim().isNotBlank(),
                    modifier = Modifier.testTag("admin_publish_video_confirm_btn")
                ) { Text("انتشار در آرشیو کلوب") }
            },
            dismissButton = {
                TextButton(onClick = { state.publishingExecVideo = null }) { Text("انصراف") }
            }
        )
    }

    if (state.showHallBannerDialog) {
        val initial = state.editingHallBanner ?: ManagedHallBanner()
        var title by remember(initial.id) { mutableStateOf(initial.title) }
        var bannerUrl by remember(initial.id) { mutableStateOf(initial.bannerImageUrl) }
        var dateText by remember(initial.id) { mutableStateOf(initial.eventDateTimeText) }
        var address by remember(initial.id) { mutableStateOf(initial.address) }
        var ticketUrl by remember(initial.id) { mutableStateOf(initial.ticketUrl) }
        var desc by remember(initial.id) { mutableStateOf(initial.description) }
        var active by remember(initial.id) { mutableStateOf(initial.active) }

        AlertDialog(
            onDismissRequest = { state.showHallBannerDialog = false },
            title = { Text(if (initial.id.isBlank()) "افزودن زیرساخت تالار" else "ویرایش زیرساخت تالار", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان تالار / برنامه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bannerUrl, onValueChange = { bannerUrl = it }, label = { Text("لینک بنر تالار") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { Text("تاریخ و زمان رویداد") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("نشانی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ticketUrl, onValueChange = { ticketUrl = it }, label = { Text("لینک خرید بلیت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("توضیحات") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = active, onCheckedChange = { active = it })
                        Text("آماده انتشار در آینده", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSaveHallBanner(
                                initial.copy(
                                    id = initial.id.ifBlank { "hall_${System.currentTimeMillis()}" },
                                    title = title.trim(),
                                    bannerImageUrl = bannerUrl.trim(),
                                    eventDateTimeText = dateText.trim(),
                                    address = address.trim(),
                                    ticketUrl = ticketUrl.trim(),
                                    description = desc.trim(),
                                    active = active
                                )
                            )
                            state.showHallBannerDialog = false
                        }
                    }
                ) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { state.showHallBannerDialog = false }) { Text("انصراف") }
            }
        )
    }
}
