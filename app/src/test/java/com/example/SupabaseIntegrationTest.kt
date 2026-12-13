package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AuthAudience
import com.example.data.model.PortalAuthSession
import com.example.data.model.UserPosition
import com.example.data.model.UserRole
import com.example.data.repository.BtmoCommunityRepository
import com.example.data.supabase.SupabaseAuthClient
import com.example.data.supabase.SupabaseConfig
import com.example.data.supabase.SupabaseRealtimeClient
import com.example.data.supabase.SupabaseRestClient
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.util.Base64

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SupabaseIntegrationTest {

    private fun buildJwt(claims: JSONObject): String {
        val header = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray(Charsets.UTF_8))
        val payload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(claims.toString().toByteArray(Charsets.UTF_8))
        return "$header.$payload.sig_test"
    }

    private fun ensureTestFirebase(context: Context): FirebaseFirestore {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setProjectId("test-mok-supabase")
                    .setApplicationId("1:123456:android:abcdef")
                    .setApiKey("test-api-key")
                    .build()
            )
        }
        return FirebaseFirestore.getInstance()
    }

    @Test
    fun supabaseConfig_buildsRealtimeWebSocketUrlsAndValidatesJwts() {
        assertEquals(
            "wss://mvgzrekwmdddjbfvmkil.supabase.co/realtime/v1/websocket?apikey=sb_pub_123&vsn=1.0.0",
            SupabaseConfig.realtimeWebSocketUrlOrNull(
                overrideBaseUrl = "https://mvgzrekwmdddjbfvmkil.supabase.co/",
                overridePublishableKey = "sb_pub_123"
            )
        )
        assertEquals(
            "ws://127.0.0.1:54321/realtime/v1/websocket?apikey=sb_pub_local&vsn=1.0.0",
            SupabaseConfig.realtimeWebSocketUrlOrNull(
                overrideBaseUrl = "http://127.0.0.1:54321",
                overridePublishableKey = "sb_pub_local"
            )
        )
        assertNull(
            SupabaseConfig.realtimeWebSocketUrlOrNull(
                overrideBaseUrl = "http://evil.example.com",
                overridePublishableKey = "sb_pub_123"
            )
        )

        assertFalse(SupabaseConfig.isValidJwt("sb_publishable_QaVRdrtrP1FZFeZOwBJ7Sg_FWpkGNaX"))
        assertFalse(SupabaseConfig.isValidJwt("only.two"))
        assertTrue(SupabaseConfig.isValidJwt("aaa.bbb.ccc"))
    }

    @Test
    fun supabaseAuthClient_handlesPhoneNormalizationRegisterLoginAdminCheckAndConfirmEmailError() = runBlocking {
        val userJwt = buildJwt(
            JSONObject().apply {
                put("sub", "uid_100")
                put("app_metadata", JSONObject().put("btmo_role", "USER"))
            }
        )
        val ownerJwt = buildJwt(
            JSONObject().apply {
                put("sub", "uid_owner")
                put(
                    "app_metadata",
                    JSONObject()
                        .put("btmo_role", "Owner")
                        .put("permissions", JSONArray(listOf("ALL")))
                )
            }
        )

        var insertedUserRow: JSONObject? = null
        var insertedMembershipRow: JSONObject? = null
        var signupReturnsToken = true
        var lastLoginEmail = ""

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/auth/v1/signup") { ex ->
            val body = JSONObject(ex.requestBody.bufferedReader().readText())
            lastLoginEmail = body.optString("email")
            val resp = if (signupReturnsToken) {
                JSONObject().apply {
                    put("access_token", userJwt)
                    put(
                        "user",
                        JSONObject().apply {
                            put("id", "uid_100")
                            put("user_metadata", body.optJSONObject("data"))
                        }
                    )
                }
            } else {
                JSONObject().apply {
                    put("user", JSONObject().put("id", "uid_pending"))
                }
            }.toString().toByteArray()
            ex.sendResponseHeaders(200, resp.size.toLong())
            ex.responseBody.use { it.write(resp) }
        }

        server.createContext("/auth/v1/token") { ex ->
            val body = JSONObject(ex.requestBody.bufferedReader().readText())
            lastLoginEmail = body.optString("email")
            val tokenToIssue = if (lastLoginEmail == "owner@mok.ir") ownerJwt else userJwt
            val uidToIssue = if (lastLoginEmail == "owner@mok.ir") "uid_owner" else "uid_100"
            val resp = JSONObject().apply {
                put("access_token", tokenToIssue)
                put(
                    "user",
                    JSONObject().apply {
                        put("id", uidToIssue)
                        put("user_metadata", JSONObject().put("full_name", "علی کریمی"))
                    }
                )
            }.toString().toByteArray()
            ex.sendResponseHeaders(200, resp.size.toLong())
            ex.responseBody.use { it.write(resp) }
        }

        server.createContext("/rest/v1/btmo_users") { ex ->
            when (ex.requestMethod) {
                "POST" -> {
                    insertedUserRow = JSONObject(ex.requestBody.bufferedReader().readText())
                    val out = JSONArray().put(insertedUserRow).toString().toByteArray()
                    ex.sendResponseHeaders(201, out.size.toLong())
                    ex.responseBody.use { it.write(out) }
                }
                "GET" -> {
                    val row = JSONObject().apply {
                        put("id", "uid_100")
                        put("first_name", "سارا")
                        put("last_name", "محمدی")
                        put("full_name", "سارا محمدی")
                        put("phone", "989123456789")
                        put("role", "USER")
                        put("angels_status", "APPROVED")
                        put("organization_id", "org_civic")
                        put("position", "SPECIALIZED")
                        put("chat_rules_accepted", true)
                    }
                    val out = JSONArray().put(row).toString().toByteArray()
                    ex.sendResponseHeaders(200, out.size.toLong())
                    ex.responseBody.use { it.write(out) }
                }
                else -> {
                    ex.sendResponseHeaders(200, 2)
                    ex.responseBody.use { it.write("[]".toByteArray()) }
                }
            }
        }

        server.createContext("/rest/v1/user_organization_memberships") { ex ->
            insertedMembershipRow = JSONObject(ex.requestBody.bufferedReader().readText())
            val out = JSONArray().put(insertedMembershipRow).toString().toByteArray()
            ex.sendResponseHeaders(201, out.size.toLong())
            ex.responseBody.use { it.write(out) }
        }

        server.start()
        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}"
            val pubKey = "sb_publishable_test_key"

            assertEquals("989123456789", SupabaseAuthClient.normalizePhoneDigits("۰۹۱۲۳۴۵۶۷۸۹"))
            assertEquals("mok_989123456789@users.mok.ir", SupabaseAuthClient.phoneToSyntheticEmail("۰۹۱۲۳۴۵۶۷۸۹"))

            val invalidNidErr = SupabaseAuthClient.registerUser(
                firstName = "سارا",
                lastName = "محمدی",
                phone = "۰۹۱۲۳۴۵۶۷۸۹",
                nationalId = "1234567890",
                password = "StrongPassword123",
                confirmPassword = "StrongPassword123",
                overrideBaseUrl = baseUrl,
                overridePublishableKey = pubKey
            )
            assertTrue(invalidNidErr.isFailure)

            val regRes = SupabaseAuthClient.registerUser(
                firstName = "سارا",
                lastName = "محمدی",
                phone = "۰۹۱۲۳۴۵۶۷۸۹",
                nationalId = "1234567891",
                password = "StrongPassword123",
                confirmPassword = "StrongPassword123",
                organizationId = "org_civic",
                position = "SPECIALIZED",
                overrideBaseUrl = baseUrl,
                overridePublishableKey = pubKey
            )
            assertTrue(regRes.isSuccess)
            val regSession = regRes.getOrThrow()
            assertEquals("uid_100", regSession.userId)
            assertEquals(userJwt, regSession.supabaseJwt)
            assertEquals(UserRole.USER, regSession.role)
            assertEquals("USER", insertedUserRow?.optString("role"))
            assertEquals("NONE", insertedUserRow?.optString("angels_status"))
            assertEquals("PUBLIC", insertedUserRow?.optString("position"))
            assertEquals("1234567891", insertedUserRow?.optString("national_id"))
            assertEquals("SPECIALIZED", insertedMembershipRow?.optString("track_key"))

            signupReturnsToken = false
            val confirmErr = SupabaseAuthClient.registerUser(
                firstName = "سارا",
                lastName = "محمدی",
                phone = "09123456789",
                nationalId = "0012345679",
                password = "StrongPassword123",
                confirmPassword = "StrongPassword123",
                overrideBaseUrl = baseUrl,
                overridePublishableKey = pubKey
            )
            assertTrue(confirmErr.isFailure)
            assertTrue(confirmErr.exceptionOrNull()?.message.orEmpty().contains("Confirm email"))

            val loginRes = SupabaseAuthClient.loginUser(
                phoneOrEmail = "09123456789",
                password = "StrongPassword123",
                overrideBaseUrl = baseUrl,
                overridePublishableKey = pubKey
            )
            assertTrue(loginRes.isSuccess)
            val loginSession = loginRes.getOrThrow()
            assertEquals("mok_989123456789@users.mok.ir", lastLoginEmail)
            assertEquals(UserPosition.SPECIALIZED, loginSession.position)
            assertTrue(loginSession.chatRulesAccepted)

            val ownerAdminRes = SupabaseAuthClient.loginAdminWithSupabase(
                email = "owner@mok.ir",
                password = "OwnerPassword123",
                overrideBaseUrl = baseUrl,
                overridePublishableKey = pubKey
            )
            assertTrue(ownerAdminRes.isSuccess)
            val ownerSession = ownerAdminRes.getOrThrow()
            assertEquals(AuthAudience.ADMIN, ownerSession.audience)
            assertEquals(UserRole.OWNER, ownerSession.role)
            assertTrue(ownerSession.isAdminSession)

            val nonAdminRes = SupabaseAuthClient.loginAdminWithSupabase(
                email = "regular@mok.ir",
                password = "UserPassword123",
                overrideBaseUrl = baseUrl,
                overridePublishableKey = pubKey
            )
            assertTrue(nonAdminRes.isFailure)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun supabaseRestClient_handlesSnakeCaseRowsCrudRpcAndPublicCatalogSnapshot() = runBlocking {
        val snakeRow = SupabaseRestClient.toSnakeCaseRow(
            docId = "req_1",
            fields = mapOf(
                "userId" to "u1",
                "organizationId" to "   ",
                "ambassadorId" to "",
                "primaryHouseId" to "house_tar",
                "requestType" to "CONTACT",
                "readBy" to listOf("u1")
            )
        )
        assertEquals("req_1", snakeRow.optString("id"))
        assertEquals("u1", snakeRow.optString("user_id"))
        assertFalse(snakeRow.has("organization_id"))
        assertFalse(snakeRow.has("ambassador_id"))
        assertEquals("house_tar", snakeRow.optString("primary_house_id"))
        assertEquals(1, snakeRow.optJSONArray("read_by")?.length())

        var rpcBodyReceived: JSONObject? = null
        var deletedCalled = false
        var patchedCalled = false

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/rest/v1/") { ex ->
            val path = ex.requestURI.path
            val method = ex.requestMethod
            if (path.endsWith("/rpc/mok_increment_news_like") && method == "POST") {
                rpcBodyReceived = JSONObject(ex.requestBody.bufferedReader().readText())
                val res = "5".toByteArray()
                ex.sendResponseHeaders(200, res.size.toLong())
                ex.responseBody.use { it.write(res) }
                return@createContext
            }
            if (method == "POST") {
                val reqJson = JSONObject(ex.requestBody.bufferedReader().readText())
                val out = JSONArray().put(reqJson).toString().toByteArray()
                ex.sendResponseHeaders(201, out.size.toLong())
                ex.responseBody.use { it.write(out) }
                return@createContext
            }
            if (method == "PATCH") {
                patchedCalled = true
                val out = JSONArray().put(JSONObject().put("status", "APPROVED")).toString().toByteArray()
                ex.sendResponseHeaders(200, out.size.toLong())
                ex.responseBody.use { it.write(out) }
                return@createContext
            }
            if (method == "DELETE") {
                deletedCalled = true
                ex.sendResponseHeaders(204, -1)
                ex.responseBody.close()
                return@createContext
            }
            val payload = when {
                path.endsWith("/news_posts") -> JSONArray().put(
                    JSONObject()
                        .put("id", "news_1")
                        .put("title", "جشنواره موسیقی")
                        .put("summary", "خلاصه خبر")
                        .put("category", "EVENT")
                        .put("published", true)
                        .put("likes_count", 7)
                )
                path.endsWith("/internal_banners") -> JSONArray().put(
                    JSONObject()
                        .put("id", "banner_1")
                        .put("title", "اطلاعیه فوری")
                        .put("active", true)
                )
                path.endsWith("/barg_rizan_entries") -> JSONArray().put(
                    JSONObject()
                        .put("id", "br_1")
                        .put("month_key", "1405-08")
                        .put("performer_or_group_name", "گروه نوای زاگرس")
                        .put("title", "آوای کرمانشاه")
                        .put("status", "APPROVED")
                )
                path.endsWith("/notable_members") -> JSONArray().put(
                    JSONObject()
                        .put("id", "nm_1")
                        .put("full_name", "استاد نمونه")
                        .put("published", true)
                )
                path.endsWith("/suggestions") -> JSONArray().put(
                    JSONObject()
                        .put("id", "sug_1")
                        .put("user_id", "u1")
                        .put("title", "سالن تمرین شبانه")
                        .put("is_public_featured", true)
                )
                else -> JSONArray()
            }.toString().toByteArray()
            ex.sendResponseHeaders(200, payload.size.toLong())
            ex.responseBody.use { it.write(payload) }
        }

        server.start()
        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}"
            val pubKey = "sb_publishable_test"
            val jwt = "hdr.pay.sig"

            val snapRes = SupabaseRestClient.fetchAllPublicCatalogs(
                jwt = jwt,
                overrideBaseUrl = baseUrl,
                overridePublishableKey = pubKey
            )
            assertTrue(snapRes.isSuccess)
            val snap = snapRes.getOrThrow()
            assertEquals(1, snap.newsPosts.size)
            assertEquals("جشنواره موسیقی", snap.newsPosts[0].title)
            assertEquals(1, snap.internalBanners.size)
            assertEquals(1, snap.bargRizanEntries.size)
            assertEquals(1, snap.notableMembers.size)
            assertEquals(1, snap.publicSuggestions.size)

            val insertRes = SupabaseRestClient.insertRow("suggestions", snakeRow, jwt, "id", baseUrl, pubKey)
            assertTrue(insertRes.isSuccess)
            val patchRes = SupabaseRestClient.patchRows("suggestions", "?id=eq.sug_1", JSONObject().put("status", "APPROVED"), jwt, baseUrl, pubKey)
            assertTrue(patchRes.isSuccess && patchedCalled)
            val delRes = SupabaseRestClient.deleteRows("suggestions", "?id=eq.sug_1", jwt, baseUrl, pubKey)
            assertTrue(delRes.isSuccess && deletedCalled)

            val rpcRes = SupabaseRestClient.callRpc(
                fnName = "mok_increment_news_like",
                body = JSONObject().put("p_news_id", "news_1").put("p_delta", 1),
                jwt = jwt,
                overrideBaseUrl = baseUrl,
                overridePublishableKey = pubKey
            )
            assertTrue(rpcRes.isSuccess)
            assertEquals("news_1", rpcBodyReceived?.optString("p_news_id"))
            assertEquals(1, rpcBodyReceived?.optInt("p_delta"))
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun realtimeFrameParser_andRepositoryApplyRealtimeEvent_updatesLiveFlows() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = ensureTestFirebase(context)
        val community = BtmoCommunityRepository(db)
        val session = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.USER,
            userId = "u_live",
            role = UserRole.USER
        )

        val chatInsertFrame = """
            {
              "topic": "realtime:public:chat_messages",
              "event": "postgres_changes",
              "payload": {
                "data": {
                  "type": "INSERT",
                  "table": "chat_messages",
                  "record": {
                    "id": "msg_rt_1",
                    "room_id": "room_house_tar",
                    "sender_id": "u_other",
                    "sender_name": "سهراب",
                    "sender_role": "USER",
                    "message_type": "TEXT",
                    "text": "سلام به اعضای خانه تار"
                  }
                }
              }
            }
        """.trimIndent()
        val parsedChat = SupabaseRealtimeClient.parseRealtimeFrame(chatInsertFrame)
        assertNotNull(parsedChat)
        community.applyRealtimeEvent(parsedChat!!, session)
        val messages = community.observeChatMessages(session).first()
        assertTrue(messages.any { it.id == "msg_rt_1" && it.text.contains("خانه تار") })

        val hiddenSuggestionFrame = """
            {
              "topic": "realtime:public:suggestions",
              "event": "postgres_changes",
              "payload": {
                "data": {
                  "type": "INSERT",
                  "table": "suggestions",
                  "record": {
                    "id": "sug_private",
                    "user_id": "another_user",
                    "title": "پیشنهاد خصوصی دیگران",
                    "is_public_featured": false
                  }
                }
              }
            }
        """.trimIndent()
        val parsedPrivateSug = SupabaseRealtimeClient.parseRealtimeFrame(hiddenSuggestionFrame)!!
        community.applyRealtimeEvent(parsedPrivateSug, session)
        val suggestionsAfterPrivate = community.observeSuggestions(session).first()
        assertFalse(suggestionsAfterPrivate.any { it.id == "sug_private" })

        val ownSuggestionFrame = """
            {
              "topic": "realtime:public:suggestions",
              "event": "postgres_changes",
              "payload": {
                "data": {
                  "type": "INSERT",
                  "table": "suggestions",
                  "record": {
                    "id": "sug_own",
                    "user_id": "u_live",
                    "title": "پیشنهاد خودم",
                    "is_public_featured": false
                  }
                }
              }
            }
        """.trimIndent()
        community.applyRealtimeEvent(SupabaseRealtimeClient.parseRealtimeFrame(ownSuggestionFrame)!!, session)
        assertTrue(community.observeSuggestions(session).first().any { it.id == "sug_own" })

        val notifInsert = SupabaseRealtimeClient.parseRealtimeFrame(
            """{"topic":"realtime:public:notifications","event":"postgres_changes","payload":{"data":{"type":"INSERT","table":"notifications","record":{"id":"n_1","title":"رویداد جدید","body":"آغاز ثبت‌نام"}}}}"""
        )!!
        community.applyRealtimeEvent(notifInsert, session)
        assertTrue(community.observeNotifications(session).first().any { it.id == "n_1" })

        val notifDelete = SupabaseRealtimeClient.parseRealtimeFrame(
            """{"topic":"realtime:public:notifications","event":"postgres_changes","payload":{"data":{"type":"DELETE","table":"notifications","old_record":{"id":"n_1"}}}}"""
        )!!
        community.applyRealtimeEvent(notifDelete, session)
        assertFalse(community.observeNotifications(session).first().any { it.id == "n_1" })
    }
}
