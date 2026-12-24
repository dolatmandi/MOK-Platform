package com.example.ui.halls

import androidx.compose.ui.graphics.Color
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveHallsV2Test {

    @Test
    fun lifecycleStates_classifyLiveScheduledAndClosedAccurately() {
        assertEquals(HallLifecycleState.LIVE, HallLifecycleState.fromWire("live"))
        assertTrue(HallLifecycleState.LIVE.isLive)
        assertFalse(HallLifecycleState.COUNTDOWN.isLive)
        assertTrue(HallLifecycleState.COUNTDOWN.isScheduledOrCountdown)
        assertTrue(HallLifecycleState.SCHEDULED.isScheduledOrCountdown)
        assertTrue(HallLifecycleState.CANCELLED.isClosedOrEnded)
        assertTrue(HallLifecycleState.FINISHED.isClosedOrEnded)
        assertTrue(HallLifecycleState.INACTIVE.isClosedOrEnded)
        assertTrue(HallLifecycleState.ARCHIVED.isClosedOrEnded)
        assertEquals(HallLifecycleState.INACTIVE, HallLifecycleState.fromWire("UNKNOWN_VALUE"))
    }

    @Test
    fun isActuallyLive_strictlyRequiresLiveStatusAndActiveSession() {
        val activeLive = MusicHallLiveSummary(liveId = "live_1", title = "Concert", status = "LIVE", viewerCount = 42)
        val endedLive = activeLive.copy(status = "ENDED")

        val realLiveHall = MusicHall(hallId = "h1", name = "A", status = "LIVE", hasActiveLive = true, activeLive = activeLive)
        assertTrue(realLiveHall.isActuallyLive)

        assertFalse(realLiveHall.copy(status = "COUNTDOWN").isActuallyLive)
        assertFalse(realLiveHall.copy(status = "SCHEDULED").isActuallyLive)
        assertFalse(realLiveHall.copy(status = "OPEN").isActuallyLive)
        assertFalse(realLiveHall.copy(status = "FINISHED").isActuallyLive)
        assertFalse(realLiveHall.copy(status = "CANCELLED").isActuallyLive)
        assertFalse(realLiveHall.copy(hasActiveLive = false).isActuallyLive)
        assertFalse(realLiveHall.copy(activeLive = null).isActuallyLive)
        assertFalse(realLiveHall.copy(activeLive = endedLive).isActuallyLive)
    }

    @Test
    fun optionalHallFields_hideCleanlyWhenBlank() {
        val minimalHall = MusicHall(hallId = "h_min", name = "Minimal", activityType = "", introTitle = "", eventType = "")
        assertEquals("", minimalHall.displayEventType)
        assertEquals("", minimalHall.displayLocation)
        assertEquals("", minimalHall.displayTimeRange)

        val fullHall = MusicHall(
            hallId = "h_full",
            name = "Full",
            eventType = "کنسرت پاپ",
            location = "کرمانشاه",
            address = "بلوار مصطفی امامی",
            eventDate = "1405/10/09",
            startTime = "20:00",
            endTime = "23:00"
        )
        assertEquals("کنسرت پاپ", fullHall.displayEventType)
        assertEquals("کرمانشاه، بلوار مصطفی امامی", fullHall.displayLocation)
        assertEquals("1405/10/09 — 20:00 الی 23:00", fullHall.displayTimeRange)
    }

    @Test
    fun themeConfig_enforcesSemanticGreenLiveRingInvariantEvenWhenOverridden() {
        val json = JSONObject().apply {
            put("preset_key", "CUSTOM")
            put("label_fa", "Custom Red")
            put(
                "colors",
                JSONObject().apply {
                    put("background", "#100505")
                    put("primary_accent", "#EC4899")
                    put("live_ring", "#FF0000") // Attempt to override LIVE ring to red
                }
            )
        }
        val parsed = LiveHallsThemeConfig.fromJson(json)
        assertEquals("CUSTOM", parsed.presetKey)
        assertEquals(LiveRingEmerald, parsed.colors.liveRing)
        assertEquals(LiveRingEmerald, parsed.colors.semanticLiveRing)
        assertEquals(Color(0xFF100505), parsed.colors.background)
        assertEquals(Color(0xFFEC4899), parsed.colors.primaryAccent)
    }

    @Test
    fun allThemePresets_preserveGreenLiveRing() {
        assertEquals(4, LiveHallsThemeConfig.AllPresets.size)
        LiveHallsThemeConfig.AllPresets.forEach { preset ->
            assertEquals(LiveRingEmerald, preset.colors.liveRing)
            assertEquals(LiveRingEmerald, preset.colors.semanticLiveRing)
        }
    }

    @Test
    fun hexColorHelpers_roundTripCleanly() {
        val gold = Color(0xFFD9B44A)
        assertEquals("#D9B44A", gold.toHexRgb())
        assertEquals(gold, parseHexColor("#D9B44A", Color.Black))
        assertEquals(Color.Cyan, parseHexColor("invalid", Color.Cyan))
    }

    @Test
    fun persianDigitFormatting_worksAsExpected() {
        assertEquals("۲,۴۵۰", formatPersianCount(2450))
        assertEquals("۱۲۰", formatPersianCount(120))
        assertEquals("۱۴۰۵/۱۰/۰۹", toPersianDigits("1405/10/09"))
    }

    @Test
    fun kermanshahDirectory_containsOnlyUnactivatedRealVenuesWithoutFakePhotos() {
        val venues = KermanshahVenueDirectory.verifiedPublicVenues
        assertTrue(venues.size >= 10)
        venues.forEach { v ->
            assertTrue(v.name.isNotBlank())
            assertTrue(v.address.contains("کرمانشاه"))
            assertTrue(v.sourceLabel.isNotBlank())
            val draft = v.toInactiveHallDraft()
            assertEquals("INACTIVE", draft.status)
            assertEquals("", draft.coverImageUrl)
            assertFalse(draft.isActuallyLive)
        }
    }

    @Test
    fun kermanshahDirectory_duplicateMatchingNormalizesPersianVariantsAndPhones() {
        val existing = listOf(
            MusicHall(hallId = "h_1", name = "تالار شاهکار", phone = "09183311309", status = "INACTIVE"),
            MusicHall(hallId = "h_2", name = "باغ تالار عروسى دهكده باران", status = "OPEN")
        )
        val shahkar = KermanshahVenueDirectory.verifiedPublicVenues.first { it.suggestionId == "ksh_shahkar" }
        val baran = KermanshahVenueDirectory.verifiedPublicVenues.first { it.suggestionId == "ksh_dehkadeh_baran" }
        val entezar = KermanshahVenueDirectory.verifiedPublicVenues.first { it.suggestionId == "ksh_entezar" }

        assertEquals("h_1", KermanshahVenueDirectory.findMatchingExistingHall(shahkar, existing)?.hallId)
        assertEquals("h_2", KermanshahVenueDirectory.findMatchingExistingHall(baran, existing)?.hallId)
        assertEquals(null, KermanshahVenueDirectory.findMatchingExistingHall(entezar, existing))
    }

    @Test
    fun customTheme_preservesAllColorTokensAndGreenLiveRing() {
        val json = JSONObject().apply {
            put("preset_key", "CUSTOM")
            put(
                "colors",
                JSONObject().apply {
                    put("background", "#08090C")
                    put("surface", "#12151C")
                    put("card_background", "#181C26")
                    put("border", "#2D3442")
                    put("primary_accent", "#C084FC")
                    put("secondary_accent", "#F472B6")
                    put("text_primary", "#FFFFFF")
                    put("text_secondary", "#9CA3AF")
                    put("button_background", "#C084FC")
                    put("button_text", "#0A0A0C")
                    put("inactive_ring", "#4B5563")
                    put("scheduled_dot", "#F472B6")
                    put("live_ring", "#FF1111")
                }
            )
        }
        val parsed = LiveHallsThemeConfig.fromJson(json)
        assertEquals(Color(0xFF9CA3AF), parsed.colors.textSecondary)
        assertEquals(Color(0xFF4B5563), parsed.colors.inactiveRing)
        assertEquals(Color(0xFFF472B6), parsed.colors.scheduledDot)
        assertEquals(LiveRingEmerald, parsed.colors.liveRing)
    }
}
