package com.example.ui.screens

import com.example.ui.cms.MokText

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
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.draw.alpha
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
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar

@Stable
class AdminSpaceSubscriptionsState {
    var activeSubTab by mutableStateOf("MEMBERSHIPS")
    var membershipFilter by mutableStateOf("ALL") // ALL, HOUSE, CLUB, PENDING, ACTIVE, REJECTED
    var execRequestKindFilter by mutableStateOf("ALL") // ALL, EXECUTION, MUSIC_IDEA
    var execRequestClubFilter by mutableStateOf("ALL") // ALL or clubId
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
                "MEMBERSHIPS" to "اعضای خانه‌ها و کلوب‌ها (${memberships.size})",
                "CLUBS_CFG" to "نمایش کلوب‌ها (${clubs.size})",
                "EXEC_REQUESTS" to "درخواست‌های اجرا (${execRequests.size})",
                "PIECE_PROPOSALS" to "پیشنهاد قطعات (${pieceProposals.size})",
                "ARCHIVE_COMMENTS" to "نظرات آرشیو (${archiveComments.size})",
                "HALLS_INFRA" to "زیرساخت تالارها (${hallBanners.size})"
            ).forEach { (key, title) ->
                FilterChip(
                    selected = state.activeSubTab == key,
                    onClick = { state.activeSubTab = key },
                    label = { MokText(title) },
                    modifier = Modifier.testTag("admin_space_subtab_$key")
                )
            }
        }
    }

    when (state.activeSubTab) {

        "CLUBS_CFG" -> {
            items(clubs, key = { "admin_ccfg_${it.id}" }) { club ->
                val cfg = clubConfigs.firstOrNull { it.clubId == club.id }
                    ?: ClubSubscriptionConfig(clubId = club.id)
                BetmoLuxuryGlassCard(
                    shape = RoundedCornerShape(16.dp),
                    sectionId = "ADMIN",
                    cardId = "admin_capacity_card"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            MokText(club.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                            MokText(
                                text = "عضویت: آزاد و نامحدود",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown.copy(alpha = 0.8f)
                            )
                            MokText(
                                text = "وضعیت نمایش: ${if (cfg.active) "فعال در بخش اجراها" else "پنهان"}",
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
                    MokText("فعال‌سازی یا اعطای مستقیم عضویت برای کاربر")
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
                        "REJECTED" to "ردشده / لغوشده"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = state.membershipFilter == key,
                            onClick = { state.membershipFilter = key },
                            label = { MokText(label) },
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
                    "PENDING" -> eff == "PENDING_APPROVAL"
                    "ACTIVE" -> eff == "ACTIVE"
                    "REJECTED" -> eff == "REJECTED" || eff == "REVOKED" || eff == "CANCELLED"
                    else -> true
                }
            }
            if (filteredMemberships.isEmpty()) {
                item {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                        MokText(
                            text = if (memberships.isEmpty()) "هنوز درخواست یا عضویتی برای خانه‌ها و کلوب‌ها ثبت نشده است." else "موردی مطابق فیلتر انتخاب‌شده یافت نشد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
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
                                    MokText("${mem.userName.ifBlank { mem.userId }} • ${mem.targetTitle}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                    MokText(
                                        text = "${if (mem.targetType == "HOUSE") "خانه ساز" else "کلوب"} | تلفن: ${mem.phone.ifBlank { "—" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepGold
                                    )
                                }
                                SpaceMembershipStatusPill(membership = mem)
                            }
                            if (mem.notes.isNotBlank()) {
                                MokText("توضیحات کاربر: ${mem.notes}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { state.reviewingMembership = mem },
                                    border = BorderStroke(1.dp, DeepGold),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    MokText("بررسی / تأیید / رد درخواست", color = TextPrimary)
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
                                label = { MokText(label) },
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
                            label = { MokText("همه کلوب‌ها") },
                            modifier = Modifier.testTag("admin_exec_club_ALL")
                        )
                        clubs.forEach { club ->
                            FilterChip(
                                selected = state.execRequestClubFilter == club.id,
                                onClick = { state.execRequestClubFilter = club.id },
                                label = { MokText(club.name) },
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
                        MokText(
                            text = if (execRequests.isEmpty()) {
                                "هنوز درخواست اجرا یا پیشنهاد موسیقایی از سوی اعضای کلوب‌ها ثبت نشده است."
                            } else {
                                "درخواست یا پیشنهادی با فیلترهای انتخاب‌شده یافت نشد."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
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
                                MokText(req.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal, modifier = Modifier.weight(1f))
                                MokText(req.statusTitleFa(), style = MaterialTheme.typography.labelMedium, color = DeepGold, fontWeight = FontWeight.Normal)
                            }
                            MokText(
                                text = "${if (isIdea) "پیشنهاد موسیقایی" else "درخواست اجرا"} • ${req.clubTitle} • ${req.userName} (${req.phone.ifBlank { "—" }})",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.78f)
                            )
                            if (req.stageNumber() > 0) {
                                MokText(
                                    text = "مرحله ${JalaliCalendar.toPersianDigits(req.stageNumber().toString())} از ۹: ${req.statusTitleFa()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TraditionalJade,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            if (req.ensembleName.isNotBlank() || req.groupMembersSummary.isNotBlank()) {
                                MokText(
                                    text = listOf(req.ensembleName, req.groupMembersSummary).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepGold
                                )
                            }
                            if (req.description.isNotBlank()) {
                                MokText(req.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            if (req.hallAssignment.isNotBlank() || req.scheduledDateTimeText.isNotBlank()) {
                                MokText(
                                    text = "تالار: ${req.hallAssignment.ifBlank { "—" }} | زمان: ${req.scheduledDateTimeText.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown.copy(alpha = 0.85f)
                                )
                            }
                            if (req.needsFilming) {
                                MokText("نیاز به فیلم‌برداری و ضبط دارد • تجهیزات: ${req.equipmentNeeds.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { state.reviewingExecRequest = req },
                                    border = BorderStroke(1.dp, DeepGold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("admin_review_exec_${req.id}")
                                ) {
                                    MokText("مراحل ۹گانه و پشتیبانی", color = TextPrimary)
                                }
                                if (!isIdea) {
                                    Button(
                                        onClick = { state.publishingExecVideo = req },
                                        colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = GoldLight),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_publish_exec_video_${req.id}")
                                    ) {
                                        MokText("انتشار فیلم در آرشیو")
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
                        MokText(
                            text = "هنوز پیشنهاد قطعه یا فراخوان هم‌نوازی ثبت نشده است.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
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
                                MokText("${prop.pieceTitle} (${prop.statusTitleFa()})", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                MokText("${prop.spaceTitle} • پیشنهاددهنده: ${prop.proposerName}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                if (prop.neededInstruments.isNotEmpty()) {
                                    MokText("سازها: ${prop.neededInstruments.joinToString("، ")} • علاقه‌مندان: ${prop.interestedUserIds.size}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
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
                        MokText(
                            text = "هنوز نظری برای فیلم‌های آرشیو کلوب‌ها ثبت نشده است.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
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
                                MokText("${comment.userName} • ${comment.createdAtText}", style = MaterialTheme.typography.labelSmall, color = DeepGold, fontWeight = FontWeight.Normal)
                                MokText(comment.body, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                MokText("پسند: ${comment.likedByUserIds.size}${if (comment.parentCommentId.isNotBlank()) " • پاسخ به نظر" else ""}", style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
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
                    MokText(
                        text = "توجه: زیرساخت تالارها و بنرهای اجرا آماده ثبت و ویرایش توسط مدیریت است؛ اما نمایش تالارها در بخش عمومی کاربران تا زمان اعلام و فعال‌سازی نهایی مدیریت پنهان می‌ماند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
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
                    MokText("افزودن رکورد زیرساخت تالار")
                }
            }
            items(hallBanners, key = { "admin_hbanner_${it.id}" }) { banner ->
                val cmsConfig = com.example.ui.cms.LocalMokCmsConfig.current
                val cmsEditor = com.example.ui.cms.LocalMokCmsAdminEditor.current
                val bannerVisId = "hall_banner_${banner.id}"
                val isBannerHidden = cmsConfig.isHidden(bannerVisId) || !banner.active
                BetmoLuxuryGlassCard(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.alpha(if (isBannerHidden) 0.50f else 1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            MokText(banner.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                            MokText(
                                text = "${banner.eventDateTimeText.ifBlank { "بدون تاریخ" }} | ${if (isBannerHidden) "مخفی از کاربران" else if (banner.active) "آماده انتشار" else "پیش‌نویس"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isBannerHidden) MaterialTheme.colorScheme.error else DeepGold
                            )
                            if (banner.address.isNotBlank()) {
                                MokText(banner.address, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                        Row {
                            IconButton(onClick = {
                                state.editingHallBanner = banner
                                state.showHallBannerDialog = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = DeepGold)
                            }
                            IconButton(
                                onClick = { cmsEditor.onToggleVisibility(bannerVisId, banner.title) },
                                modifier = Modifier.testTag("admin_hbanner_eye_${banner.id}")
                            ) {
                                Icon(
                                    imageVector = if (isBannerHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (isBannerHidden) "نمایان کردن تالار" else "مخفی کردن تالار",
                                    tint = if (isBannerHidden) MaterialTheme.colorScheme.error else DarkBrown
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
fun AdminSpaceSubscriptionsDialogs(
    state: AdminSpaceSubscriptionsState,
    houses: List<InstrumentHouse>,
    venues: List<Venue>,
    managedUsers: List<AppUser>,
    onSaveClubConfig: (ClubSubscriptionConfig) -> Unit,
    onUpdateMembershipStatus: (membershipId: String, newStatus: String, adminNote: String) -> Unit,
    onGrantMembership: (
        targetType: String,
        targetId: String,
        targetTitle: String,
        userId: String,
        userName: String,
        phone: String,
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
    state.editingClubConfig?.let { (club, initial) ->
        var active by remember(club.id) { mutableStateOf(initial.active) }

        AlertDialog(
            onDismissRequest = { state.editingClubConfig = null },
            title = { MokText("تنظیمات ${club.name}", fontWeight = FontWeight.Normal) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = active, onCheckedChange = { active = it })
                        MokText("کلوب در بخش اجراها نمایش داده شود", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveClubConfig(
                        initial.copy(
                            clubId = club.id,
                            capacityCount = 0,
                            active = active
                        )
                    )
                    state.editingClubConfig = null
                }) { MokText("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { state.editingClubConfig = null }) { MokText("انصراف") }
            }
        )
    }

    state.reviewingMembership?.let { mem ->
        var adminNote by remember(mem.id) { mutableStateOf(mem.adminNote) }

        AlertDialog(
            onDismissRequest = { state.reviewingMembership = null },
            title = { MokText("مدیریت عضویت ${mem.userName}", fontWeight = FontWeight.Normal) },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText("${mem.targetTitle} • وضعیت فعلی: ${mem.statusTitleFa()}", style = MaterialTheme.typography.bodySmall)
                    if (mem.notes.isNotBlank()) {
                        MokText("توضیحات کاربر: ${mem.notes}", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(
                        value = adminNote,
                        onValueChange = { adminNote = it },
                        label = { MokText("یادداشت مدیریت") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    HorizontalDivider()
                    Button(
                        onClick = {
                            onUpdateMembershipStatus(mem.id, "ACTIVE", adminNote.trim())
                            state.reviewingMembership = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade),
                        modifier = Modifier.fillMaxWidth().testTag("admin_space_approve_btn")
                    ) { MokText("تأیید درخواست") }
                    OutlinedButton(
                        onClick = {
                            onUpdateMembershipStatus(mem.id, "REJECTED", adminNote.trim())
                            state.reviewingMembership = null
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_space_reject_btn")
                    ) { MokText("رد درخواست") }
                    OutlinedButton(
                        onClick = {
                            onUpdateMembershipStatus(mem.id, "PENDING_APPROVAL", adminNote.trim())
                            state.reviewingMembership = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { MokText("قرار دادن در انتظار تأیید") }
                    OutlinedButton(
                        onClick = {
                            onUpdateMembershipStatus(mem.id, "CANCELLED", adminNote.trim())
                            state.reviewingMembership = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { MokText("لغو عضویت") }
                }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { state.reviewingMembership = null }) { MokText("بستن") }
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
        var note by remember { mutableStateOf("فعال‌سازی مستقیم توسط مدیریت") }

        AlertDialog(
            onDismissRequest = { state.showGrantMembershipDialog = false },
            title = { MokText("اعطای مستقیم عضویت", fontWeight = FontWeight.Normal) },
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
                            label = { MokText("خانه ساز") }
                        )
                        FilterChip(
                            selected = targetType == "CLUB",
                            onClick = {
                                targetType = "CLUB"
                                selectedTargetId = clubs.firstOrNull()?.id.orEmpty()
                            },
                            label = { MokText("کلوب") }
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
                                    label = { MokText(h.name) }
                                )
                            }
                        } else {
                            clubs.forEach { c ->
                                FilterChip(
                                    selected = selectedTargetId == c.id,
                                    onClick = { selectedTargetId = c.id },
                                    label = { MokText(c.name) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = userId,
                        onValueChange = { userId = it },
                        label = { MokText("شناسه کاربر (userId)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = userName,
                        onValueChange = { userName = it },
                        label = { MokText("نام کاربر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { MokText("تلفن") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { MokText("توضیح مدیریت") },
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
                                note.trim()
                            )
                            state.showGrantMembershipDialog = false
                        }
                    }
                ) { MokText("فعال‌سازی عضویت") }
            },
            dismissButton = {
                TextButton(onClick = { state.showGrantMembershipDialog = false }) { MokText("انصراف") }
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
            title = { MokText("مدیریت ۹ مرحله‌ای: ${req.title}", fontWeight = FontWeight.Normal) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MokText("${req.clubTitle} • ${req.userName}", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                    stageChips.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { (st, lbl) ->
                                FilterChip(
                                    selected = status.equals(st, ignoreCase = true),
                                    onClick = { status = st },
                                    label = { MokText(lbl, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.weight(1f).testTag("admin_exec_stage_chip_$st")
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    OutlinedTextField(
                        value = trainingNote,
                        onValueChange = { trainingNote = it },
                        label = { MokText("یادداشت آموزش و آماده‌سازی تیم MOK") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("admin_exec_training_input")
                    )
                    OutlinedTextField(
                        value = equipmentNeeds,
                        onValueChange = { equipmentNeeds = it },
                        label = { MokText("وضعیت تجهیزات صوتی و فنی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_exec_equipment_input")
                    )
                    OutlinedTextField(
                        value = hallAssignment,
                        onValueChange = { hallAssignment = it },
                        label = { MokText("نام تالار / محل برگزاری") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_exec_hall_input")
                    )
                    OutlinedTextField(
                        value = scheduledDate,
                        onValueChange = { scheduledDate = it },
                        label = { MokText("تاریخ و ساعت تعیین‌شده اجرا") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_exec_schedule_input")
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { MokText("پاسخ و توضیح مدیریت به گروه") },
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
                ) { MokText("ذخیره مرحله و پشتیبانی") }
            },
            dismissButton = {
                TextButton(onClick = { state.reviewingExecRequest = null }) { MokText("انصراف") }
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
            title = { MokText("انتشار فیلم در آرشیو ${req.clubTitle}", fontWeight = FontWeight.Normal) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = videoTitle,
                        onValueChange = { videoTitle = it },
                        label = { MokText("عنوان ویدئوی اجرا *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_publish_video_title")
                    )
                    OutlinedTextField(
                        value = videoUrl,
                        onValueChange = { videoUrl = it },
                        label = { MokText("نشانی پخش فیلم (https://...) *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_publish_video_url")
                    )
                    OutlinedTextField(
                        value = performers,
                        onValueChange = { performers = it },
                        label = { MokText("نام گروه و اعضای اجراکننده") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { MokText("توضیحات اجرا") },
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
                ) { MokText("انتشار در آرشیو کلوب") }
            },
            dismissButton = {
                TextButton(onClick = { state.publishingExecVideo = null }) { MokText("انصراف") }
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
            title = { MokText(if (initial.id.isBlank()) "افزودن زیرساخت تالار" else "ویرایش زیرساخت تالار", fontWeight = FontWeight.Normal) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان تالار / برنامه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bannerUrl, onValueChange = { bannerUrl = it }, label = { MokText("لینک بنر تالار") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { MokText("تاریخ و زمان رویداد") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { MokText("نشانی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ticketUrl, onValueChange = { ticketUrl = it }, label = { MokText("لینک خرید بلیت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { MokText("توضیحات") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = active, onCheckedChange = { active = it })
                        MokText("آماده انتشار در آینده", style = MaterialTheme.typography.bodySmall)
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
                ) { MokText("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { state.showHallBannerDialog = false }) { MokText("انصراف") }
            }
        )
    }
}
