package com.example

import com.example.chat.ChatMediaUploadManager
import com.example.util.ChatUploadValidator
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MokMediaPersistenceTest {

    @Test
    fun validator_normalizesOfficeAndMediaMimes_andBlocksExecutablesAndEphemeralUrls() {
        assertEquals(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            ChatUploadValidator.normalizeMimeType("application/octet-stream", "گزارش_فصل.xlsx")
        )
        assertEquals(
            "application/vnd.ms-excel",
            ChatUploadValidator.normalizeMimeType("", "legacy.xls")
        )
        assertEquals(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            ChatUploadValidator.normalizeMimeType("binary/octet-stream", "contract.docx")
        )
        assertEquals(
            "application/pdf",
            ChatUploadValidator.normalizeMimeType("", "program.pdf")
        )
        assertEquals(
            "audio/mp4",
            ChatUploadValidator.normalizeMimeType("", "voice_note.m4a")
        )

        assertTrue(
            ChatUploadValidator.validateChatUploadFile(
                fileName = "بودجه.xlsx",
                sizeBytes = 4096L,
                mimeType = "application/octet-stream"
            ).isSuccess
        )
        assertTrue(
            ChatUploadValidator.validateChatUploadFile(
                fileName = "payload.apk",
                sizeBytes = 2048L,
                mimeType = "application/vnd.android.package-archive"
            ).isFailure
        )
        assertTrue(
            ChatUploadValidator.validateChatUploadFile(
                fileName = "empty.pdf",
                sizeBytes = 0L,
                mimeType = "application/pdf"
            ).isFailure
        )

        assertTrue(ChatUploadValidator.isEphemeralLocalUrl("content://media/external/images/12"))
        assertTrue(ChatUploadValidator.isEphemeralLocalUrl("file:///storage/emulated/0/voice.m4a"))
        assertTrue(ChatUploadValidator.isEphemeralLocalUrl("data:image/png;base64,AAA"))
        assertTrue(ChatUploadValidator.isEphemeralLocalUrl("blob:https://example.com/123"))
        assertFalse(ChatUploadValidator.isEphemeralLocalUrl("/api/portal/media/med_abc123.xlsx"))
        assertFalse(ChatUploadValidator.isEphemeralLocalUrl("https://mok.example.com/api/portal/media/med_123.pdf"))
    }

    @Test
    fun uploadManager_handlesChunkedUploadWithSha256_singleUpload_andFailureWithoutLocalFallback() = runBlocking {
        val chunkedBuffer = ByteArrayOutputStream()
        val recordedOffsets = CopyOnWriteArrayList<Int>()
        var capturedInitJson: JSONObject? = null
        var capturedCompleteJson: JSONObject? = null
        var capturedSingleJson: JSONObject? = null
        var forceChecksumMismatchOnComplete = false
        var force404OnInit = false

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/portal/media/uploads/") { ex ->
            val path = ex.requestURI.path
            when {
                path.endsWith("/init") -> {
                    val reqBytes = ex.requestBody.readBytes()
                    if (force404OnInit) {
                        val err = """{"error":"NOT_FOUND"}""".toByteArray()
                        ex.sendResponseHeaders(404, err.size.toLong())
                        ex.responseBody.use { it.write(err) }
                        return@createContext
                    }
                    capturedInitJson = JSONObject(String(reqBytes, Charsets.UTF_8))
                    val resp = """{"uploadId":"upl_test_1","receivedBytes":0}""".toByteArray()
                    ex.responseHeaders.add("Content-Type", "application/json")
                    ex.sendResponseHeaders(201, resp.size.toLong())
                    ex.responseBody.use { it.write(resp) }
                }
                path.endsWith("/chunk") -> {
                    val offsetHeader = ex.requestHeaders.getFirst("X-Chunk-Offset")?.toIntOrNull() ?: -1
                    recordedOffsets.add(offsetHeader)
                    val chunk = ex.requestBody.readBytes()
                    chunkedBuffer.write(chunk)
                    val resp = """{"receivedBytes":${chunkedBuffer.size()}}""".toByteArray()
                    ex.responseHeaders.add("Content-Type", "application/json")
                    ex.sendResponseHeaders(200, resp.size.toLong())
                    ex.responseBody.use { it.write(resp) }
                }
                path.endsWith("/complete") -> {
                    capturedCompleteJson = JSONObject(String(ex.requestBody.readBytes(), Charsets.UTF_8))
                    if (forceChecksumMismatchOnComplete) {
                        val err = """{"error":"CHECKSUM_MISMATCH","message":"عدم تطابق امضای SHA-256 فایل."}""".toByteArray()
                        ex.responseHeaders.add("Content-Type", "application/json")
                        ex.sendResponseHeaders(422, err.size.toLong())
                        ex.responseBody.use { it.write(err) }
                        return@createContext
                    }
                    val resp = """{"id":"med_chunked_1.mp4","url":"/api/portal/media/med_chunked_1.mp4"}""".toByteArray()
                    ex.responseHeaders.add("Content-Type", "application/json")
                    ex.sendResponseHeaders(201, resp.size.toLong())
                    ex.responseBody.use { it.write(resp) }
                }
                else -> {
                    ex.sendResponseHeaders(200, 0)
                    ex.responseBody.close()
                }
            }
        }
        server.createContext("/api/portal/media/upload") { ex ->
            capturedSingleJson = JSONObject(String(ex.requestBody.readBytes(), Charsets.UTF_8))
            val resp = """{"id":"med_single_1.xlsx","url":"/api/portal/media/med_single_1.xlsx"}""".toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(201, resp.size.toLong())
            ex.responseBody.use { it.write(resp) }
        }
        server.start()

        val baseUrl = "http://127.0.0.1:${server.address.port}"
        try {
            val manager = ChatMediaUploadManager()

            // 1. Small Excel file -> single upload with SHA-256 + idempotencyKey + normalized MIME
            val smallExcelBytes = ByteArray(16 * 1024) { idx -> (idx % 251).toByte() }
            val smallExpectedSha = ChatMediaUploadManager.sha256Hex(smallExcelBytes)
            val smallRes = manager.uploadMediaWithProgress(
                taskId = "t_small_xlsx",
                token = "test_bearer_token",
                folder = "chat/room_dm_1",
                fileName = "budget_2026.xlsx",
                mimeType = "application/octet-stream",
                bytes = smallExcelBytes,
                roomId = "room_dm_1",
                overrideBaseUrl = baseUrl,
                onProgress = {}
            )
            assertTrue(smallRes.isSuccess)
            assertEquals("$baseUrl/api/portal/media/med_single_1.xlsx", smallRes.getOrNull())
            assertEquals(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                capturedSingleJson?.optString("mimeType")
            )
            assertEquals(smallExpectedSha, capturedSingleJson?.optString("expectedSha256"))
            assertEquals("room_dm_1", capturedSingleJson?.optString("roomId"))
            assertFalse(capturedSingleJson?.optString("idempotencyKey").isNullOrBlank())

            // 2. Large Video file (640 KB > 512 KB threshold) -> 3 binary chunks + SHA-256 verification
            val largeVideoBytes = ByteArray(640 * 1024) { idx -> ((idx * 17 + 3) % 256).toByte() }
            val largeExpectedSha = ChatMediaUploadManager.sha256Hex(largeVideoBytes)
            val progressMarks = mutableListOf<Float>()
            val chunkRes = manager.uploadMediaWithProgress(
                taskId = "t_chunked_mp4",
                token = "test_bearer_token",
                folder = "chat/room_dm_1",
                fileName = "rehearsal.mp4",
                mimeType = "video/mp4",
                bytes = largeVideoBytes,
                roomId = "room_dm_1",
                overrideBaseUrl = baseUrl,
                onProgress = { progressMarks.add(it) }
            )
            assertTrue(chunkRes.isSuccess)
            assertEquals("$baseUrl/api/portal/media/med_chunked_1.mp4", chunkRes.getOrNull())
            assertEquals(listOf(0, 262144, 524288), recordedOffsets.toList())
            assertArrayEquals(largeVideoBytes, chunkedBuffer.toByteArray())
            assertEquals(largeExpectedSha, capturedInitJson?.optString("expectedSha256"))
            assertEquals(largeExpectedSha, capturedCompleteJson?.optString("expectedSha256"))
            assertEquals("room_dm_1", capturedInitJson?.optString("roomId"))
            assertTrue(progressMarks.isNotEmpty())
            assertEquals(1.0f, progressMarks.last())

            // 3. Server checksum failure returns failure instead of returning local URI fallback
            forceChecksumMismatchOnComplete = true
            chunkedBuffer.reset()
            val failRes = manager.uploadMediaWithProgress(
                taskId = "t_fail_sha",
                token = "test_bearer_token",
                folder = "chat/room_dm_1",
                fileName = "corrupt.mp4",
                mimeType = "video/mp4",
                bytes = largeVideoBytes,
                roomId = "room_dm_1",
                overrideBaseUrl = baseUrl,
                onProgress = {}
            )
            assertTrue(failRes.isFailure)
            assertTrue(failRes.exceptionOrNull()?.message?.contains("SHA-256") == true)

            // 4. Transparent fallback when chunked endpoints return 404
            forceChecksumMismatchOnComplete = false
            force404OnInit = true
            capturedSingleJson = null
            val fallbackRes = manager.uploadMediaWithProgress(
                taskId = "t_fallback_404",
                token = "test_bearer_token",
                folder = "chat/room_dm_1",
                fileName = "legacy_server.mp4",
                mimeType = "video/mp4",
                bytes = largeVideoBytes,
                roomId = "room_dm_1",
                overrideBaseUrl = baseUrl,
                onProgress = {}
            )
            assertTrue(fallbackRes.isSuccess)
            assertEquals(largeExpectedSha, capturedSingleJson?.optString("expectedSha256"))
        } finally {
            server.stop(0)
        }
    }
}
