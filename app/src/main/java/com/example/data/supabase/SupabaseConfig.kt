package com.example.data.supabase

import com.example.BuildConfig
import java.net.URI
import java.net.URLEncoder

object SupabaseConfig {
    fun baseUrlOrNull(overrideBaseUrl: String? = null): String? {
        val raw = (overrideBaseUrl ?: BuildConfig.SUPABASE_URL).trim().trimEnd('/')
        if (raw.isBlank() || raw.equals("NOT_CONFIGURED", ignoreCase = true)) return null
        val uri = runCatching { URI(raw) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null
        val isLocalDebugHost = BuildConfig.DEBUG &&
            scheme == "http" &&
            (host == "10.0.2.2" || host == "localhost" || host == "127.0.0.1")
        return if (scheme == "https" || isLocalDebugHost) raw else null
    }

    fun publishableKeyOrNull(overrideKey: String? = null): String? {
        val raw = (overrideKey ?: BuildConfig.SUPABASE_PUBLISHABLE_KEY).trim()
        if (raw.isBlank() || raw.equals("NOT_CONFIGURED", ignoreCase = true)) return null
        return raw
    }

    fun isSupabaseConfigured(
        overrideBaseUrl: String? = null,
        overrideKey: String? = null
    ): Boolean = baseUrlOrNull(overrideBaseUrl) != null && publishableKeyOrNull(overrideKey) != null

    fun realtimeWebSocketUrlOrNull(
        overrideBaseUrl: String? = null,
        overridePublishableKey: String? = null
    ): String? {
        val baseUrl = baseUrlOrNull(overrideBaseUrl) ?: return null
        val apiKey = publishableKeyOrNull(overridePublishableKey) ?: return null
        val wsBase = when {
            baseUrl.startsWith("https://", ignoreCase = true) ->
                "wss://" + baseUrl.removePrefix("https://")
            baseUrl.startsWith("http://", ignoreCase = true) ->
                "ws://" + baseUrl.removePrefix("http://")
            else -> return null
        }.trimEnd('/')
        val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
        return "$wsBase/realtime/v1/websocket?apikey=$encodedKey&vsn=1.0.0"
    }

    fun crispWebsiteIdOrNull(overrideWebsiteId: String? = null): String? {
        val raw = (overrideWebsiteId ?: BuildConfig.CRISP_WEBSITE_ID).trim()
        if (raw.isBlank() || raw.equals("NOT_CONFIGURED", ignoreCase = true)) return null
        return if (raw.length >= 12) raw else null
    }

    /**
     * Supabase PostgREST only accepts 3-segment signed JWTs in Authorization: Bearer.
     * Never send sb_publishable_* keys as a Bearer token.
     */
    fun isValidJwt(jwt: String?): Boolean {
        val clean = jwt?.trim().orEmpty()
        if (clean.isBlank() || clean.startsWith("sb_publishable_", ignoreCase = true)) return false
        val parts = clean.split('.')
        return parts.size == 3 && parts.all { it.isNotBlank() }
    }
}
