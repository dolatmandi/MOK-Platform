package com.example

import com.example.data.model.BargRizanArchiveVideo
import com.example.data.model.MediaItem
import com.example.ui.cms.MokCmsConfig
import com.example.ui.cms.resolveCmsDisplayText
import com.example.video.modular.DefaultVideoRepository
import com.example.video.modular.InMemoryVideoTelemetrySink
import com.example.video.modular.LocalFallbackVideoDataSource
import com.example.video.modular.PlaybackSource
import com.example.video.modular.PlaybackState
import com.example.video.modular.RemoteVideoDataSource
import com.example.video.modular.VideoHttpResponse
import com.example.video.modular.VideoHttpTransport
import com.example.video.modular.VideoMapper
import com.example.video.modular.VideoModuleConfig
import com.example.video.modular.VideoModuleConfigSnapshot
import com.example.video.modular.VideoProgress
import com.example.video.modular.VideoQuality
import com.example.video.modular.VideoSourceOrigin
import com.example.video.modular.VideoTelemetry
import com.example.video.modular.VideoPlaybackController
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class MokModularVideoArchitectureTest {

    private class FakeTransport(
        private val getHandler: suspend (url: String, headers: Map<String, String>) -> VideoHttpResponse = { _, _ ->
            VideoHttpResponse(500, "{}")
        },
        private val postHandler: suspend (url: String, body: String, headers: Map<String, String>) -> VideoHttpResponse = { _, _, _ ->
            VideoHttpResponse(200, """{"ok":true}""")
        }
    ) : VideoHttpTransport {
        val getCalls = AtomicInteger(0)
        val postCalls = AtomicInteger(0)
        var lastHeaders: Map<String, String> = emptyMap()

        override suspend fun get(url: String, headers: Map<String, String>, timeoutMs: Int): VideoHttpResponse {
            getCalls.incrementAndGet()
            lastHeaders = headers
            return getHandler(url, headers)
        }

        override suspend fun postJson(
            url: String,
            jsonBody: String,
            headers: Map<String, String>,
            timeoutMs: Int
        ): VideoHttpResponse {
            postCalls.incrementAndGet()
            lastHeaders = headers
            return postHandler(url, jsonBody, headers)
        }
    }

    private fun sampleLocalSource(): LocalFallbackVideoDataSource = LocalFallbackVideoDataSource(
        initialMediaItems = listOf(
            MediaItem(
                id = "vid_1",
                title = "اجرای کرمانشاه",
                description = "نسخه آرشیو محلی",
                mediaType = "DIRECT_VIDEO",
                sourceUrl = "https://cdn.example.invalid/live/1.mp4",
                categoryId = "NIGHTS",
                sourceSection = "NIGHTS",
                approved = true,
                active = true
            ),
            MediaItem(
                id = "vid_hidden",
                title = "غیرفعال",
                mediaType = "DIRECT_VIDEO",
                sourceUrl = "https://cdn.example.invalid/hidden.mp4",
                approved = false,
                active = false
            )
        ),
        initialArchiveVideos = listOf(
            BargRizanArchiveVideo(
                id = "arch_1",
                title = "برگ‌ریزان ۱",
                videoUrl = "https://cdn.example.invalid/barg/1.mp4",
                published = true
            ),
            BargRizanArchiveVideo(
                id = "arch_draft",
                title = "پیش‌نویس",
                videoUrl = "https://cdn.example.invalid/barg/draft.mp4",
                published = false
            )
        )
    )

    @Test
    fun defaultConfig_hasRemoteVideosDisabled_andUsesLocalFallbackWithoutNetworkCalls() = runTest {
        assertFalse(VideoModuleConfig.USE_REMOTE_VIDEOS)
        val transport = FakeTransport()
        val repo = DefaultVideoRepository(
            remoteDataSource = RemoteVideoDataSource(transport = transport),
            localFallbackDataSource = sampleLocalSource()
        )
        val result = repo.getVideos()
        assertEquals(0, transport.getCalls.get())
        assertEquals(VideoSourceOrigin.LOCAL_FALLBACK, result.origin)
        assertEquals(listOf("vid_1", "arch_1"), result.data.map { it.id })
    }

    @Test
    fun videoMapper_isNullSafe_andSupportsFieldAliases() {
        val rawList = """
            {
              "videos": [
                {
                  "video_id": "v_100",
                  "title": "عنوان",
                  "thumbnail_url": "https://img.example.invalid/p.jpg",
                  "duration_sec": 125,
                  "is_live": false,
                  "access_level": "member",
                  "stream_url": "https://cdn.example.invalid/v100.mp4"
                },
                {
                  "id": null,
                  "title": "بی‌شناسه"
                }
              ]
            }
        """.trimIndent()
        val mapped = VideoMapper.parseVideoListJson(rawList).mapNotNull { VideoMapper.toDomain(it) }
        assertEquals(1, mapped.size)
        assertEquals("v_100", mapped.first().id)
        assertEquals(125L, mapped.first().durationSec)
        assertEquals("https://img.example.invalid/p.jpg", mapped.first().posterUrl)
        assertEquals("video.v_100.title", mapped.first().titleKey)

        val playbackJson = """
            {
              "playback": {
                "url": "https://cdn.example.invalid/v100.m3u8?sig=secret",
                "expires_at": 9999999999,
                "qualities": [
                  {"id": "q1080", "height": 1080, "url": "https://cdn.example.invalid/1080.m3u8"},
                  {"id": "q480", "height": 480, "url": "https://cdn.example.invalid/480.m3u8"}
                ]
              }
            }
        """.trimIndent()
        val playback = VideoMapper.toDomain(VideoMapper.parsePlaybackSourceJson(playbackJson)!!, defaultVideoId = "v_100")!!
        assertEquals("application/x-mpegURL", playback.mimeType)
        assertEquals(9999999999L, playback.expiresAtEpochMs)
        assertEquals("q480", playback.fallbackQualityAfter("q1080")?.id)
    }

    @Test
    fun repository_metadataCacheRespectsTtl_andSeparateLocaleKeys() = runTest {
        var nowMs = 1_000L
        val transport = FakeTransport(
            getHandler = { url, _ ->
                val title = if (url.contains("locale=en")) "English" else "فارسی"
                VideoHttpResponse(200, """{"videos":[{"id":"v1","title":"$title"}]}""")
            }
        )
        val cfg = VideoModuleConfigSnapshot(
            useRemoteVideos = true,
            apiBaseUrl = "https://api.example.invalid",
            cacheTtlMs = 5_000L
        )
        val repo = DefaultVideoRepository(
            remoteDataSource = RemoteVideoDataSource({ cfg }, { "jwt-token" }, transport),
            localFallbackDataSource = LocalFallbackVideoDataSource(),
            configProvider = { cfg },
            clockMs = { nowMs }
        )

        val first = repo.getVideos(locale = "fa")
        val secondCached = repo.getVideos(locale = "fa")
        assertEquals(1, transport.getCalls.get())
        assertTrue(secondCached.fromCache)
        assertEquals("فارسی", first.data.first().fallbackTitle)
        assertEquals("Bearer jwt-token", transport.lastHeaders["Authorization"])
        assertNotNull(transport.lastHeaders["X-Request-Id"])

        // Different locale bypasses fa cache.
        val en = repo.getVideos(locale = "en")
        assertEquals(2, transport.getCalls.get())
        assertEquals("English", en.data.first().fallbackTitle)

        // Advance past TTL -> refetches remote.
        nowMs += 6_000L
        val refreshed = repo.getVideos(locale = "fa")
        assertFalse(refreshed.fromCache)
        assertEquals(3, transport.getCalls.get())

        // Invalidate localized metadata does not crash.
        repo.invalidateLocalizedMetadata()
        repo.getVideos(locale = "fa")
        assertEquals(4, transport.getCalls.get())
    }

    @Test
    fun repository_playbackUrlCache_refreshesBeforeExpiryMargin() = runTest {
        var nowMs = 100_000L
        var version = 0
        val transport = FakeTransport(
            getHandler = { _, _ ->
                version++
                VideoHttpResponse(
                    200,
                    """{"playback":{"video_id":"v1","stream_url":"https://cdn.example.invalid/v$version.mp4","expires_at_epoch_ms":${nowMs + 120_000L}}}"""
                )
            }
        )
        val cfg = VideoModuleConfigSnapshot(
            useRemoteVideos = true,
            apiBaseUrl = "https://api.example.invalid",
            playbackUrlRefreshMarginMs = 30_000L
        )
        val repo = DefaultVideoRepository(
            remoteDataSource = RemoteVideoDataSource({ cfg }, transport = transport),
            localFallbackDataSource = LocalFallbackVideoDataSource(),
            configProvider = { cfg },
            clockMs = { nowMs }
        )

        val first = repo.resolvePlaybackSource("v1")
        assertEquals("https://cdn.example.invalid/v1.mp4", first.data?.streamUrl)

        // Still outside 30s refresh margin -> cache hit.
        nowMs += 50_000L
        val cached = repo.resolvePlaybackSource("v1")
        assertTrue(cached.fromCache)
        assertEquals(1, transport.getCalls.get())

        // Inside 30s refresh margin -> automatically refreshes URL.
        nowMs += 50_000L
        val renewed = repo.resolvePlaybackSource("v1")
        assertFalse(renewed.fromCache)
        assertEquals("https://cdn.example.invalid/v2.mp4", renewed.data?.streamUrl)
        assertEquals(2, transport.getCalls.get())
    }

    @Test
    fun remoteDataSource_mapsHttpStatusesAndNetworkErrorsProperly() = runTest {
        val cfg = VideoModuleConfigSnapshot(useRemoteVideos = true, apiBaseUrl = "https://api.example.invalid")

        suspend fun fetchStatus(code: Int, headers: Map<String, String> = emptyMap()) =
            DefaultVideoRepository(
                remoteDataSource = RemoteVideoDataSource(
                    { cfg },
                    transport = FakeTransport(getHandler = { _, _ -> VideoHttpResponse(code, "{}", headers) })
                ),
                localFallbackDataSource = sampleLocalSource(),
                configProvider = { cfg }
            ).resolvePlaybackSource("vid_1")

        val e401 = fetchStatus(401)
        assertNull("Auth error must not expose fallback playback URL", e401.data)
        assertEquals("HTTP_401_UNAUTHORIZED", e401.warningError?.errorCode)
        assertFalse(e401.warningError?.retryable == true)

        val e403 = fetchStatus(403)
        assertNull(e403.data)
        assertEquals("HTTP_403_FORBIDDEN", e403.warningError?.errorCode)

        val e404 = fetchStatus(404)
        assertEquals(VideoSourceOrigin.LOCAL_FALLBACK, e404.origin)
        assertEquals("HTTP_404_NOT_FOUND", e404.warningError?.errorCode)

        val e429 = fetchStatus(429, mapOf("Retry-After" to "15"))
        assertEquals("HTTP_429_RATE_LIMITED", e429.warningError?.errorCode)
        assertEquals(15_000L, e429.warningError?.retryAfterMs)
        assertTrue(e429.warningError?.retryable == true)

        val e500 = fetchStatus(500)
        assertEquals("HTTP_500_SERVER_ERROR", e500.warningError?.errorCode)
        assertTrue(e500.warningError?.retryable == true)

        val timeoutRepo = DefaultVideoRepository(
            remoteDataSource = RemoteVideoDataSource(
                { cfg },
                transport = FakeTransport(getHandler = { _, _ -> throw SocketTimeoutException("timeout") })
            ),
            localFallbackDataSource = sampleLocalSource(),
            configProvider = { cfg }
        )
        assertEquals("TIMEOUT", timeoutRepo.getVideos().warningError?.errorCode)

        val ioRepo = DefaultVideoRepository(
            remoteDataSource = RemoteVideoDataSource(
                { cfg },
                transport = FakeTransport(getHandler = { _, _ -> throw IOException("offline") })
            ),
            localFallbackDataSource = sampleLocalSource(),
            configProvider = { cfg }
        )
        assertEquals("NETWORK_ERROR", ioRepo.getVideos().warningError?.errorCode)
    }

    @Test
    fun playbackController_enforcesSingleActive_cancelsStaleSwitches_andPreservesVodPosition() = runTest {
        val gateA = CompletableDeferred<VideoHttpResponse>()
        val gateB = CompletableDeferred<VideoHttpResponse>()
        val cfg = VideoModuleConfigSnapshot(useRemoteVideos = true, apiBaseUrl = "https://api.example.invalid")
        val transport = FakeTransport(
            getHandler = { url, _ ->
                if (url.contains("/A/")) gateA.await() else gateB.await()
            }
        )
        val sink = InMemoryVideoTelemetrySink()
        val telemetry = VideoTelemetry(enabled = true, sink = sink)
        val repo = DefaultVideoRepository(
            remoteDataSource = RemoteVideoDataSource({ cfg }, transport = transport),
            localFallbackDataSource = LocalFallbackVideoDataSource(),
            configProvider = { cfg }
        )
        val controller = VideoPlaybackController(repository = repo, telemetry = telemetry)

        // Single active player enforcement.
        var aPaused = false
        controller.registerPlayerHandle("A") { aPaused = true }
        controller.registerPlayerHandle("B") {}
        assertTrue("Starting video B must pause video A", aPaused)

        // Rapid switching: A completes AFTER B and must NOT overwrite B.
        val jobA = async { controller.selectAndLoad(this, "A") }
        val jobB = async { controller.selectAndLoad(this, "B") }
        gateB.complete(VideoHttpResponse(200, """{"playback":{"video_id":"B","stream_url":"https://cdn.example.invalid/B.mp4"}}"""))
        gateA.complete(VideoHttpResponse(200, """{"playback":{"video_id":"A","stream_url":"https://cdn.example.invalid/A.mp4"}}"""))
        advanceUntilIdle()
        jobA.await()
        jobB.await()
        assertEquals("B", controller.activeVideoId.value)
        assertEquals("https://cdn.example.invalid/B.mp4", controller.activeSource.value?.streamUrl)

        // VOD saves resume position; live stream does NOT.
        controller.onPlayerDisposed("B", positionMs = 42_500L, isLive = false)
        assertEquals(42_500L, controller.getSavedPositionMs("B"))
        controller.savePosition("live_1", positionMs = 99_000L, isLive = true)
        assertEquals(0L, controller.getSavedPositionMs("live_1"))

        // Telemetry strips tokens & signed URLs.
        val cleaned = telemetry.sanitizeField("Failed https://cdn.example.invalid/a.mp4?token=abc&sig=xyz Bearer secret123")
        assertFalse(cleaned.contains("secret123"))
        assertFalse(cleaned.contains("abc"))
        assertFalse(cleaned.contains("xyz"))
    }

    @Test
    fun cmsTextResolution_andProgressDto_workCleanly() {
        val cfg = MokCmsConfig(
            locale = "fa",
            textOverrides = mapOf("video.player.play" to "شروع پخش")
        )
        assertEquals("شروع پخش", resolveCmsDisplayText(cfg, "video.player.play", "پخش"))
        assertEquals("پخش", resolveCmsDisplayText(MokCmsConfig(locale = "fa"), "video.player.play", "پخش"))

        val dto = VideoMapper.toDto(VideoProgress("v1", positionMs = -5, durationMs = 1000, watchedPercent = 150.0))
        assertEquals(0L, dto.positionMs)
        assertEquals(100.0, dto.watchedPercent, 0.001)
        assertTrue(dto.completed)
    }

    @Test
    fun playbackSource_qualityFallback_stepsDownCorrectly() {
        val source = PlaybackSource(
            videoId = "v1",
            streamUrl = "https://cdn.example.invalid/master.m3u8",
            qualities = listOf(
                VideoQuality("q360", "360p", "https://cdn.example.invalid/360.m3u8", height = 360),
                VideoQuality("q1080", "1080p", "https://cdn.example.invalid/1080.m3u8", height = 1080),
                VideoQuality("q720", "720p", "https://cdn.example.invalid/720.m3u8", height = 720)
            )
        )
        assertEquals("q720", source.fallbackQualityAfter("q1080")?.id)
        assertEquals("q360", source.fallbackQualityAfter("q720")?.id)
        assertNull(source.fallbackQualityAfter("q360"))
    }
}
