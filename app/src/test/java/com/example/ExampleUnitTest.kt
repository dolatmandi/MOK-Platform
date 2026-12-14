package com.example

import com.example.auth.AdminAuthClient
import com.example.data.model.AngelsStatus
import com.example.data.model.AppUser
import com.example.data.model.AuthAudience
import com.example.data.model.BackendSyncState
import com.example.data.model.BandAgeGroup
import com.example.data.model.BandCatalog
import com.example.data.model.BandPillarId
import com.example.data.model.SyncConnectionStatus
import com.example.data.repository.BetmoRepository
import java.nio.file.Files
import com.example.data.model.Campaign
import com.example.data.model.CampaignRequirement
import com.example.data.model.CampaignRequirementsCodec
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.MusicEvent
import com.example.data.model.NewsCategory
import com.example.data.model.NewsSeedData
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.TimerDisplayPlacement
import com.example.data.model.UserPosition
import com.example.data.model.UserRole
import com.example.data.model.distinctByNormalizedId
import com.example.ui.theme.BandAgeAdult
import com.example.ui.theme.BandAgeChild
import com.example.ui.theme.BandAgeTeen
import com.example.ui.theme.BandCorePrimary
import com.example.ui.theme.BandCrustPrimary
import com.example.ui.theme.BandMantlePrimary
import com.example.ui.theme.BandWaterPrimary
import com.example.util.JalaliCalendar
import com.example.util.PosterMediaValidator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import com.example.util.ServerClock
import com.example.util.UrlUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun seedData_containsAllRequiredBtmoSections() {
    assertEquals(7, SeedData.mainMenuCategories.size)
    assertTrue(SeedData.mainMenuCategories.any { it.slug == "music-services" })
    assertTrue(SeedData.mainMenuCategories.none { it.slug == "arc-music" })
    assertEquals(9, SeedData.homeInstrumentCategories.size)
    assertEquals(6, SeedData.communityGroups.size)
    assertTrue(SeedData.communityGroups.none { it.id == "comm_skill_center" })
    assertEquals(9, SeedData.communitySubsections.size)
    assertEquals(7, SeedData.arcMusicSubsections.size)
    assertEquals(4, SeedData.venueTypes.size)
    assertTrue(SeedData.venueTypes.any { it.first == "HOUSE" && it.second == "خانه‌ها" })
    assertTrue(SeedData.communitySubsections.any { it.first == "hall" && it.second == "گروه‌نوازی" })
    assertTrue(SeedData.communitySubsections.none { it.first == "audience" || it.first == "participant" })
    assertEquals("پویش اون با من", SeedData.defaultOunBaManConfig.heroTitle)
    assertEquals(10, SeedData.performanceGenres.size)
    assertEquals(4, SeedData.campaignColors.size)
    assertEquals("+989183596901", SeedData.defaultContactSettings.primaryPhone)

    assertEquals(8, SeedData.defaultOrganizations.size)
    assertTrue(SeedData.defaultOrganizations.any { it.id == "org_azad_kanoon_honari" })
    assertTrue(SeedData.defaultOrganizations.any { it.id == "org_musicians" })
    assertEquals(10, SeedData.defaultFloors.size)
    assertEquals(4, SeedData.defaultPositions.size)
    assertEquals(9, SeedData.defaultHouses.size)
    assertEquals(6, SeedData.defaultClubs.size)
    assertEquals(7, SeedData.chatRules7.size)
    assertTrue(SeedData.defaultSocialLinks.isEmpty())
    assertTrue(SeedData.defaultMediaItems.all { it.approved })
  }

  @Test
  fun bandCatalog_containsExactFourPillarsCategoriesSubcategoriesAndAgeGroups() {
    assertEquals(4, BandCatalog.pillars.size)
    assertEquals(
      listOf("Water", "Crust", "Mantle", "Core"),
      BandCatalog.pillars.map { it.title }
    )
    assertEquals(BandPillarId.WATER, BandPillarId.entries.first())
    assertEquals(BandPillarId.CORE, BandPillarId.entries.last())
    assertEquals(androidx.compose.ui.graphics.Color(0xFF079ED5), BandWaterPrimary)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF15944E), BandCrustPrimary)
    assertEquals(androidx.compose.ui.graphics.Color(0xFFF01827), BandMantlePrimary)
    assertEquals(androidx.compose.ui.graphics.Color(0xFFBFC0C4), BandCorePrimary)
    assertEquals(0xFFFFE500L, BandAgeGroup.CHILD.hexColor)
    assertEquals(0xFFF68B18L, BandAgeGroup.TEEN.hexColor)
    assertEquals(0xFF929FCBL, BandAgeGroup.ADULT.hexColor)
    assertEquals(BandWaterPrimary, com.example.ui.components.bandPaletteFor(BandPillarId.WATER).primary)
    assertEquals(BandCrustPrimary, com.example.ui.components.bandPaletteFor(BandPillarId.CRUST).primary)
    assertEquals(BandMantlePrimary, com.example.ui.components.bandPaletteFor(BandPillarId.MANTLE).primary)
    assertEquals(BandCorePrimary, com.example.ui.components.bandPaletteFor(BandPillarId.CORE).primary)
    assertEquals(BandAgeChild, com.example.ui.components.bandAgeGroupColor(BandAgeGroup.CHILD))
    assertEquals(BandAgeTeen, com.example.ui.components.bandAgeGroupColor(BandAgeGroup.TEEN))
    assertEquals(BandAgeAdult, com.example.ui.components.bandAgeGroupColor(BandAgeGroup.ADULT))

    BandCatalog.pillars.forEach { pillar ->
      assertEquals(6, pillar.categories.size)
      assertEquals(
        listOf("سنتی", "پاپ", "راک", "محلی", "کلاسیک", "تلفیقی"),
        pillar.categories.map { it.title }
      )
      val classic = pillar.categories.first { it.id == "classic" }
      assertEquals(
        listOf(
          "رسیتال",
          "دوئت",
          "تریو",
          "کوارتت",
          "ارکستر ملی",
          "ارکستر فیلارمونیک",
          "ارکستر سمفونی",
          "ارکستر کوبه‌ای",
          "کرال (آواز گروهی)"
        ),
        classic.subCategories.map { it.title }
      )
      val fusion = pillar.categories.first { it.id == "fusion" }
      assertEquals(
        listOf("همنوازی ساز و آواز", "گروه‌نوازی", "سرود"),
        fusion.subCategories.map { it.title }
      )
      // 4 primary * 3 ages + 9 classic * 3 ages + 3 fusion * 3 ages = 16 * 3 = 48 paths per pillar
      assertEquals(48, BandCatalog.allPathsForPillar(pillar.id).size)
    }

    assertEquals(192, BandCatalog.allPaths.size)
    assertEquals(192, BandCatalog.allPaths.map { it.pathId }.toSet().size)
    assertEquals(
      "گروه‌نوازی / Water / کلاسیک / ارکستر سمفونی / نوجوان",
      BandCatalog.findByPathId("band_water_classic_symphony_orchestra_teen")?.rtlBreadcrumb
    )
    assertEquals(
      "گروه‌نوازی / Core / تلفیقی / گروه‌نوازی / بزرگسال",
      BandCatalog.findByPathId("band_core_fusion_group_performance_adult")?.rtlBreadcrumb
    )
    assertEquals(
      "گروه‌نوازی / Water / تلفیقی / سرود / نوجوان",
      BandCatalog.findByPathId("band_water_fusion_chorus_anthem_teen")?.rtlBreadcrumb
    )
  }

  @Test
  fun newsModels_preserveCategoriesAndHonestSeedPost() {
    assertEquals(8, NewsCategory.entries.size)
    assertEquals(NewsCategory.PERFORMANCES, NewsCategory.fromKey("performances"))
    assertEquals(1, NewsSeedData.defaultNewsPosts.size)
    assertTrue(NewsSeedData.defaultNewsPosts.first().published)
  }

  @Test
  fun aparatUrl_convertsToEmbedUrl() {
    assertEquals(
      "https://www.aparat.com/video/video/embed/videohash/abc123/vt/frame",
      UrlUtils.toAparatEmbedUrl("https://www.aparat.com/v/abc123")
    )
    assertTrue(UrlUtils.isSafeWebUrl("https://www.aparat.com/v/abc123"))
    assertFalse(UrlUtils.isSafeWebUrl("javascript:alert(1)"))
  }

  @Test
  fun jalaliCalendar_convertsKnownDate() {
    val (jy, jm, jd) = JalaliCalendar.gregorianToJalali(2025, 3, 21)
    assertEquals(1404, jy)
    assertEquals(1, jm)
    assertEquals(1, jd)
    assertEquals("۱۴۰۴", JalaliCalendar.toPersianDigits("1404"))
  }

  @Test
  fun userRolesPositionsAndAngelsGate_enforceAccessRules() {
    assertEquals(UserRole.OWNER, UserRole.fromRaw("OWNER"))
    assertEquals(UserRole.OWNER, UserRole.fromRaw("Owner"))
    assertEquals(UserRole.ADMIN, UserRole.fromRaw("Admin"))
    assertEquals(UserRole.EDITOR, UserRole.fromRaw("Content Manager"))
    assertEquals(UserRole.EDITOR, UserRole.fromRaw("EDITOR"))
    assertEquals(UserRole.AMBASSADOR, UserRole.fromRaw("AMBASSADOR"))
    assertEquals(UserRole.USER, UserRole.fromRaw("USER"))
    assertEquals(UserRole.GUEST, UserRole.fromRaw("GUEST"))

    assertEquals(UserPosition.PUBLIC, UserPosition.fromRaw("PUBLIC"))
    assertEquals(UserPosition.SPECIALIZED, UserPosition.fromRaw("SPECIALIZED"))
    assertEquals(UserPosition.ATLAS, UserPosition.fromRaw("ATLAS"))
    assertEquals(UserPosition.ANGELS, UserPosition.fromRaw("ANGELS"))
    assertFalse(UserPosition.PUBLIC.isSpecializedTrack)
    assertTrue(UserPosition.SPECIALIZED.isSpecializedTrack)
    assertTrue(UserPosition.ANGELS.isSpecializedTrack)

    val ownerSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.ADMIN,
      role = UserRole.OWNER
    )
    assertTrue(ownerSession.isAdminSession)
    assertTrue(ownerSession.isAngelsApproved)
    assertTrue(ownerSession.hasPermission("PAGES"))
    assertTrue(ownerSession.hasPermission("REQUESTS"))

    val ambassadorSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      role = UserRole.AMBASSADOR,
      angelsStatus = AngelsStatus.PENDING
    )
    assertTrue(ambassadorSession.isAmbassador)
    assertFalse(ambassadorSession.isAdminSession)
    assertFalse(ambassadorSession.isAngelsApproved)

    val approvedAngelsUser = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      role = UserRole.USER,
      angelsStatus = AngelsStatus.APPROVED
    )
    assertTrue(approvedAngelsUser.isAngelsApproved)

    val regularUser = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      role = UserRole.USER,
      permissions = listOf("ALL")
    )
    assertFalse(regularUser.isAdminSession)
    assertFalse(regularUser.hasPermission("MEDIA"))
    assertFalse(regularUser.isAngelsApproved)

    val appUser = AppUser(role = "EDITOR", permissions = "MEDIA", angelsStatus = "APPROVED")
    assertTrue(appUser.hasPermission("MEDIA"))
    assertFalse(appUser.hasPermission("PAGES"))
    assertEquals(AngelsStatus.APPROVED, appUser.parsedAngelsStatus)
  }

  @Test
  fun mokAccessPolicy_enforcesPositionRulesForClubChatEventsWorkshopsAndCampaigns() {
    val guest = PortalAuthSession(authenticated = false, position = UserPosition.PUBLIC)
    val publicUser = PortalAuthSession(authenticated = true, position = UserPosition.PUBLIC, role = UserRole.USER)
    val atlasUser = PortalAuthSession(authenticated = true, position = UserPosition.ATLAS, role = UserRole.USER)
    val pendingAngels = PortalAuthSession(
      authenticated = true,
      position = UserPosition.ANGELS,
      angelsStatus = AngelsStatus.PENDING
    )
    val approvedAngels = PortalAuthSession(
      authenticated = true,
      position = UserPosition.ANGELS,
      angelsStatus = AngelsStatus.APPROVED
    )
    val adminSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.ADMIN,
      role = UserRole.ADMIN
    )

    assertTrue(com.example.data.model.MokAccessPolicy.canAccessClubChat(guest, "CLUB") is com.example.data.model.AccessCheckResult.Denied)
    assertTrue(com.example.data.model.MokAccessPolicy.canAccessClubChat(publicUser, "CLUB") is com.example.data.model.AccessCheckResult.Denied)
    assertTrue(com.example.data.model.MokAccessPolicy.canAccessClubChat(atlasUser, "CLUB") is com.example.data.model.AccessCheckResult.Denied)
    assertTrue(com.example.data.model.MokAccessPolicy.canAccessClubChat(pendingAngels, "CLUB") is com.example.data.model.AccessCheckResult.Denied)
    assertEquals(com.example.data.model.AccessCheckResult.Allowed, com.example.data.model.MokAccessPolicy.canAccessClubChat(approvedAngels, "CLUB"))
    assertEquals(com.example.data.model.AccessCheckResult.Allowed, com.example.data.model.MokAccessPolicy.canAccessClubChat(adminSession, "CLUB"))

    assertTrue(com.example.data.model.MokAccessPolicy.canJoinEventAsSpectator(guest) is com.example.data.model.AccessCheckResult.Denied)
    assertEquals(com.example.data.model.AccessCheckResult.Allowed, com.example.data.model.MokAccessPolicy.canJoinEventAsSpectator(publicUser))
    assertTrue(com.example.data.model.MokAccessPolicy.canJoinEventAsParticipant(publicUser) is com.example.data.model.AccessCheckResult.Denied)
    assertEquals(com.example.data.model.AccessCheckResult.Allowed, com.example.data.model.MokAccessPolicy.canJoinEventAsParticipant(atlasUser))
    assertEquals(com.example.data.model.AccessCheckResult.Allowed, com.example.data.model.MokAccessPolicy.canJoinEventAsParticipant(approvedAngels))

    val freeWs = com.example.data.model.Workshop(id = "ws_free", title = "رایگان", free = true)
    val paidWs = com.example.data.model.Workshop(id = "ws_paid", title = "تخصصی", free = false)
    assertEquals(com.example.data.model.AccessCheckResult.Allowed, com.example.data.model.MokAccessPolicy.canJoinWorkshop(publicUser, freeWs))
    assertTrue(com.example.data.model.MokAccessPolicy.canJoinWorkshop(publicUser, paidWs) is com.example.data.model.AccessCheckResult.Denied)
    assertEquals(com.example.data.model.AccessCheckResult.Allowed, com.example.data.model.MokAccessPolicy.canJoinWorkshop(atlasUser, paidWs))

    val openCamp = com.example.data.model.Campaign(id = "camp_open", title = "پویش عمومی")
    val specializedCamp = com.example.data.model.Campaign(
      id = "camp_1",
      title = "اون با من",
      conditions = "عضویت تخصصی در اطلس یا انجلسها"
    )
    assertEquals(com.example.data.model.AccessCheckResult.Allowed, com.example.data.model.MokAccessPolicy.canJoinCampaign(publicUser, openCamp))
    assertTrue(com.example.data.model.MokAccessPolicy.canJoinCampaign(publicUser, specializedCamp) is com.example.data.model.AccessCheckResult.Denied)
    assertEquals(com.example.data.model.AccessCheckResult.Allowed, com.example.data.model.MokAccessPolicy.canJoinCampaign(atlasUser, specializedCamp))
    assertEquals(com.example.data.model.AccessCheckResult.Allowed, com.example.data.model.MokAccessPolicy.canJoinCampaign(approvedAngels, specializedCamp))

    assertEquals(5, com.example.data.model.AngelsColorGroup.entries.count { it != com.example.data.model.AngelsColorGroup.NONE })
    assertEquals(3, SeedData.partnerCenters.size)
    assertTrue(SeedData.certIssuingCenters.isNotEmpty())
    assertTrue(SeedData.defaultBargRizanEntries.isEmpty())
    assertTrue(SeedData.defaultBargRizanComments.isEmpty())
    assertEquals("برگ\u200Cریزان", com.example.data.model.MainSection.BARG_RIZAN.titleFa)
    assertTrue(SeedData.defaultBtmoShowcaseConfig.conceptText.isNotBlank())
    assertTrue(SeedData.defaultInternalBanners.none { it.id == "banner_kermanshah_nights" })
  }

  @Test
  fun notableMemberAndSuggestionModels_mapFourSectorsAndStatusesCleanly() {
    assertEquals(4, com.example.data.model.NotableMemberSector.entries.size)
    assertEquals(
      com.example.data.model.NotableMemberSector.GOLDEN_ANGELS,
      com.example.data.model.NotableMemberSector.fromKey("golden_angels")
    )
    assertEquals(
      com.example.data.model.NotableMemberSector.CLUB,
      com.example.data.model.NotableMemberSector.fromKey("CLUB")
    )
    assertEquals(
      com.example.data.model.NotableMemberSector.HALL,
      com.example.data.model.NotableMemberSector.fromKey("HALL")
    )
    assertEquals(
      com.example.data.model.NotableMemberSector.ATLAS,
      com.example.data.model.NotableMemberSector.fromKey("ATLAS")
    )
    assertEquals(5, com.example.data.model.SuggestionCategory.entries.size)
    assertEquals(5, com.example.data.model.SuggestionStatus.entries.size)
    assertEquals(
      com.example.data.model.SuggestionStatus.ACCEPTED,
      com.example.data.model.SuggestionStatus.fromKey("ACCEPTED")
    )
  }

  @Test
  fun campaignActiveStatus_evaluatesActiveAndInactiveCorrectly() {
    val activeCamp = Campaign(id = "c1", title = "پویش فعال", status = "ACTIVE")
    val inactiveByStatus = Campaign(id = "c2", title = "پویش غیرفعال", status = "INACTIVE")
    val inactiveLower = Campaign(id = "c3", title = "پویش غیرفعال ۲", status = "inactive")
    assertTrue(activeCamp.isActiveCampaign)
    assertFalse(inactiveByStatus.isActiveCampaign)
    assertFalse(inactiveLower.isActiveCampaign)
  }

  @Test
  fun repositoryRequestTypeNormalization_preservesSqlAllowedTypes() {
    val allowed = com.example.data.repository.BetmoRepository.allowedSqlRequestTypes
    assertTrue("MUSIC_SERVICE" in allowed)
    assertTrue("BAND_PATH" in allowed)
    assertTrue("MUSIC_CLINIC" in allowed)
    assertTrue("AMBASSADOR_LIAISON" in allowed)
    assertEquals("MUSIC_SERVICE", com.example.data.repository.BetmoRepository.normalizeSqlRequestType("music_service"))
    assertEquals("BAND_PATH", com.example.data.repository.BetmoRepository.normalizeSqlRequestType("band_path"))
    assertEquals("MUSIC_CLINIC", com.example.data.repository.BetmoRepository.normalizeSqlRequestType("MUSIC_CLINIC"))
    assertEquals("WORKSHOP", com.example.data.repository.BetmoRepository.normalizeSqlRequestType("WORKSHOP_REG"))
    assertEquals("CAMPAIGN", com.example.data.repository.BetmoRepository.normalizeSqlRequestType("CAMPAIGN_REG"))
    assertEquals("GENERAL", com.example.data.repository.BetmoRepository.normalizeSqlRequestType("UNMAPPED_X"))
  }

  @Test
  fun ounBaManTitleNormalization_and_programDeduplication_workCleanlyWithoutDataLoss() {
    assertEquals(
      "پویش اون با من",
      com.example.data.model.normalizeOunBaManHeroTitle("پویش آن با من")
    )
    assertEquals(
      "پویش اون با من",
      com.example.data.model.normalizeOunBaManHeroTitle("پویش جهان آن با من")
    )
    assertEquals(
      "پویش اون با من",
      com.example.data.model.normalizeOunBaManHeroTitle("")
    )
    assertEquals(
      "پویش اون با من — فصل پاییز",
      com.example.data.model.normalizeOunBaManHeroTitle("پویش آن با من — فصل پاییز")
    )

    val events = listOf(
      com.example.data.model.MusicEvent(id = "ev_1", title = "شب‌های موسیقی کرمانشاه"),
      com.example.data.model.MusicEvent(id = " ev_1 ", title = "شب‌های موسیقی کرمانشاه"),
      com.example.data.model.MusicEvent(id = "ev_2", title = "شب‌های موسیقی کرمانشاه")
    )
    val dedupEvents = events.distinctByNormalizedId { it.id }
    assertEquals(2, dedupEvents.size)
    assertEquals(listOf("ev_1", "ev_2"), dedupEvents.map { it.id })

    val workshops = listOf(
      com.example.data.model.Workshop(id = "ws_1", title = "کارگاه صدابرداری"),
      com.example.data.model.Workshop(id = "ws_1", title = "کارگاه صدابرداری تکراری"),
      com.example.data.model.Workshop(id = "ws_2", title = "کارگاه صدابرداری")
    )
    val dedupWorkshops = workshops.distinctByNormalizedId { it.id }
    assertEquals(2, dedupWorkshops.size)
    assertEquals(listOf("ws_1", "ws_2"), dedupWorkshops.map { it.id })

    val campaigns = listOf(
      Campaign(id = "camp_1", title = "پویش اون با من", ounBaMan = true),
      Campaign(id = "camp_1", title = "پویش اون با من", ounBaMan = true),
      Campaign(id = "camp_2", title = "پویش اون با من", ounBaMan = true)
    )
    val dedupCampaigns = campaigns.distinctByNormalizedId { it.id }
    assertEquals(2, dedupCampaigns.size)
    assertEquals(listOf("camp_1", "camp_2"), dedupCampaigns.map { it.id })
  }

  @Test
  fun phase5RequestWorkflowStatuses_and_ambassadorApplicationType_areValid() {
    val allowedTypes = com.example.data.repository.BetmoRepository.allowedSqlRequestTypes
    assertTrue("AMBASSADOR_APPLICATION" in allowedTypes)
    assertEquals(
      "AMBASSADOR_APPLICATION",
      com.example.data.repository.BetmoRepository.normalizeSqlRequestType("ambassador_application")
    )

    val statuses = com.example.data.model.UserRequestStatus.allowedStatuses
    assertTrue("NEW" in statuses)
    assertTrue("REVIEWING" in statuses)
    assertTrue("NEEDS_INFO" in statuses)
    assertTrue("APPROVED" in statuses)
    assertTrue("REJECTED" in statuses)
    assertTrue("RESOLVED" in statuses)
    assertTrue("CLOSED" in statuses)
    statuses.forEach { st ->
      val label = com.example.data.model.UserRequestStatus.labelFa(st)
      assertTrue(label.isNotBlank())
    }

    assertTrue(
      com.example.data.model.SeedData.adminPermissionOptions.any {
        it.first == "EVENTS" && it.second.contains("ARC MUSIC")
      }
    )
    assertTrue(
      com.example.data.model.SeedData.adminPermissionOptions.none {
        it.second.contains("آرک موسیقی") || it.second.contains("آن با من")
      }
    )
  }

  @Test
  fun eventCountdownTimer_computesRemainingSafelyAndMatchesScopes() {
    val nowMs = 1_700_000_000_000L
    val futureTarget = nowMs + (2L * 86_400_000L) + (5L * 3_600_000L) + (14L * 60_000L) + 9_000L
    val activeTimer = com.example.data.model.EventCountdownTimer(
      id = "t_future",
      title = "جشنواره موسیقی کرمانشاه",
      targetEpochMs = futureTarget,
      categoryScope = com.example.data.model.CountdownScope.MUSIC_NIGHTS.key,
      active = true
    )
    val rem = activeTimer.remainingAt(nowMs)
    assertFalse(rem.isExpired)
    assertEquals(2L, rem.days)
    assertEquals(5L, rem.hours)
    assertEquals(14L, rem.minutes)
    assertEquals(9L, rem.seconds)
    assertTrue(activeTimer.matchesScope("MUSIC_NIGHTS"))
    assertFalse(activeTimer.matchesScope("CLUBS"))

    val expiredTimer = activeTimer.copy(id = "t_past", targetEpochMs = nowMs - 10_000L, categoryScope = "ALL")
    val expRem = expiredTimer.remainingAt(nowMs)
    assertTrue(expRem.isExpired)
    assertEquals(0L, expRem.days)
    assertEquals(0L, expRem.hours)
    assertEquals(0L, expRem.minutes)
    assertEquals(0L, expRem.seconds)
    assertTrue(expiredTimer.matchesScope("CLUBS"))
    assertTrue(expiredTimer.matchesScope("BAND"))
  }

  @Test
  fun jalaliCalendar_handlesLeapYearsAndBidirectionalEpochRoundTrip() {
    assertTrue(JalaliCalendar.isJalaliLeapYear(1403))
    assertEquals(30, JalaliCalendar.daysInJalaliMonth(1403, 12))
    assertFalse(JalaliCalendar.isJalaliLeapYear(1404))
    assertEquals(29, JalaliCalendar.daysInJalaliMonth(1404, 12))

    val epochMs = JalaliCalendar.jalaliDateTimeToEpochMs(
      jy = 1404,
      jm = 3,
      jd = 22,
      hour = 19,
      minute = 30,
      timeZoneId = "Asia/Tehran"
    )
    val parts = JalaliCalendar.epochMsToJalaliParts(epochMs, "Asia/Tehran")
    assertEquals(1404, parts.year)
    assertEquals(3, parts.month)
    assertEquals(22, parts.day)
    assertEquals(19, parts.hour)
    assertEquals(30, parts.minute)
  }

  @Test
  fun serverClock_tracksOffsetAndResetsCleanly() {
    ServerClock.resetForTest()
    val fakeServerEpoch = System.currentTimeMillis() + 300_000L
    ServerClock.syncFromServerEpoch(fakeServerEpoch)
    val delta = ServerClock.nowMs() - System.currentTimeMillis()
    assertTrue(delta > 250_000L && delta < 350_000L)
    ServerClock.resetForTest()
    val resetDelta = kotlin.math.abs(ServerClock.nowMs() - System.currentTimeMillis())
    assertTrue(resetDelta < 5_000L)
  }

  @Test
  fun eventLifecycle_enforcesPublicVisibilityAndCountdownRecalculation() {
    val nowMs = 1_750_000_000_000L
    val draft = MusicEvent(id = "e_draft", status = EventLifecycleStatus.DRAFT.key)
    val scheduled = MusicEvent(id = "e_sched", status = EventLifecycleStatus.SCHEDULED.key, publishAtEpochMs = nowMs + 60_000L)
    val archived = MusicEvent(id = "e_arch", status = EventLifecycleStatus.ARCHIVED.key)
    val published = MusicEvent(id = "e_pub", status = EventLifecycleStatus.PUBLISHED.key, startEpochMs = nowMs + 86_400_000L)
    val cancelled = MusicEvent(id = "e_can", status = EventLifecycleStatus.CANCELLED.key, startEpochMs = nowMs + 86_400_000L)

    assertFalse(draft.isVisibleToPublic(nowMs))
    assertFalse(scheduled.isVisibleToPublic(nowMs))
    assertFalse(archived.isVisibleToPublic(nowMs))
    assertTrue(published.isVisibleToPublic(nowMs))
    assertTrue(cancelled.isVisibleToPublic(nowMs))

    val timer = com.example.data.model.EventCountdownTimer(
      id = "t_ev",
      eventId = published.id,
      targetEpochMs = published.startEpochMs,
      displayPlacement = TimerDisplayPlacement.HOME_AND_EVENT.key,
      active = true
    )
    assertTrue(timer.shouldDisplayAt(nowMs, linkedEvent = published, forHome = true))
    assertFalse(timer.shouldDisplayAt(nowMs, linkedEvent = draft, forHome = true))
    assertEquals(1L, timer.remainingAt(nowMs).days)

    val rescheduled = timer.copy(targetEpochMs = nowMs + 3L * 86_400_000L)
    assertEquals(3L, rescheduled.remainingAt(nowMs).days)
  }

  @Test
  fun posterMediaValidator_rejectsDangerousUrlsAndAllowsSafeImages() {
    assertFalse(PosterMediaValidator.isSafePosterUrl("javascript:alert(1)"))
    assertFalse(PosterMediaValidator.isSafePosterUrl("data:image/svg+xml;base64,PHN2Zz4="))
    assertFalse(PosterMediaValidator.isSafePosterUrl("https://mok.ir/poster.svg"))
    assertFalse(PosterMediaValidator.isSafePosterUrl("https://mok.ir/page.html"))
    assertTrue(PosterMediaValidator.isSafePosterUrl("https://mok.ir/posters/festival.jpg"))
    assertTrue(PosterMediaValidator.isSafePosterUrl("file:///data/user/0/com.example/files/event_posters/p1.jpg"))
    assertFalse(PosterMediaValidator.isSafeOptionalWebUrl("javascript:void(0)"))
    assertTrue(PosterMediaValidator.isSafeOptionalWebUrl(""))
    assertTrue(PosterMediaValidator.isSafeOptionalWebUrl("https://mok.ir/tickets/1"))
  }

  @Test
  fun rbacPermissions_enforceGranularEventAndOwnerRestrictions() {
    val viewerOnly = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.ADMIN,
      role = UserRole.EDITOR,
      permissions = listOf("EVENTS_VIEW")
    )
    assertTrue(viewerOnly.hasPermission("EVENTS_VIEW"))
    assertTrue(viewerOnly.hasPermission("EVENTS"))
    assertFalse(viewerOnly.hasPermission("EVENTS_CREATE"))
    assertFalse(viewerOnly.hasPermission("EVENTS_DELETE"))
    assertFalse(viewerOnly.hasPermission("USERS"))

    val legacyEventsAdmin = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.ADMIN,
      role = UserRole.ADMIN,
      permissions = listOf("EVENTS")
    )
    assertTrue(legacyEventsAdmin.hasPermission("EVENTS_CREATE"))
    assertTrue(legacyEventsAdmin.hasPermission("EVENTS_EDIT"))
    assertTrue(legacyEventsAdmin.hasPermission("EVENTS_POSTERS"))
    assertFalse(legacyEventsAdmin.hasPermission("PAGES"))
  }

  @Test
  fun mokAccessPolicy_canAccessSubscribedSpaceChat_enforcesActiveSubscriptionOnHouseAndClubRooms() {
    val nowMs = 1_750_000_000_000L
    val guest = PortalAuthSession(authenticated = false)
    val user = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "u_sub_1",
      phone = "09181112233",
      role = UserRole.USER
    )
    val admin = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.ADMIN,
      userId = "owner_1",
      role = UserRole.OWNER
    )
    val houseRoom = com.example.data.model.ChatRoom(
      id = "room_house_violin",
      title = "خانه ویولن",
      roomType = "HOUSE",
      scopeKey = "house_violin"
    )
    val clubRoom = com.example.data.model.ChatRoom(
      id = "room_club_traditional",
      title = "کلوب سنتی",
      roomType = "CLUB",
      scopeKey = "venue_club_traditional"
    )
    val groupRoom = com.example.data.model.ChatRoom(
      id = "room_group_1",
      title = "گروه هم‌نوازی",
      roomType = "GROUP"
    )

    // Guest blocked everywhere
    assertTrue(com.example.data.model.MokAccessPolicy.canAccessSubscribedSpaceChat(guest, houseRoom, emptyList(), nowMs) is com.example.data.model.AccessCheckResult.Denied)
    assertTrue(com.example.data.model.MokAccessPolicy.canAccessSubscribedSpaceChat(guest, groupRoom, emptyList(), nowMs) is com.example.data.model.AccessCheckResult.Denied)

    // User without active subscription blocked on HOUSE & CLUB, allowed on GROUP
    assertTrue(com.example.data.model.MokAccessPolicy.canAccessSubscribedSpaceChat(user, houseRoom, emptyList(), nowMs) is com.example.data.model.AccessCheckResult.Denied)
    assertTrue(com.example.data.model.MokAccessPolicy.canAccessSubscribedSpaceChat(user, clubRoom, emptyList(), nowMs) is com.example.data.model.AccessCheckResult.Denied)
    assertEquals(com.example.data.model.AccessCheckResult.Allowed, com.example.data.model.MokAccessPolicy.canAccessSubscribedSpaceChat(user, groupRoom, emptyList(), nowMs))

    // Pending or expired membership stays denied
    val pendingHouseMem = com.example.data.model.SpaceSubscriptionMember(
      id = "m_pend",
      targetType = "HOUSE",
      targetId = "house_violin",
      userId = "u_sub_1",
      status = "PENDING_APPROVAL",
      expiresAtEpochMs = nowMs + 86_400_000L
    )
    val expiredClubMem = com.example.data.model.SpaceSubscriptionMember(
      id = "m_exp",
      targetType = "CLUB",
      targetId = "venue_club_traditional",
      userId = "u_sub_1",
      status = "ACTIVE",
      expiresAtEpochMs = nowMs - 1_000L
    )
    assertTrue(com.example.data.model.MokAccessPolicy.canAccessSubscribedSpaceChat(user, houseRoom, listOf(pendingHouseMem), nowMs) is com.example.data.model.AccessCheckResult.Denied)
    assertTrue(com.example.data.model.MokAccessPolicy.canAccessSubscribedSpaceChat(user, clubRoom, listOf(expiredClubMem), nowMs) is com.example.data.model.AccessCheckResult.Denied)

    // Active non-expired membership unlocks HOUSE & CLUB; Admin always allowed
    val activeHouseMem = pendingHouseMem.copy(id = "m_act_h", status = "ACTIVE")
    val activeClubMem = expiredClubMem.copy(id = "m_act_c", expiresAtEpochMs = nowMs + 86_400_000L)
    assertEquals(com.example.data.model.AccessCheckResult.Allowed, com.example.data.model.MokAccessPolicy.canAccessSubscribedSpaceChat(user, houseRoom, listOf(activeHouseMem), nowMs))
    assertEquals(com.example.data.model.AccessCheckResult.Allowed, com.example.data.model.MokAccessPolicy.canAccessSubscribedSpaceChat(user, clubRoom, listOf(activeClubMem), nowMs))
    assertEquals(com.example.data.model.AccessCheckResult.Allowed, com.example.data.model.MokAccessPolicy.canAccessSubscribedSpaceChat(admin, houseRoom, emptyList(), nowMs))
  }

  @Test
  fun performancesClubs_validationCatalogAndStatusMapping_workCorrectly() {
    assertEquals(4, com.example.ui.screens.PerformancesClubsCatalog.mainCategories.size)
    assertEquals(
      listOf("باشگاه عمومی", "باشگاه تخصصی", "برگزیدگان", "شرکت در رویداد"),
      com.example.ui.screens.PerformancesClubsCatalog.mainCategories.map { it.title }
    )
    assertEquals(6, com.example.ui.screens.PerformancesClubsCatalog.specializedClubs.size)
    assertEquals(
      listOf("باشگاه پاپ", "باشگاه راک", "باشگاه کلاسیک", "باشگاه سنتی", "باشگاه محلی", "باشگاه تلفیقی"),
      com.example.ui.screens.PerformancesClubsCatalog.specializedClubs.map { it.title }
    )
    assertEquals("09123456789", com.example.ui.screens.normalizeAndValidateIranianMobile("09123456789"))
    assertEquals("09123456789", com.example.ui.screens.normalizeAndValidateIranianMobile("۰۹۱۲-۳۴۵-۶۷۸۹"))
    assertEquals("09183596901", com.example.ui.screens.normalizeAndValidateIranianMobile("+989183596901"))
    assertEquals(null, com.example.ui.screens.normalizeAndValidateIranianMobile("12345"))
    assertEquals(null, com.example.ui.screens.normalizeAndValidateIranianMobile("02188776655"))
    assertEquals("MEMBERSHIP", com.example.data.repository.BetmoRepository.normalizeSqlRequestType("CLUB_MEMBERSHIP"))
    assertEquals("MEMBERSHIP", com.example.data.repository.BetmoRepository.normalizeSqlRequestType("MEMBERSHIP"))
    assertEquals("در انتظار بررسی", com.example.data.model.UserRequestStatus.labelFa(com.example.data.model.UserRequestStatus.NEW))
  }

  @Test
  fun eventsCleanupAndPolling_preservesCleanStateAndTogglesVotes() = runBlocking {
    val visibleHubEvents = com.example.data.model.MokEventKey.entries.filter {
      it != com.example.data.model.MokEventKey.ORG_MUSIC_EVENTS
    }
    assertEquals(5, visibleHubEvents.size)
    assertFalse(visibleHubEvents.contains(com.example.data.model.MokEventKey.ORG_MUSIC_EVENTS))

    val defaultDebate = com.example.data.model.EventsRedesignSeedData.defaultDebateTopic
    assertEquals("", defaultDebate.viewpointTitle)
    assertEquals("", defaultDebate.viewpointText)
    assertEquals("", defaultDebate.scheduleText)
    assertEquals("", defaultDebate.judgesSummary)

    assertEquals("رای موافق", com.example.data.model.EventParticipationRole.DEBATE_VOTE_AGREE.titleFa)
    assertEquals("رای موافق", com.example.data.model.EventParticipationRole.DEBATE_VOTE_AGREE.actionLabelFa)
    assertEquals("رای مخالف", com.example.data.model.EventParticipationRole.DEBATE_VOTE_DISAGREE.titleFa)
    assertEquals("رای مخالف", com.example.data.model.EventParticipationRole.DEBATE_VOTE_DISAGREE.actionLabelFa)

    assertTrue(com.example.data.model.EventsRedesignSeedData.defaultOunBaManNeeds.isEmpty())
    assertTrue(com.example.data.model.EventsRedesignSeedData.defaultOunBaManViewpoints.isEmpty())

    val communityRepo = com.example.data.repository.BtmoCommunityRepository(db = null)
    val guestSession = PortalAuthSession()
    communityRepo.submitChairVote(guestSession, "debate_main", previousVote = null, voteAgree = true).getOrThrow()
    var meta = communityRepo.observeChairMetaConfigs().first().first { it.chairId == "debate_main" }
    assertEquals(1, meta.agreeCount)
    assertEquals(0, meta.disagreeCount)

    communityRepo.submitChairVote(guestSession, "debate_main", previousVote = "AGREE", voteAgree = false).getOrThrow()
    meta = communityRepo.observeChairMetaConfigs().first().first { it.chairId == "debate_main" }
    assertEquals(0, meta.agreeCount)
    assertEquals(1, meta.disagreeCount)
  }

  @Test
  fun musicClinic_catalogCategoriesAndExactNineTopics_matchSpecification() = runBlocking {
    assertEquals(
      "اگر در نوازندگی خود مشکلاتی را می‌بینید که خودتان قادر به اصلاح آن نیستید و از طرفی تاکنون راه‌حل مناسبی برای آن نیافته‌اید، اینجا مشکل خود را مطرح نمایید. اینجا پر است از راهکارهای مدرن که تاکنون درباره آن نشنیده‌اید.",
      SeedData.musicClinicMainDescription
    )

    assertEquals(3, SeedData.defaultMusicClinicCategories.size)
    assertEquals(
      listOf(
        Triple("فریلنسری", "Freelancing", "بهبود نوازندگی"),
        Triple("تمرین‌های ذهنی", "Mental Exercises", "ترمیم نوازندگی"),
        Triple("یادگیری", "Learn to Learn", "درمان نوازندگی")
      ),
      SeedData.defaultMusicClinicCategories.map { Triple(it.titleFa, it.titleEn, it.phraseFa) }
    )

    val expectedTopics = listOf(
      "ترس از اجرا و استرس هنگام اجرا",
      "ناتوانی در حفظ ریتم و زمان‌بندی",
      "فراموشی نت‌ها و توالی قطعه",
      "ترس از شروع نوازندگی",
      "نیاز به مشاوره برای شروع آموزش موسیقی",
      "فالش خواندن یا اجرای خارج از کوک",
      "ناتوانی در اجرای صحیح قطعات",
      "ناآشنایی با تمرین‌های ذهنی و روش‌های آموزش ذهن",
      "عدم آمادگی ذهنی برای نوازندگی و اجرا"
    )
    assertEquals(9, SeedData.defaultMusicClinicProblems.size)
    assertEquals(expectedTopics, SeedData.defaultMusicClinicProblems.map { it.title })
    assertTrue(SeedData.defaultMusicClinicProblems.all { it.description.isEmpty() && it.subgroups.isEmpty() && it.active })

    val communityRepo = com.example.data.repository.BtmoCommunityRepository(db = null)
    val observed = communityRepo.observeMusicClinicProblems(isEditor = false).first()
    assertEquals(expectedTopics, observed.map { it.title })
    assertTrue(observed.all { it.description.isEmpty() && it.subgroups.isEmpty() })
  }

  @Test
  fun backendEndpointResolution_allowsPrimaryEndpointAndBlocksUntrustedCleartext() {
    assertEquals(
      "http://5.160.203.192:8080",
      AdminAuthClient.DEFAULT_PRIMARY_BACKEND_URL
    )
    assertEquals(
      "http://5.160.203.192:8080",
      AdminAuthClient.baseUrlOrNull(null)
    )
    assertEquals(
      "http://5.160.203.192:8080",
      AdminAuthClient.baseUrlOrNull("http://5.160.203.192:8080/")
    )
    assertEquals(
      "https://api.example.com",
      AdminAuthClient.baseUrlOrNull("https://api.example.com/")
    )
    assertEquals(null, AdminAuthClient.baseUrlOrNull("NOT_CONFIGURED"))
    assertEquals(null, AdminAuthClient.baseUrlOrNull(""))
    assertEquals(null, AdminAuthClient.baseUrlOrNull("http://untrusted.example.com:8080"))
  }

  @Test
  fun rbacRolesAndFailClosedSessionGuards_enforceOwnerAdminUserHierarchy() {
    assertEquals("مالک", UserRole.OWNER.persianLabel)
    assertEquals("مدیر / ادمین", UserRole.ADMIN.persianLabel)
    assertEquals("کاربر عادی", UserRole.USER.persianLabel)
    assertEquals(UserRole.OWNER, UserRole.fromRaw("مالک"))
    assertEquals(UserRole.ADMIN, UserRole.fromRaw("مدیر / ادمین"))
    assertEquals(UserRole.USER, UserRole.fromRaw("کاربر عادی"))

    val ownerSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.ADMIN,
      userId = "owner_09189282867",
      displayName = "سهیل دولتمندی",
      phone = "09189282867",
      phoneVerified = true,
      username = "soheil.dolatmandi",
      role = UserRole.OWNER,
      roleLabel = UserRole.OWNER.persianLabel,
      permissions = listOf("ALL"),
      token = "tok_owner"
    )
    assertTrue(ownerSession.isAdminSession)
    assertTrue(ownerSession.isOwner)
    assertFalse(ownerSession.isAdmin)
    assertTrue(ownerSession.isAdminOrOwner)
    assertTrue(ownerSession.canManageAdminsAndRoles)

    val adminSession = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.ADMIN,
      userId = "admin_09183596901",
      displayName = "زهرا آرام",
      phone = "09183596901",
      phoneVerified = true,
      username = "zahra.aram",
      role = UserRole.ADMIN,
      roleLabel = UserRole.ADMIN.persianLabel,
      permissions = listOf("PAGES", "MEDIA", "NEWS", "EVENTS", "CAMPAIGNS", "REQUESTS", "CHAIRS", "TIMERS"),
      token = "tok_admin"
    )
    assertTrue(adminSession.isAdminSession)
    assertFalse(adminSession.isOwner)
    assertTrue(adminSession.isAdmin)
    assertTrue(adminSession.isAdminOrOwner)
    assertFalse(adminSession.canManageAdminsAndRoles)
    assertTrue(adminSession.hasPermission("EVENTS"))

    val revokedOwner = ownerSession.copy(isRevoked = true)
    assertFalse(revokedOwner.isAdminSession)
    assertFalse(revokedOwner.isOwner)
    assertFalse(revokedOwner.canManageAdminsAndRoles)

    val regularUser = PortalAuthSession(
      authenticated = true,
      audience = AuthAudience.USER,
      userId = "user_1",
      displayName = "کاربر تست",
      phone = "09120000000",
      phoneVerified = true,
      role = UserRole.USER,
      roleLabel = UserRole.USER.persianLabel,
      token = "tok_user"
    )
    assertFalse(regularUser.isAdminSession)
    assertFalse(regularUser.isOwner)
    assertFalse(regularUser.isAdmin)
    assertFalse(regularUser.isAdminOrOwner)
    assertFalse(regularUser.canManageAdminsAndRoles)
    assertFalse(regularUser.hasPermission("EVENTS"))
  }

  @Test
  fun offlineSyncFallback_whenBackendUnavailableWithoutCache_preservesDefaultsAndReportsFailure() = runBlocking {
    val tempDir = Files.createTempDirectory("mok_offline_test").toFile()
    try {
      val repo = BetmoRepository(db = null, cacheDirectory = tempDir)
      assertFalse(repo.hasOfflineCache())
      val (hydrated, cachedTs) = repo.hydrateFromOfflineCache()
      assertFalse(hydrated)
      assertEquals(0L, cachedTs)

      val result = repo.synchronizeWithBackend(
        session = PortalAuthSession(),
        overrideBaseUrl = "NOT_CONFIGURED"
      )
      assertFalse(result.synced)
      assertFalse(result.fromCacheFallback)
      assertFalse(result.sessionInvalidated)

      val events = repo.observeEvents(isEditor = false).first()
      assertTrue(events.isNotEmpty())
      val defaultState = BackendSyncState()
      assertEquals(SyncConnectionStatus.OFFLINE, defaultState.status)
      assertTrue(defaultState.usingDefaultSeedData)
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun newClubs_fusionAndFolk_existIndependentlyWithoutDuplicatesAndEnforceMembershipChatAccess() = runBlocking {
    val clubVenues = SeedData.defaultVenues.filter { it.venueType == "CLUB" }
    assertEquals(6, clubVenues.size)
    assertEquals(
      setOf(
        "venue_club_traditional",
        "venue_club_pop",
        "venue_club_rock",
        "venue_club_classic",
        "venue_club_fusion",
        "venue_club_folk"
      ),
      clubVenues.map { it.id }.toSet()
    )
    assertEquals("کلوب تلفیقی", clubVenues.first { it.id == "venue_club_fusion" }.name)
    assertEquals("کلوب محلی", clubVenues.first { it.id == "venue_club_folk" }.name)
    assertEquals(6, SeedData.defaultClubSubscriptionConfigs.size)

    // Repository observeVenues preserves all 6 canonical clubs with zero duplicate club categories
    val repo = BetmoRepository(db = null)
    val observedClubs = repo.observeVenues(isEditor = false).first().filter { it.venueType == "CLUB" }
    assertEquals(6, observedClubs.size)
    assertEquals(6, observedClubs.map { com.example.data.model.MokSpaceMappings.resolveGenreClubId(it.id) }.toSet().size)

    // Exclusive club chat access: denied for non-member, pending, rejected; allowed for active section membership or preserved legacy membership
    val user = PortalAuthSession(authenticated = true, userId = "u_club_test", phone = "09180001122")
    val fusionRoom = SeedData.defaultChatRooms.first { it.id == "room_club_fusion" }
    val folkRoom = SeedData.defaultChatRooms.first { it.id == "room_club_folk" }
    val nowMs = 1_800_000_000_000L

    assertTrue(
      com.example.data.model.MokAccessPolicy.canAccessSubscribedSpaceChat(
        session = user,
        room = fusionRoom,
        spaceMemberships = emptyList(),
        nowMs = nowMs,
        sectionMemberships = emptyList()
      ) is com.example.data.model.AccessCheckResult.Denied
    )

    val pendingFusion = com.example.data.model.SectionMembershipItem(
      id = "sm_p_1",
      userId = user.userId,
      sectionType = com.example.data.model.SectionType.CLUB,
      sectionId = "venue_club_fusion",
      status = com.example.data.model.SectionMembershipStatus.PENDING
    )
    assertTrue(
      com.example.data.model.MokAccessPolicy.canAccessSubscribedSpaceChat(
        session = user,
        room = fusionRoom,
        spaceMemberships = emptyList(),
        nowMs = nowMs,
        sectionMemberships = listOf(pendingFusion)
      ) is com.example.data.model.AccessCheckResult.Denied
    )

    val activeFusion = pendingFusion.copy(status = com.example.data.model.SectionMembershipStatus.ACTIVE)
    assertEquals(
      com.example.data.model.AccessCheckResult.Allowed,
      com.example.data.model.MokAccessPolicy.canAccessSubscribedSpaceChat(
        session = user,
        room = fusionRoom,
        spaceMemberships = emptyList(),
        nowMs = nowMs,
        sectionMemberships = listOf(activeFusion)
      )
    )
    // Independence: approved for fusion does NOT unlock folk!
    assertTrue(
      com.example.data.model.MokAccessPolicy.canAccessSubscribedSpaceChat(
        session = user,
        room = folkRoom,
        spaceMemberships = emptyList(),
        nowMs = nowMs,
        sectionMemberships = listOf(activeFusion)
      ) is com.example.data.model.AccessCheckResult.Denied
    )

    // Rejected with allowResubmit=false stays denied
    val rejectedFolk = com.example.data.model.SectionMembershipItem(
      id = "sm_r_1",
      userId = user.userId,
      sectionType = com.example.data.model.SectionType.CLUB,
      sectionId = "venue_club_folk",
      status = com.example.data.model.SectionMembershipStatus.REJECTED,
      allowResubmit = false
    )
    assertTrue(
      com.example.data.model.MokAccessPolicy.canAccessSubscribedSpaceChat(
        session = user,
        room = folkRoom,
        spaceMemberships = emptyList(),
        nowMs = nowMs,
        sectionMemberships = listOf(rejectedFolk)
      ) is com.example.data.model.AccessCheckResult.Denied
    )
  }
}


