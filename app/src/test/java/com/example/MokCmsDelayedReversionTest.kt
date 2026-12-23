package com.example

import com.example.ui.cms.MokCmsConfig
import com.example.ui.cms.MokCmsStore
import com.example.ui.cms.MokCmsSyncDiagnostics
import com.example.ui.cms.MokComponentVisibility
import com.example.ui.cms.resolveCmsDisplayText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests verifying elimination of delayed CMS text reversion,
 * out-of-order concurrent GET race protection, legacy portal bundle isolation,
 * cache hydration gating, rollback safety, locale isolation, and safe diagnostic redaction.
 */
class MokCmsDelayedReversionTest {

    @Test
    fun delayedPortalBundleNeverRevertsAuthoritativeOrSavedTexts() {
        val store = MokCmsStore(initialLocale = "fa")

        // Server confirms a newly edited text
        store.applyServerConfirmedElement(
            serverConfig = null,
            componentId = "home_hero_card",
            fieldValues = mapOf("home.hero.title" to "عنوان جدید"),
            serverUpdatedAtMs = 1_000L,
            locale = "fa"
        )
        assertEquals("عنوان جدید", store.currentConfig("fa").textOverrides["home.hero.title"])

        // 30s background auto-sync delivers a legacy portal bundle with OLD text
        // and even a NEWER timestamp (e.g., server clock skew / unrelated portal save).
        val stalePortalBundle = MokCmsConfig(
            locale = "fa",
            textOverrides = mapOf("home.hero.title" to "عنوان قدیمی"),
            visibilityOverrides = mapOf("promo_banner" to MokComponentVisibility(isHidden = true)),
            updatedAtEpochMs = 5_000L
        )
        val merged = store.applyRemotePortalBundleConfig(
            remote = stalePortalBundle,
            locale = "fa",
            expectedGeneration = null
        )

        // Visibility diff is accepted, textOverrides MUST stay untouched.
        assertTrue(merged)
        assertEquals("عنوان جدید", store.currentConfig("fa").textOverrides["home.hero.title"])
        assertEquals(true, store.currentConfig("fa").visibilityOverrides["promo_banner"]?.isHidden)
    }

    @Test
    fun delayedPortalBundleWithSameVisibilityReturnsFalseAndPreservesNetworkTexts() {
        val store = MokCmsStore(initialLocale = "fa")
        val gen = store.nextGeneration("fa")
        store.applyAuthoritativePublicTexts(
            locale = "fa",
            remoteTexts = mapOf("hall.header.title" to "تالار زنده"),
            serverUpdatedAtMs = 2_000L,
            expectedGeneration = gen
        )

        val staleBundle = MokCmsConfig(
            locale = "fa",
            textOverrides = mapOf("hall.header.title" to "تالار قدیمی"),
            visibilityOverrides = emptyMap(),
            updatedAtEpochMs = 9_999L
        )
        assertFalse(store.applyRemotePortalBundleConfig(staleBundle, locale = "fa"))
        assertEquals("تالار زنده", store.currentConfig("fa").textOverrides["hall.header.title"])
    }

    @Test
    fun outOfOrderConcurrentGetCannotOverwriteNewerGet() {
        val store = MokCmsStore(initialLocale = "fa")
        val seq10 = store.nextGeneration("fa")
        val seq11 = store.nextGeneration("fa")

        // Newer GET #11 finishes first
        val applied11 = store.applyAuthoritativePublicTexts(
            locale = "fa",
            remoteTexts = mapOf("event.card.title" to "متن نسخه ۱۱"),
            expectedGeneration = seq11
        )
        assertNotNull(applied11)
        assertEquals("متن نسخه ۱۱", store.currentConfig("fa").textOverrides["event.card.title"])
        assertEquals(seq11, store.latestAppliedSeq("fa"))

        // Older GET #10 arrives late -> MUST be rejected
        val applied10 = store.applyAuthoritativePublicTexts(
            locale = "fa",
            remoteTexts = mapOf("event.card.title" to "متن قدیمی نسخه ۱۰"),
            expectedGeneration = seq10
        )
        assertNull(applied10)
        assertEquals("متن نسخه ۱۱", store.currentConfig("fa").textOverrides["event.card.title"])
        assertEquals(seq11, store.latestAppliedSeq("fa"))
    }

    @Test
    fun prePostGetArrivingAfterPostIsRejected() {
        val store = MokCmsStore(initialLocale = "fa")
        val prePostGetSeq = store.nextGeneration("fa")

        // User saves new value before the in-flight GET completes
        store.applyServerConfirmedElement(
            serverConfig = null,
            componentId = "panjereh_title",
            fieldValues = mapOf("panjereh.title" to "پنجره ویرایش‌شده"),
            locale = "fa"
        )
        val mutationSeq = store.latestMutationSeq("fa")
        assertTrue(mutationSeq > prePostGetSeq)

        // Pre-POST GET finishes later with old value -> MUST be rejected
        val rejected = store.applyAuthoritativePublicTexts(
            locale = "fa",
            remoteTexts = mapOf("panjereh.title" to "پنجره قدیمی"),
            expectedGeneration = prePostGetSeq
        )
        assertNull(rejected)
        assertEquals("پنجره ویرایش‌شده", store.currentConfig("fa").textOverrides["panjereh.title"])
    }

    @Test
    fun incompleteServerConfigInPostResponseRetainsSavedValue() {
        val store = MokCmsStore(initialLocale = "fa")
        val incompleteServerConfig = MokCmsConfig(
            locale = "fa",
            textOverrides = mapOf("other.key" to "مقدار دیگر"),
            updatedAtEpochMs = 100L
        )
        store.applyServerConfirmedElement(
            serverConfig = incompleteServerConfig,
            componentId = "card_btn",
            fieldValues = mapOf("card.button.label" to "ثبت نهایی"),
            locale = "fa"
        )

        val current = store.currentConfig("fa")
        assertEquals("ثبت نهایی", current.textOverrides["card.button.label"])
        assertEquals("مقدار دیگر", current.textOverrides["other.key"])
        assertEquals("optimistic", store.sourceForKey("card.button.label", "fa"))
    }

    @Test
    fun multipleIndependentKeysArePreservedAndResolvedCorrectly() {
        val store = MokCmsStore(initialLocale = "fa")
        store.applyServerConfirmedElement(
            serverConfig = null,
            componentId = "k1",
            fieldValues = mapOf("screen.key_a" to "مقدار الف"),
            locale = "fa"
        )
        store.applyServerConfirmedElement(
            serverConfig = null,
            componentId = "k2",
            fieldValues = mapOf("screen.key_b" to "مقدار ب"),
            locale = "fa"
        )
        val cfg = store.currentConfig("fa")
        assertEquals("مقدار الف", resolveCmsDisplayText(cfg, "screen.key_a", "پیش‌فرض الف"))
        assertEquals("مقدار ب", resolveCmsDisplayText(cfg, "screen.key_b", "پیش‌فرض ب"))
        assertEquals("پیش‌فرض ج", resolveCmsDisplayText(cfg, "screen.key_c", "پیش‌فرض ج"))
    }

    @Test
    fun rollbackAndEmptyAuthoritativeMapAreHonoredAndNotResurrected() {
        val store = MokCmsStore(initialLocale = "fa")
        store.applyServerConfirmedElement(
            serverConfig = null,
            componentId = "hero",
            fieldValues = mapOf("hero.subtitle" to "زیرعنوان موقت"),
            locale = "fa"
        )
        val preRollbackGen = store.nextGeneration("fa")
        store.invalidateKey("hero.subtitle", locale = "fa")
        assertFalse(store.currentConfig("fa").textOverrides.containsKey("hero.subtitle"))
        assertEquals("default", store.sourceForKey("hero.subtitle", "fa"))

        // Older GET cannot resurrect rolled-back key
        assertNull(
            store.applyAuthoritativePublicTexts(
                locale = "fa",
                remoteTexts = mapOf("hero.subtitle" to "زیرعنوان موقت"),
                expectedGeneration = preRollbackGen
            )
        )
        assertFalse(store.currentConfig("fa").textOverrides.containsKey("hero.subtitle"))

        // Empty authoritative map `{}` at a newer seq clears remaining keys
        val freshGen = store.nextGeneration("fa")
        store.applyServerConfirmedElement(
            serverConfig = null,
            componentId = "temp",
            fieldValues = mapOf("temp.key" to "موقت"),
            locale = "fa"
        )
        val newestEmptyGen = store.nextGeneration("fa")
        val cleared = store.applyAuthoritativePublicTexts(
            locale = "fa",
            remoteTexts = emptyMap(),
            expectedGeneration = newestEmptyGen
        )
        assertNotNull(cleared)
        assertTrue(store.currentConfig("fa").textOverrides.isEmpty())
        assertTrue(freshGen < newestEmptyGen)
    }

    @Test
    fun failedRefreshPreservesLastValidState() {
        val store = MokCmsStore(initialLocale = "fa")
        val gen = store.nextGeneration("fa")
        store.applyAuthoritativePublicTexts(
            locale = "fa",
            remoteTexts = mapOf("nav.home" to "خانه سفارشی"),
            expectedGeneration = gen
        )
        store.markSyncStarted("fa")
        store.markSyncFailed("fa", errorMessage = "timeout", lastSavedOnServerKey = "nav.home")

        assertEquals("خانه سفارشی", store.currentConfig("fa").textOverrides["nav.home"])
        assertTrue(store.syncState.value.hasPendingRetry)
        assertFalse(store.syncState.value.isSyncing)
    }

    @Test
    fun localeIsolationAndDelayedDataStoreHydrationGuard() {
        val store = MokCmsStore(initialLocale = "fa")
        val coldStartGen = store.currentGeneration("fa")

        val genFa = store.nextGeneration("fa")
        store.applyAuthoritativePublicTexts(
            locale = "fa",
            remoteTexts = mapOf("app.title" to "عنوان فارسی"),
            expectedGeneration = genFa
        )
        // Delayed DataStore hydration started at cold start MUST be rejected
        assertFalse(
            store.applySeededCacheIfFresh(
                cached = MokCmsConfig(locale = "fa", textOverrides = mapOf("app.title" to "کش قدیمی")),
                locale = "fa",
                expectedGeneration = coldStartGen
            )
        )
        assertEquals("عنوان فارسی", store.currentConfig("fa").textOverrides["app.title"])

        // Switching to English must not leak Persian overrides
        store.setLocale("en")
        assertFalse(store.currentConfig("en").textOverrides.containsKey("app.title"))
        val genEn = store.nextGeneration("en")
        store.applyAuthoritativePublicTexts(
            locale = "en",
            remoteTexts = mapOf("app.title" to "English Title"),
            expectedGeneration = genEn
        )
        assertEquals("English Title", store.currentConfig("en").textOverrides["app.title"])
        assertEquals("عنوان فارسی", store.currentConfig("fa").textOverrides["app.title"])
    }

    @Test
    fun diagnosticSafePreviewRedactsTokensUrlsAndLongValues() {
        val preview = MokCmsSyncDiagnostics.safePreview(
            "token Bearer eyJhbGciOiJIUzI1NiJ9.abc.def from https://example.com/secret?sig=123"
        )
        assertFalse(preview.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertFalse(preview.contains("https://example.com"))
        assertTrue(preview.contains("len=") || preview.contains("[redacted]") || preview.contains("[url]"))
    }
}
