package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MenuOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAnalyticsReport
import com.example.data.model.AdminCenterCategoryKey
import com.example.data.model.AdminCenterNavDestination
import com.example.data.model.SectionType
import com.example.data.model.UnifiedStructureItem
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.MokAdminPalette
import com.example.util.JalaliCalendar

data class AdminMenuLeafItem(
    val routeId: String,
    val title: String,
    val icon: ImageVector,
    val destination: AdminCenterNavDestination,
    val badgeCount: Int = 0,
    val pendingBadgeCount: Int = 0,
    val indentLevel: Int = 1,
    val children: List<AdminMenuLeafItem> = emptyList()
)

data class AdminMenuCategorySpec(
    val category: AdminCenterCategoryKey,
    val icon: ImageVector,
    val accentColor: Color,
    val totalBadgeCount: Int = 0,
    val pendingBadgeCount: Int = 0,
    val items: List<AdminMenuLeafItem>
)

fun buildAdminCenterMenuTree(
    structures: List<UnifiedStructureItem>,
    analytics: AdminAnalyticsReport,
    totalUsersCount: Int,
    auditLogsCount: Int,
    execRequestsCount: Int,
    pieceProposalsCount: Int,
    commentsCount: Int,
    archiveCount: Int,
    canManageUsers: Boolean,
    canManageStructures: Boolean,
    canManageContent: Boolean,
    hallBannersCount: Int = 0,
    bargRizanVideosCount: Int = 0
): List<AdminMenuCategorySpec> {
    val houses = structures.filter { it.sectionType == SectionType.HOUSE }
    val clubs = structures.filter { it.sectionType == SectionType.CLUB }
    val publicClubs = clubs.filter { it.subCategoryKey.equals("PUBLIC", ignoreCase = true) }
    val specializedClubs = clubs.filterNot { it.subCategoryKey.equals("PUBLIC", ignoreCase = true) }
    val halls = structures.filter { it.sectionType == SectionType.HALL }
    val orgs = structures.filter { it.sectionType == SectionType.ORGANIZATION }

    return buildList {
        // 1. مدیریت کاربران و عضویت‌ها
        add(
            AdminMenuCategorySpec(
                category = AdminCenterCategoryKey.USERS_MEMBERSHIPS,
                icon = Icons.Default.People,
                accentColor = ClassicalNavy,
                totalBadgeCount = analytics.totalMemberships,
                pendingBadgeCount = analytics.pendingMemberships,
                items = buildList {
                    if (canManageUsers) {
                        add(
                            AdminMenuLeafItem(
                                routeId = "CRM_USERS",
                                title = "تمامی کاربران MOK",
                                icon = Icons.Default.Badge,
                                badgeCount = totalUsersCount,
                                destination = AdminCenterNavDestination(
                                    routeId = "CRM_USERS",
                                    category = AdminCenterCategoryKey.USERS_MEMBERSHIPS,
                                    title = "تمامی کاربران MOK"
                                )
                            )
                        )
                    }
                    add(
                        AdminMenuLeafItem(
                            routeId = "MEMBERSHIPS_ALL",
                            title = "همه اعضا",
                            icon = Icons.Default.Groups,
                            badgeCount = analytics.totalMemberships,
                            pendingBadgeCount = analytics.pendingMemberships,
                            destination = AdminCenterNavDestination(
                                routeId = "MEMBERSHIPS_ALL",
                                category = AdminCenterCategoryKey.USERS_MEMBERSHIPS,
                                title = "همه اعضا",
                                membershipFilterStatus = "ALL"
                            )
                        )
                    )
                    add(
                        AdminMenuLeafItem(
                            routeId = "MEMBERSHIPS_PENDING",
                            title = "درخواست‌های عضویت در انتظار بررسی",
                            icon = Icons.Default.HourglassTop,
                            pendingBadgeCount = analytics.pendingMemberships,
                            destination = AdminCenterNavDestination(
                                routeId = "MEMBERSHIPS_PENDING",
                                category = AdminCenterCategoryKey.USERS_MEMBERSHIPS,
                                title = "درخواست‌های عضویت در انتظار بررسی",
                                membershipFilterStatus = "PENDING"
                            )
                        )
                    )
                    add(
                        AdminMenuLeafItem(
                            routeId = "MEMBERSHIPS_ACTIVE",
                            title = "اعضای فعال و تأییدشده",
                            icon = Icons.Default.CheckCircle,
                            badgeCount = analytics.activeMemberships,
                            destination = AdminCenterNavDestination(
                                routeId = "MEMBERSHIPS_ACTIVE",
                                category = AdminCenterCategoryKey.USERS_MEMBERSHIPS,
                                title = "اعضای فعال و تأییدشده",
                                membershipFilterStatus = "ACTIVE"
                            )
                        )
                    )
                    add(
                        AdminMenuLeafItem(
                            routeId = "MEMBERSHIPS_REJECTED",
                            title = "درخواست‌های ردشده",
                            icon = Icons.Default.Block,
                            badgeCount = analytics.rejectedMemberships,
                            destination = AdminCenterNavDestination(
                                routeId = "MEMBERSHIPS_REJECTED",
                                category = AdminCenterCategoryKey.USERS_MEMBERSHIPS,
                                title = "درخواست‌های ردشده",
                                membershipFilterStatus = "REJECTED"
                            )
                        )
                    )
                    add(
                        AdminMenuLeafItem(
                            routeId = "MEMBERSHIPS_REVOKED_EXPIRED",
                            title = "عضویت‌های لغوشده و منقضی‌شده",
                            icon = Icons.Default.History,
                            badgeCount = analytics.expiredMemberships + analytics.revokedMemberships,
                            destination = AdminCenterNavDestination(
                                routeId = "MEMBERSHIPS_REVOKED_EXPIRED",
                                category = AdminCenterCategoryKey.USERS_MEMBERSHIPS,
                                title = "عضویت‌های لغوشده و منقضی‌شده",
                                membershipFilterStatus = "REVOKED_EXPIRED"
                            )
                        )
                    )
                    add(
                        AdminMenuLeafItem(
                            routeId = "MEMBERSHIPS_AUDIT",
                            title = "تاریخچه عضویت‌ها و ممیزی",
                            icon = Icons.Default.History,
                            badgeCount = auditLogsCount,
                            destination = AdminCenterNavDestination(
                                routeId = "MEMBERSHIPS_AUDIT",
                                category = AdminCenterCategoryKey.USERS_MEMBERSHIPS,
                                title = "تاریخچه عضویت‌ها و ممیزی",
                                auditMode = true
                            )
                        )
                    )
                }
            )
        )

        if (canManageStructures) {
            // ۱.۵ مدیریت یکپارچه ظرفیت‌ها
            add(
                AdminMenuCategorySpec(
                    category = AdminCenterCategoryKey.CAPACITY_MGMT,
                    icon = Icons.Default.Tune,
                    accentColor = DeepGold,
                    totalBadgeCount = structures.size,
                    pendingBadgeCount = structures.sumOf { it.pendingRequestsCount },
                    items = listOf(
                        AdminMenuLeafItem(
                            routeId = "CAPACITY_ALL",
                            title = "نمای یکپارچه ظرفیت تمام ساختارها",
                            icon = Icons.Default.Tune,
                            badgeCount = structures.size,
                            pendingBadgeCount = structures.sumOf { it.pendingRequestsCount },
                            destination = AdminCenterNavDestination(
                                routeId = "CAPACITY_ALL",
                                category = AdminCenterCategoryKey.CAPACITY_MGMT,
                                title = "مدیریت یکپارچه ظرفیت‌ها"
                            )
                        ),
                        AdminMenuLeafItem(
                            routeId = "CAPACITY_HOUSES",
                            title = "ظرفیت خانه‌های ساز و آواز",
                            icon = Icons.Default.LibraryMusic,
                            badgeCount = houses.size,
                            destination = AdminCenterNavDestination(
                                routeId = "CAPACITY_HOUSES",
                                category = AdminCenterCategoryKey.CAPACITY_MGMT,
                                title = "ظرفیت خانه‌ها",
                                sectionType = SectionType.HOUSE
                            )
                        ),
                        AdminMenuLeafItem(
                            routeId = "CAPACITY_CLUBS",
                            title = "ظرفیت و نمایش کلوب‌ها و باشگاه‌ها",
                            icon = Icons.Default.Workspaces,
                            badgeCount = clubs.size,
                            destination = AdminCenterNavDestination(
                                routeId = "CAPACITY_CLUBS",
                                category = AdminCenterCategoryKey.CAPACITY_MGMT,
                                title = "ظرفیت و نمایش کلوب‌ها و باشگاه‌ها",
                                sectionType = SectionType.CLUB
                            )
                        ),
                        AdminMenuLeafItem(
                            routeId = "CAPACITY_HALLS",
                            title = "ظرفیت تالارها و سالن‌ها",
                            icon = Icons.Default.Stadium,
                            badgeCount = halls.size,
                            destination = AdminCenterNavDestination(
                                routeId = "CAPACITY_HALLS",
                                category = AdminCenterCategoryKey.CAPACITY_MGMT,
                                title = "ظرفیت تالارها",
                                sectionType = SectionType.HALL
                            )
                        ),
                        AdminMenuLeafItem(
                            routeId = "CAPACITY_ORGS",
                            title = "ظرفیت تشکل‌های MOK",
                            icon = Icons.Default.AccountTree,
                            badgeCount = orgs.size,
                            destination = AdminCenterNavDestination(
                                routeId = "CAPACITY_ORGS",
                                category = AdminCenterCategoryKey.CAPACITY_MGMT,
                                title = "ظرفیت تشکل‌ها",
                                sectionType = SectionType.ORGANIZATION
                            )
                        )
                    )
                )
            )

            // 2. مدیریت خانه‌ها
            add(
                AdminMenuCategorySpec(
                    category = AdminCenterCategoryKey.HOUSES,
                    icon = Icons.Default.LibraryMusic,
                    accentColor = TraditionalJade,
                    totalBadgeCount = houses.size,
                    pendingBadgeCount = houses.sumOf { it.pendingRequestsCount },
                    items = buildList {
                        add(
                            AdminMenuLeafItem(
                                routeId = "HOUSES_ALL",
                                title = "فهرست تمام خانه‌ها",
                                icon = Icons.AutoMirrored.Filled.ListAlt,
                                badgeCount = houses.size,
                                pendingBadgeCount = houses.sumOf { it.pendingRequestsCount },
                                destination = AdminCenterNavDestination(
                                    routeId = "HOUSES_ALL",
                                    category = AdminCenterCategoryKey.HOUSES,
                                    title = "فهرست تمام خانه‌ها",
                                    sectionType = SectionType.HOUSE
                                )
                            )
                        )
                        houses.forEach { house ->
                            add(
                                AdminMenuLeafItem(
                                    routeId = "HOUSE_UNIT_${house.id}",
                                    title = house.title,
                                    icon = Icons.Default.MusicNote,
                                    badgeCount = house.activeMembersCount,
                                    pendingBadgeCount = house.pendingRequestsCount,
                                    indentLevel = 2,
                                    destination = AdminCenterNavDestination(
                                        routeId = "HOUSE_UNIT_${house.id}",
                                        category = AdminCenterCategoryKey.HOUSES,
                                        title = house.title,
                                        sectionType = SectionType.HOUSE,
                                        sectionId = house.id
                                    )
                                )
                            )
                        }
                        add(
                            AdminMenuLeafItem(
                                routeId = "HOUSES_CAPACITY",
                                title = "مدیریت اعضا و ظرفیت",
                                icon = Icons.Default.Tune,
                                badgeCount = houses.sumOf { it.activeMembersCount },
                                destination = AdminCenterNavDestination(
                                    routeId = "HOUSES_CAPACITY",
                                    category = AdminCenterCategoryKey.HOUSES,
                                    title = "مدیریت اعضا و ظرفیت خانه‌ها",
                                    sectionType = SectionType.HOUSE
                                )
                            )
                        )
                    }
                )
            )

            // 3. مدیریت باشگاه‌ها و کلوب‌ها
            add(
                AdminMenuCategorySpec(
                    category = AdminCenterCategoryKey.CLUBS,
                    icon = Icons.Default.Workspaces,
                    accentColor = StageBurgundy,
                    totalBadgeCount = clubs.size,
                    pendingBadgeCount = clubs.sumOf { it.pendingRequestsCount },
                    items = buildList {
                        val publicTargetId = publicClubs.firstOrNull()?.id ?: "club_public"
                        add(
                            AdminMenuLeafItem(
                                routeId = "CLUB_PUBLIC",
                                title = "باشگاه عمومی",
                                icon = Icons.Default.Groups,
                                badgeCount = publicClubs.sumOf { it.activeMembersCount },
                                pendingBadgeCount = publicClubs.sumOf { it.pendingRequestsCount },
                                destination = AdminCenterNavDestination(
                                    routeId = "CLUB_PUBLIC",
                                    category = AdminCenterCategoryKey.CLUBS,
                                    title = "باشگاه عمومی",
                                    sectionType = SectionType.CLUB,
                                    sectionId = publicTargetId,
                                    subCategoryKey = "PUBLIC"
                                )
                            )
                        )
                        add(
                            AdminMenuLeafItem(
                                routeId = "CLUBS_SPECIALIZED",
                                title = "باشگاه تخصصی",
                                icon = Icons.Default.LibraryMusic,
                                badgeCount = specializedClubs.size,
                                pendingBadgeCount = specializedClubs.sumOf { it.pendingRequestsCount },
                                destination = AdminCenterNavDestination(
                                    routeId = "CLUBS_SPECIALIZED",
                                    category = AdminCenterCategoryKey.CLUBS,
                                    title = "باشگاه تخصصی",
                                    sectionType = SectionType.CLUB,
                                    subCategoryKey = "SPECIALIZED"
                                ),
                                children = specializedClubs.map { club ->
                                    AdminMenuLeafItem(
                                        routeId = "CLUB_UNIT_${club.id}",
                                        title = club.title,
                                        icon = Icons.Default.ChevronLeft,
                                        badgeCount = club.activeMembersCount,
                                        pendingBadgeCount = club.pendingRequestsCount,
                                        indentLevel = 2,
                                        destination = AdminCenterNavDestination(
                                            routeId = "CLUB_UNIT_${club.id}",
                                            category = AdminCenterCategoryKey.CLUBS,
                                            title = club.title,
                                            sectionType = SectionType.CLUB,
                                            sectionId = club.id,
                                            subCategoryKey = "SPECIALIZED"
                                        )
                                    )
                                }
                            )
                        )
                        add(
                            AdminMenuLeafItem(
                                routeId = "CLUBS_SETTINGS",
                                title = "مدیریت اعضا، ظرفیت، فعالیت‌ها، وضعیت و تنظیمات",
                                icon = Icons.Default.Settings,
                                badgeCount = clubs.sumOf { it.activeMembersCount },
                                destination = AdminCenterNavDestination(
                                    routeId = "CLUBS_SETTINGS",
                                    category = AdminCenterCategoryKey.CLUBS,
                                    title = "مدیریت باشگاه‌ها و کلوب‌ها",
                                    sectionType = SectionType.CLUB
                                )
                            )
                        )
                    }
                )
            )

            // 4. مدیریت تالارها
            add(
                AdminMenuCategorySpec(
                    category = AdminCenterCategoryKey.HALLS,
                    icon = Icons.Default.Stadium,
                    accentColor = DeepGold,
                    totalBadgeCount = halls.size,
                    pendingBadgeCount = halls.sumOf { it.pendingRequestsCount },
                    items = buildList {
                        add(
                            AdminMenuLeafItem(
                                routeId = "HALLS_LIVE_V2",
                                title = "مدیریت تالارهای زنده، زمان‌بندی و تم",
                                icon = Icons.Default.LiveTv,
                                badgeCount = halls.size,
                                destination = AdminCenterNavDestination(
                                    routeId = "HALLS_LIVE_V2",
                                    category = AdminCenterCategoryKey.HALLS,
                                    title = "مدیریت تالارهای زنده و تم",
                                    parentTitle = "مدیریت تالارها",
                                    sectionType = SectionType.HALL
                                )
                            )
                        )
                        add(
                            AdminMenuLeafItem(
                                routeId = "HALLS_ALL",
                                title = "فهرست پویای تمام تالارهای واقعی",
                                icon = Icons.Default.Apartment,
                                badgeCount = halls.size,
                                pendingBadgeCount = halls.sumOf { it.pendingRequestsCount },
                                destination = AdminCenterNavDestination(
                                    routeId = "HALLS_ALL",
                                    category = AdminCenterCategoryKey.HALLS,
                                    title = "فهرست پویای تمام تالارهای واقعی",
                                    sectionType = SectionType.HALL
                                )
                            )
                        )
                        halls.forEach { hall ->
                            add(
                                AdminMenuLeafItem(
                                    routeId = "HALL_UNIT_${hall.id}",
                                    title = hall.title,
                                    icon = Icons.Default.AccountBalance,
                                    badgeCount = hall.activeMembersCount,
                                    pendingBadgeCount = hall.pendingRequestsCount,
                                    indentLevel = 2,
                                    destination = AdminCenterNavDestination(
                                        routeId = "HALL_UNIT_${hall.id}",
                                        category = AdminCenterCategoryKey.HALLS,
                                        title = hall.title,
                                        sectionType = SectionType.HALL,
                                        sectionId = hall.id
                                    )
                                )
                            )
                        }
                        add(
                            AdminMenuLeafItem(
                                routeId = "HALLS_SETTINGS",
                                title = "اعضا، ظرفیت، زیرساخت، امکانات، تجهیزات، وضعیت و تنظیمات",
                                icon = Icons.Default.Settings,
                                badgeCount = halls.sumOf { it.activeMembersCount },
                                destination = AdminCenterNavDestination(
                                    routeId = "HALLS_SETTINGS",
                                    category = AdminCenterCategoryKey.HALLS,
                                    title = "مدیریت زیرساخت و تنظیمات تالارها",
                                    sectionType = SectionType.HALL
                                )
                            )
                        )
                    }
                )
            )

            // 5. مدیریت تشکل‌ها
            add(
                AdminMenuCategorySpec(
                    category = AdminCenterCategoryKey.ORGANIZATIONS,
                    icon = Icons.Default.AccountTree,
                    accentColor = ClassicalNavy,
                    totalBadgeCount = orgs.size,
                    pendingBadgeCount = orgs.sumOf { it.pendingRequestsCount },
                    items = listOf(
                        AdminMenuLeafItem(
                            routeId = "ORG_SECTOR_STUDENT",
                            title = "تشکل‌های دانش‌آموزی",
                            icon = Icons.Default.School,
                            badgeCount = orgs.filter { it.sectorKey == "STUDENT" || it.sectorKey == "STUDENT_SCHOOL" }.sumOf { it.activeMembersCount },
                            pendingBadgeCount = orgs.filter { it.sectorKey == "STUDENT" || it.sectorKey == "STUDENT_SCHOOL" }.sumOf { it.pendingRequestsCount },
                            destination = AdminCenterNavDestination(
                                routeId = "ORG_SECTOR_STUDENT",
                                category = AdminCenterCategoryKey.ORGANIZATIONS,
                                title = "تشکل‌های دانش‌آموزی",
                                sectionType = SectionType.ORGANIZATION,
                                orgSectorKey = "STUDENT"
                            )
                        ),
                        AdminMenuLeafItem(
                            routeId = "ORG_SECTOR_UNIVERSITY",
                            title = "تشکل‌های دانشجویی",
                            icon = Icons.Default.School,
                            badgeCount = orgs.filter { it.sectorKey == "UNIVERSITY" }.sumOf { it.activeMembersCount },
                            pendingBadgeCount = orgs.filter { it.sectorKey == "UNIVERSITY" }.sumOf { it.pendingRequestsCount },
                            destination = AdminCenterNavDestination(
                                routeId = "ORG_SECTOR_UNIVERSITY",
                                category = AdminCenterCategoryKey.ORGANIZATIONS,
                                title = "تشکل‌های دانشجویی",
                                sectionType = SectionType.ORGANIZATION,
                                orgSectorKey = "UNIVERSITY"
                            )
                        ),
                        AdminMenuLeafItem(
                            routeId = "ORG_SECTOR_CIVIC",
                            title = "تشکل‌های شهروندی",
                            icon = Icons.Default.Diversity3,
                            badgeCount = orgs.filter { it.sectorKey == "CIVIC" }.sumOf { it.activeMembersCount },
                            pendingBadgeCount = orgs.filter { it.sectorKey == "CIVIC" }.sumOf { it.pendingRequestsCount },
                            destination = AdminCenterNavDestination(
                                routeId = "ORG_SECTOR_CIVIC",
                                category = AdminCenterCategoryKey.ORGANIZATIONS,
                                title = "تشکل‌های شهروندی",
                                sectionType = SectionType.ORGANIZATION,
                                orgSectorKey = "CIVIC"
                            )
                        ),
                        AdminMenuLeafItem(
                            routeId = "ORG_SECTOR_MUSICIANS",
                            title = "تشکل نوازندگان و موزیسین‌ها",
                            icon = Icons.Default.LibraryMusic,
                            badgeCount = orgs.filter { it.sectorKey == "MUSICIANS" }.sumOf { it.activeMembersCount },
                            pendingBadgeCount = orgs.filter { it.sectorKey == "MUSICIANS" }.sumOf { it.pendingRequestsCount },
                            destination = AdminCenterNavDestination(
                                routeId = "ORG_SECTOR_MUSICIANS",
                                category = AdminCenterCategoryKey.ORGANIZATIONS,
                                title = "تشکل نوازندگان و موزیسین‌ها",
                                sectionType = SectionType.ORGANIZATION,
                                orgSectorKey = "MUSICIANS"
                            )
                        ),
                        AdminMenuLeafItem(
                            routeId = "ORGS_MANAGEMENT",
                            title = "اعضا، مدیران، درخواست‌ها و سوابق",
                            icon = Icons.Default.Settings,
                            badgeCount = orgs.sumOf { it.activeMembersCount },
                            pendingBadgeCount = orgs.sumOf { it.pendingRequestsCount },
                            destination = AdminCenterNavDestination(
                                routeId = "ORGS_MANAGEMENT",
                                category = AdminCenterCategoryKey.ORGANIZATIONS,
                                title = "اعضا، مدیران، درخواست‌ها و سوابق تشکل‌ها",
                                sectionType = SectionType.ORGANIZATION
                            )
                        )
                    )
                )
            )
        }

        if (canManageContent) {
            // 6. ابزارهای مدیریت (درخواست‌های اجرا، پیشنهاد قطعات، نظرات، آرشیو، زیرساخت تالارها)
            add(
                AdminMenuCategorySpec(
                    category = AdminCenterCategoryKey.ACTIVITIES_CONTENT,
                    icon = Icons.AutoMirrored.Filled.ListAlt,
                    accentColor = FestivalAmber,
                    totalBadgeCount = execRequestsCount + pieceProposalsCount + commentsCount + archiveCount + bargRizanVideosCount + hallBannersCount,
                    pendingBadgeCount = execRequestsCount,
                    items = listOf(
                        AdminMenuLeafItem(
                            routeId = "ACT_EXEC_REQUESTS",
                            title = "درخواست‌های اجرا",
                            icon = Icons.Default.MusicNote,
                            badgeCount = execRequestsCount,
                            destination = AdminCenterNavDestination(
                                routeId = "ACT_EXEC_REQUESTS",
                                category = AdminCenterCategoryKey.ACTIVITIES_CONTENT,
                                title = "درخواست‌های اجرا",
                                activityTabKey = "EXEC_REQUESTS"
                            )
                        ),
                        AdminMenuLeafItem(
                            routeId = "ACT_PIECE_PROPOSALS",
                            title = "پیشنهاد قطعات",
                            icon = Icons.Default.LibraryMusic,
                            badgeCount = pieceProposalsCount,
                            destination = AdminCenterNavDestination(
                                routeId = "ACT_PIECE_PROPOSALS",
                                category = AdminCenterCategoryKey.ACTIVITIES_CONTENT,
                                title = "پیشنهاد قطعات",
                                activityTabKey = "PIECE_PROPOSALS"
                            )
                        ),
                        AdminMenuLeafItem(
                            routeId = "ACT_COMMENTS",
                            title = "نظرات و دیدگاه‌ها",
                            icon = Icons.Default.Comment,
                            badgeCount = commentsCount,
                            destination = AdminCenterNavDestination(
                                routeId = "ACT_COMMENTS",
                                category = AdminCenterCategoryKey.ACTIVITIES_CONTENT,
                                title = "نظرات و دیدگاه‌ها",
                                activityTabKey = "ARCHIVE_COMMENTS"
                            )
                        ),
                        AdminMenuLeafItem(
                            routeId = "ACT_ARCHIVE",
                            title = "آرشیو",
                            icon = Icons.Default.Archive,
                            badgeCount = archiveCount + bargRizanVideosCount,
                            destination = AdminCenterNavDestination(
                                routeId = "ACT_ARCHIVE",
                                category = AdminCenterCategoryKey.ACTIVITIES_CONTENT,
                                title = "آرشیو فعالیت‌ها و اجراها",
                                activityTabKey = "ARCHIVE"
                            )
                        ),
                        AdminMenuLeafItem(
                            routeId = "ACT_HALLS_INFRA",
                            title = "زیرساخت تالارها",
                            icon = Icons.Default.Stadium,
                            badgeCount = hallBannersCount,
                            destination = AdminCenterNavDestination(
                                routeId = "ACT_HALLS_INFRA",
                                category = AdminCenterCategoryKey.ACTIVITIES_CONTENT,
                                title = "زیرساخت تالارها و بنرها",
                                activityTabKey = "HALLS_INFRA"
                            )
                        )
                    )
                )
            )
        }

        // 7. گزارش‌ها و آمار
        add(
            AdminMenuCategorySpec(
                category = AdminCenterCategoryKey.REPORTS_STATS,
                icon = Icons.Default.Assessment,
                accentColor = TraditionalJade,
                totalBadgeCount = analytics.expiringSoonMemberships + analytics.expiredMemberships,
                items = listOf(
                    AdminMenuLeafItem(
                        routeId = "REP_USERS_MEMBERS",
                        title = "آمار کاربران، اعضا و درخواست‌ها",
                        icon = Icons.Default.People,
                        badgeCount = analytics.totalUsers,
                        destination = AdminCenterNavDestination(
                            routeId = "REP_USERS_MEMBERS",
                            category = AdminCenterCategoryKey.REPORTS_STATS,
                            title = "آمار کاربران، اعضا و درخواست‌ها",
                            reportTabKey = "USERS_MEMBERS"
                        )
                    ),
                    AdminMenuLeafItem(
                        routeId = "REP_STRUCTURES_EXPIRED",
                        title = "آمار ساختارها و عضویت‌های منقضی‌شده",
                        icon = Icons.Default.Apartment,
                        badgeCount = analytics.expiringSoonMemberships + analytics.expiredMemberships,
                        destination = AdminCenterNavDestination(
                            routeId = "REP_STRUCTURES_EXPIRED",
                            category = AdminCenterCategoryKey.REPORTS_STATS,
                            title = "آمار ساختارها و عضویت‌های منقضی‌شده",
                            reportTabKey = "STRUCTURES_EXPIRED"
                        )
                    ),
                    AdminMenuLeafItem(
                        routeId = "REP_MANAGERS",
                        title = "عملکرد مدیران",
                        icon = Icons.Default.Badge,
                        badgeCount = analytics.managerPerformance.size,
                        destination = AdminCenterNavDestination(
                            routeId = "REP_MANAGERS",
                            category = AdminCenterCategoryKey.REPORTS_STATS,
                            title = "عملکرد مدیران",
                            reportTabKey = "MANAGERS"
                        )
                    ),
                    AdminMenuLeafItem(
                        routeId = "REP_EXCEL",
                        title = "خروجی Excel",
                        icon = Icons.Default.TableView,
                        destination = AdminCenterNavDestination(
                            routeId = "REP_EXCEL",
                            category = AdminCenterCategoryKey.REPORTS_STATS,
                            title = "خروجی Excel",
                            reportTabKey = "EXCEL"
                        )
                    )
                )
            )
        )
    }
}

@Composable
fun UnifiedAdminMenuPanel(
    categories: List<AdminMenuCategorySpec>,
    activeDestination: AdminCenterNavDestination,
    onSelectDestination: (AdminCenterNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    // Default all categories to collapsed so only clean section titles are shown initially
    val expandedCategories = remember {
        mutableStateMapOf<String, Boolean>().apply {
            AdminCenterCategoryKey.entries.forEach { put(it.key, false) }
        }
    }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }

    Column(
        modifier = modifier
            .background(MokAdminPalette.Surface)
            .verticalScroll(rememberScrollState())
            .padding(8.dp)
            .testTag("unified_admin_tools_menu"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            color = MokAdminPalette.Navy900,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.MenuOpen, contentDescription = null, tint = MokAdminPalette.TextOnNavy)
                Column(Modifier.weight(1f)) {
                    MokText(
                        text = "ابزارهای مدیریت",
                        style = MaterialTheme.typography.titleSmall,
                        color = MokAdminPalette.TextOnNavy,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "مرکز مدیریت ساختارها و اعضای MOK",
                        style = MaterialTheme.typography.labelSmall,
                        color = MokAdminPalette.TextOnNavyMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        categories.forEach { cat ->
            val isExpanded = expandedCategories[cat.category.key] ?: false
            val isActiveCategory = cat.category == activeDestination.category
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = if (isExpanded) MokAdminPalette.Navy50 else MokAdminPalette.Surface,
                border = BorderStroke(
                    width = if (isActiveCategory || isExpanded) 1.dp else 0.7.dp,
                    color = if (isActiveCategory) MokAdminPalette.Navy700 else MokAdminPalette.Border
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("unified_menu_cat_${cat.category.key}")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { expandedCategories[cat.category.key] = !isExpanded }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isActiveCategory || isExpanded) MokAdminPalette.Navy800 else MokAdminPalette.Navy50),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = cat.category.titleFa,
                                tint = if (isActiveCategory || isExpanded) MokAdminPalette.TextOnNavy else MokAdminPalette.Navy700,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        MokText(
                            text = cat.category.titleFa,
                            style = MaterialTheme.typography.labelLarge,
                            color = MokAdminPalette.Navy900,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (cat.pendingBadgeCount > 0) {
                            CountBadgePill(
                                count = cat.pendingBadgeCount,
                                color = MokAdminPalette.Danger,
                                prefix = "در انتظار "
                            )
                        } else if (cat.totalBadgeCount > 0) {
                            CountBadgePill(
                                count = cat.totalBadgeCount,
                                color = MokAdminPalette.Navy700
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "بستن دسته" else "باز کردن دسته",
                            tint = MokAdminPalette.Navy700
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MokAdminPalette.Surface)
                                .padding(start = 8.dp, end = 6.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            HorizontalDivider(color = MokAdminPalette.Border, thickness = 0.7.dp)
                            cat.items.forEach { item ->
                                MenuLeafRow(
                                    item = item,
                                    accentColor = MokAdminPalette.Navy700,
                                    activeRouteId = activeDestination.routeId,
                                    expandedGroups = expandedGroups,
                                    onSelectDestination = onSelectDestination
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
private fun MenuLeafRow(
    item: AdminMenuLeafItem,
    accentColor: Color,
    activeRouteId: String,
    expandedGroups: MutableMap<String, Boolean>,
    onSelectDestination: (AdminCenterNavDestination) -> Unit
) {
    val selected = activeRouteId == item.routeId
    val startIndent = ((item.indentLevel - 1).coerceAtLeast(0) * 14).dp
    val hasChildren = item.children.isNotEmpty()
    val groupExpanded = expandedGroups[item.routeId] ?: false

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = startIndent)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) MokAdminPalette.Navy800 else Color.Transparent)
                .heightIn(min = 48.dp)
                .clickable {
                    onSelectDestination(item.destination)
                    if (hasChildren) {
                        expandedGroups[item.routeId] = !groupExpanded
                    }
                }
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("unified_menu_item_${item.routeId}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.title,
                tint = if (selected) MokAdminPalette.TextOnNavy else accentColor,
                modifier = Modifier.size(14.dp)
            )
            MokText(
                text = item.title,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) MokAdminPalette.TextOnNavy else MokAdminPalette.TextPrimary,
                fontWeight = if (selected) FontWeight.Normal else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (item.pendingBadgeCount > 0) {
                CountBadgePill(
                    count = item.pendingBadgeCount,
                    color = if (selected) MokAdminPalette.TextOnNavy else MokAdminPalette.Danger
                )
            } else if (item.badgeCount > 0) {
                CountBadgePill(
                    count = item.badgeCount,
                    color = if (selected) MokAdminPalette.TextOnNavyMuted else accentColor
                )
            }
            if (hasChildren) {
                Icon(
                    imageVector = if (groupExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = if (selected) MokAdminPalette.TextOnNavy else MokAdminPalette.Navy700,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (hasChildren && groupExpanded) {
            item.children.forEach { child ->
                MenuLeafRow(
                    item = child,
                    accentColor = accentColor,
                    activeRouteId = activeRouteId,
                    expandedGroups = expandedGroups,
                    onSelectDestination = onSelectDestination
                )
            }
        }
    }
}

@Composable
private fun CountBadgePill(
    count: Int,
    color: Color,
    prefix: String = ""
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(0.7.dp, color.copy(alpha = 0.35f))
    ) {
        MokText(
            text = prefix + JalaliCalendar.toPersianDigits(count.toString()),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
        )
    }
}

@Composable
fun UnifiedAdminBreadcrumbBar(
    destination: AdminCenterNavDestination,
    isCompactLayout: Boolean,
    onOpenToolsMenu: () -> Unit,
    onNavigateRootCenter: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MokAdminPalette.Surface,
        border = BorderStroke(0.8.dp, MokAdminPalette.Border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("unified_admin_breadcrumb_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isCompactLayout) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MokAdminPalette.Navy800,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable(onClick = onOpenToolsMenu)
                                .testTag("unified_tools_drawer_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MenuOpen,
                                    contentDescription = "ابزارهای مدیریت",
                                    tint = MokAdminPalette.TextOnNavy,
                                    modifier = Modifier.size(18.dp)
                                )
                                MokText(
                                    text = "ابزارهای مدیریت",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MokAdminPalette.TextOnNavy,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }
                    TextButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("unified_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "بازگشت",
                            tint = MokAdminPalette.Navy700,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        MokText("بازگشت", color = MokAdminPalette.Navy900, fontWeight = FontWeight.Normal)
                    }
                }
                TextButton(
                    onClick = onNavigateRootCenter,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("unified_center_home_btn")
                ) {
                    MokText(
                        text = "نمای مرکز",
                        style = MaterialTheme.typography.labelMedium,
                        color = MokAdminPalette.Navy700,
                        fontWeight = FontWeight.Normal
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val crumbs = destination.breadcrumbs
                crumbs.forEachIndexed { idx, label ->
                    if (idx > 0) {
                        MokText(
                            text = ">",
                            style = MaterialTheme.typography.labelSmall,
                            color = MokAdminPalette.TextMuted,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    val isLast = idx == crumbs.lastIndex
                    val crumbTagMod = Modifier.testTag("unified_breadcrumb_item_$idx")
                    MokText(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLast) MokAdminPalette.Navy900 else MokAdminPalette.TextSecondary,
                        fontWeight = if (isLast) FontWeight.Normal else FontWeight.Normal,
                        modifier = if (idx == 0) {
                            crumbTagMod.clickable(onClick = onNavigateRootCenter)
                        } else {
                            crumbTagMod
                        }
                    )
                }
            }
        }
    }
}
