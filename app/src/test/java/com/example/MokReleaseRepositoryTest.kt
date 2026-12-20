package com.example

import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.model.AppReleaseManifest
import com.example.data.model.ReleaseDownloadPhase
import com.example.data.model.ReleaseDownloadProgressState
import com.example.data.model.ReleaseFolderStatus
import com.example.data.model.ReleaseRepositorySnapshot
import com.example.ui.screens.AdminReleaseRepositorySection
import com.example.ui.theme.BetmoTheme
import com.example.util.AppReleaseDownloader
import com.example.util.UrlUtils
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class MokReleaseRepositoryTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun manifestParsingAndSizeFormattingWork() {
        val json = JSONObject().apply {
            put("releaseId", "rel_v1_3_4")
            put("versionCode", 4)
            put("versionName", "1.3")
            put("minSupportedVersionCode", 3)
            put("updateMode", "MANDATORY")
            put("packageFormat", "APK")
            put("fileName", "mok-1.3.apk")
            put("sizeBytes", 15L * 1024L * 1024L)
            put("sha256", "a".repeat(64))
            put("integrityVerified", true)
            put("status", "VERIFIED")
            put("storageArea", "staging")
            put("downloadUrl", "/api/app/releases/rel_v1_3_4/download")
        }
        val manifest = AppReleaseManifest.fromJson(json)
        assertNotNull(manifest)
        assertEquals("rel_v1_3_4", manifest!!.releaseId)
        assertEquals(4, manifest.versionCode)
        assertEquals("1.3", manifest.versionName)
        assertEquals("15.0 مگابایت", manifest.sizeLabelFa)
        assertTrue(manifest.integrityVerified)
        assertEquals("تأیید‌شده و آماده انتشار", manifest.statusLabelFa)
    }

    @Test
    fun downloadProgressMathMatchesRealBytes() {
        val downloading = ReleaseDownloadProgressState(
            phase = ReleaseDownloadPhase.DOWNLOADING,
            bytesDownloaded = 250L,
            totalBytes = 1000L
        )
        assertEquals(25, downloading.progressPercent)

        val verified = ReleaseDownloadProgressState(
            phase = ReleaseDownloadPhase.VERIFIED_READY,
            bytesDownloaded = 1000L,
            totalBytes = 1000L,
            verifiedSha256 = "b".repeat(64)
        )
        assertEquals(100, verified.progressPercent)
        assertEquals(1f, verified.progressFraction, 0.001f)
    }

    @Test
    fun sha256FileComputationMatchesStandardDigest() {
        val tmp = File.createTempFile("mok_rel_test", ".bin")
        try {
            val payload = "MOK-CENTRAL-RELEASE-PAYLOAD-2026".toByteArray(Charsets.UTF_8)
            tmp.writeBytes(payload)
            val expected = MessageDigest.getInstance("SHA-256")
                .digest(payload)
                .joinToString("") { "%02x".format(it) }
            assertEquals(expected, AppReleaseDownloader.computeFileSha256(tmp))
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun safeUpdateDownloadUrlAcceptsCentralServerRouteAndRejectsUnsafeSchemes() {
        assertTrue(UrlUtils.isSafeUpdateDownloadUrl("/api/app/releases/rel_123.apk/download"))
        assertTrue(UrlUtils.isSafeUpdateDownloadUrl("https://mok.example.com/releases/mok-1.3.apk"))
        assertFalse(UrlUtils.isSafeUpdateDownloadUrl("javascript:alert(1)"))
        assertFalse(UrlUtils.isSafeUpdateDownloadUrl("http://insecure.example.com/app.apk"))
        assertFalse(UrlUtils.isSafeUpdateDownloadUrl("/api/app/releases/../secret/download"))
    }

    @Test
    fun adminReleaseRepositoryRendersAndRequiresExplicitPromoteConfirmation() {
        val staged = AppReleaseManifest(
            releaseId = "rel_stage_4",
            versionCode = 4,
            versionName = "1.3",
            fileName = "mok-1.3.apk",
            sizeBytes = 2048L,
            sha256 = "c".repeat(64),
            integrityVerified = true,
            status = "VERIFIED",
            storageArea = "staging"
        )
        val snap = ReleaseRepositorySnapshot(
            folders = listOf(
                ReleaseFolderStatus("releases", true),
                ReleaseFolderStatus("staging", true),
                ReleaseFolderStatus("manifests", true),
                ReleaseFolderStatus("update-assets", true),
                ReleaseFolderStatus("backups", true)
            ),
            stagedReleases = listOf(staged),
            isLoaded = true
        )
        var promotedId: String? = null
        var promotedConfirmed = false

        composeRule.setContent {
            BetmoTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        androidx.compose.foundation.rememberScrollState()
                    )
                ) {
                    AdminReleaseRepositorySection(
                        snapshot = snap,
                        isBusy = false,
                        uploadProgress = 0f,
                        onRefreshRepository = {},
                        onUploadPackage = { _, _, _, _, _, _, _, _ -> },
                        onVerifyRelease = {},
                        onPromoteRelease = { id, confirmPublish, _, _, _, _ ->
                            promotedId = id
                            promotedConfirmed = confirmPublish
                        },
                        onRollbackRelease = { _, _ -> },
                        onDeleteStagedRelease = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("admin_release_repo_section").assertIsDisplayed()
        composeRule.onNodeWithTag("release_promote_btn_rel_stage_4")
            .performScrollTo()
            .performClick()
        // Must show confirmation dialog before calling promote
        assertEquals(null, promotedId)
        composeRule.onNodeWithTag("release_repo_promote_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("release_repo_promote_confirm_btn").performClick()
        assertEquals("rel_stage_4", promotedId)
        assertTrue(promotedConfirmed)
    }
}
