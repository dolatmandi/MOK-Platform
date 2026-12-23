package com.example.ui.cms

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Centralized key normalizer for CMS text & element identifiers.
 * Only trims surrounding whitespace and validates allowed characters; never alters
 * canonical casing, screen prefixes, or structural separators.
 */
object MokCmsKeyNormalizer {
    fun normalizeLocale(raw: String?): String {
        val clean = raw.orEmpty()
            .trim()
            .lowercase()
            .replace(Regex("[^a-z-]"), "")
            .take(12)
        return clean.ifBlank { DEFAULT_LOCALE }
    }

    fun normalizeKey(raw: String?): String? = sanitizeCmsKey(raw)

    /**
     * Looks up a key inside an override map using exact normalized key first,
     * keeping key-presence distinct from blank/empty string values.
     */
    fun findEntry(overrides: Map<String, String>, rawKey: String?): Pair<String, String>? {
        val cleanKey = normalizeKey(rawKey) ?: return null
        if (overrides.containsKey(cleanKey)) {
            return cleanKey to (overrides[cleanKey] ?: "")
        }
        val trimmedMatch = overrides.entries.firstOrNull { (k, _) ->
            k.trim() == cleanKey
        }
        return trimmedMatch?.let { cleanKey to it.value }
    }

    const val DEFAULT_LOCALE = "fa"
}

/**
 * Single centralized text resolution rule for the entire Android client.
 * Priority:
 * 1) Explicit restoreDefault == true -> defaultText
 * 2) Valid key present in CMS overrides (even if empty string "") -> stored CMS value
 * 3) Otherwise -> defaultText
 */
fun resolveCmsDisplayText(
    config: MokCmsConfig,
    textKey: String,
    defaultText: String,
    restoreDefault: Boolean = false
): String {
    if (restoreDefault) return defaultText
    val matched = MokCmsKeyNormalizer.findEntry(config.textOverrides, textKey) ?: return defaultText
    return matched.second
}

@Immutable
data class MokCmsSyncState(
    val locale: String = MokCmsKeyNormalizer.DEFAULT_LOCALE,
    val isSyncing: Boolean = false,
    val lastSyncedAtMs: Long = 0L,
    val serverUpdatedAtMs: Long = 0L,
    val hasPendingRetry: Boolean = false,
    val lastErrorMessage: String? = null,
    val lastSavedOnServerKey: String? = null
)

/**
 * Single Source of Truth for CMS texts, visibility overrides, locale isolation,
 * and synchronization state within a repository/app graph.
 *
 * Uses monotonic per-locale generations so:
 * - Delayed DataStore hydration never overwrites a fresher server fetch or save.
 * - Older in-flight GET responses never overwrite a newer POST save or rollback.
 * - Authoritative server config updates (save / rollback / GET public texts) are
 *   NEVER discarded by client-vs-server clock skew.
 */
class MokCmsStore(
    initialLocale: String = MokCmsKeyNormalizer.DEFAULT_LOCALE
) {
    private val normalizedInitialLocale = MokCmsKeyNormalizer.normalizeLocale(initialLocale)
    private val _activeLocale = MutableStateFlow(normalizedInitialLocale)
    val activeLocale: StateFlow<String> = _activeLocale.asStateFlow()

    private val _configsByLocale = MutableStateFlow<Map<String, MokCmsConfig>>(
        mapOf(normalizedInitialLocale to MokCmsConfig(locale = normalizedInitialLocale))
    )
    val configsByLocale: StateFlow<Map<String, MokCmsConfig>> = _configsByLocale.asStateFlow()

    private val _activeCmsConfig = MutableStateFlow(MokCmsConfig(locale = normalizedInitialLocale))
    val activeCmsConfig: StateFlow<MokCmsConfig> = _activeCmsConfig.asStateFlow()

    private val _syncState = MutableStateFlow(MokCmsSyncState(locale = normalizedInitialLocale))
    val syncState: StateFlow<MokCmsSyncState> = _syncState.asStateFlow()

    private val generationsByLocale = ConcurrentHashMap<String, AtomicLong>()
    private val authoritativeFetchEpochByLocale = ConcurrentHashMap<String, Long>()
    private val mutationEpochByLocale = ConcurrentHashMap<String, Long>()

    private fun generationCounter(locale: String): AtomicLong {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        return generationsByLocale.getOrPut(loc) { AtomicLong(0L) }
    }

    fun currentGeneration(locale: String = _activeLocale.value): Long =
        generationCounter(locale).get()

    fun nextGeneration(locale: String = _activeLocale.value): Long =
        generationCounter(locale).incrementAndGet()

    fun lastSuccessfulFetchAtMs(locale: String = _activeLocale.value): Long =
        authoritativeFetchEpochByLocale[MokCmsKeyNormalizer.normalizeLocale(locale)] ?: 0L

    fun currentConfig(locale: String = _activeLocale.value): MokCmsConfig {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        return _configsByLocale.value[loc] ?: MokCmsConfig(locale = loc)
    }

    /**
     * Switches active locale without leaking any override keys from the previous locale.
     */
    fun setLocale(locale: String) {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        _activeLocale.value = loc
        val nextCfg = _configsByLocale.value[loc] ?: MokCmsConfig(locale = loc)
        _configsByLocale.update { current ->
            if (current.containsKey(loc)) current else current + (loc to nextCfg)
        }
        _activeCmsConfig.value = nextCfg
        _syncState.update { state ->
            if (state.locale == loc) state else MokCmsSyncState(locale = loc)
        }
    }

    /**
     * Hydrates cached DataStore config on cold start ONLY if no newer mutation or
     * authoritative server fetch has occurred for that locale since hydration began.
     */
    fun applySeededCacheIfFresh(
        cached: MokCmsConfig,
        locale: String = cached.locale,
        expectedGeneration: Long
    ): Boolean {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        if (currentGeneration(loc) != expectedGeneration) return false
        if ((authoritativeFetchEpochByLocale[loc] ?: 0L) > 0L) return false
        val stamped = cached.copy(locale = loc)
        writeConfig(loc, stamped)
        return true
    }

    /**
     * Authoritatively applies a full MokCmsConfig returned by the server
     * (save element, rollback, or bulk save) regardless of client-vs-server clock skew.
     */
    fun applyServerConfig(
        config: MokCmsConfig,
        locale: String = config.locale,
        bumpGeneration: Boolean = true
    ): MokCmsConfig {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        val stamped = config.copy(locale = loc)
        if (bumpGeneration) {
            mutationEpochByLocale[loc] = nextGeneration(loc)
        }
        writeConfig(loc, stamped)
        return stamped
    }

    /**
     * Applies remote portal config bundle ONLY when no newer local authoritative mutation
     * has taken place since the request started (avoids clock-skew drops AND stale overwrites).
     */
    fun applyRemotePortalBundleConfig(
        remote: MokCmsConfig,
        locale: String = remote.locale,
        expectedGeneration: Long? = null
    ): Boolean {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        val latestMutation = mutationEpochByLocale[loc] ?: 0L
        if (expectedGeneration != null && latestMutation > expectedGeneration) {
            return false
        }
        val current = currentConfig(loc)
        // If we already have an authoritative local config and no expectedGeneration was captured,
        // avoid reverting strictly older server snapshots unless their text content was freshly saved.
        if (expectedGeneration == null && current.updatedAtEpochMs > 0L && remote.updatedAtEpochMs == 0L) {
            return false
        }
        val merged = remote.copy(locale = loc)
        writeConfig(loc, merged)
        return true
    }

    /**
     * Immediately applies field values after a successful server POST when the server
     * response did not embed an updated cmsConfig object.
     */
    fun applySavedElementFallback(
        componentId: String,
        fieldValues: Map<String, String>,
        explicitRestoreKeys: Set<String> = emptySet(),
        isHidden: Boolean? = null,
        restoreAll: Boolean = false,
        allComponentKeys: List<String> = emptyList(),
        updatedBy: String = "",
        serverUpdatedAtMs: Long = 0L,
        locale: String = _activeLocale.value
    ): MokCmsConfig {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        val current = currentConfig(loc)
        val nowMs = if (serverUpdatedAtMs > 0L) serverUpdatedAtMs else maxOf(current.updatedAtEpochMs + 1L, System.currentTimeMillis())
        var next = current.copy(locale = loc)
        if (restoreAll) {
            allComponentKeys.forEach { key ->
                next = next.restoreTextKey(key, updatedBy = updatedBy, nowMs = nowMs)
            }
            if (!next.isProtectedComponent(componentId)) {
                next = next.withVisibility(componentId, hidden = false, updatedBy = updatedBy, nowMs = nowMs)
            }
        } else {
            fieldValues.forEach { (key, value) ->
                next = if (key in explicitRestoreKeys) {
                    next.restoreTextKey(key, updatedBy = updatedBy, nowMs = nowMs)
                } else {
                    next.withTextOverride(key, value, updatedBy = updatedBy, nowMs = nowMs)
                }
            }
            if (isHidden != null && !next.isProtectedComponent(componentId)) {
                next = next.withVisibility(componentId, hidden = isHidden, updatedBy = updatedBy, nowMs = nowMs)
            }
        }
        mutationEpochByLocale[loc] = nextGeneration(loc)
        writeConfig(loc, next)
        return next
    }

    /**
     * Invalidates a single key in the store (e.g., after rollback to default/null).
     */
    fun invalidateKey(
        contentKey: String,
        locale: String = _activeLocale.value,
        updatedBy: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): MokCmsConfig {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        val cleanKey = MokCmsKeyNormalizer.normalizeKey(contentKey) ?: return currentConfig(loc)
        val current = currentConfig(loc)
        val updated = current.restoreTextKey(cleanKey, updatedBy = updatedBy, nowMs = nowMs).copy(locale = loc)
        mutationEpochByLocale[loc] = nextGeneration(loc)
        writeConfig(loc, updated)
        return updated
    }

    /**
     * Authoritatively replaces textOverrides for a locale with the exact map returned by
     * GET /api/public/cms/texts?locale=<loc>.
     * - Empty map `{}` IS applied (clears stale/deleted/restored/rolled-back keys).
     * - Preserves visibilityOverrides.
     * - Rejects stale responses if a newer mutation happened while GET was in-flight.
     */
    fun applyAuthoritativePublicTexts(
        locale: String,
        remoteTexts: Map<String, String>,
        serverUpdatedAtMs: Long = 0L,
        serverUpdatedBy: String = "",
        expectedGeneration: Long? = null,
        fetchedAtMs: Long = System.currentTimeMillis()
    ): MokCmsConfig? {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        val latestMutation = mutationEpochByLocale[loc] ?: 0L
        if (expectedGeneration != null && latestMutation > expectedGeneration) {
            return null
        }
        val current = currentConfig(loc)
        val normalizedTexts = LinkedHashMap<String, String>()
        remoteTexts.forEach { (rawKey, rawVal) ->
            val cleanKey = MokCmsKeyNormalizer.normalizeKey(rawKey) ?: return@forEach
            normalizedTexts[cleanKey] = rawVal.take(4000)
        }
        val keptMeta = current.textMetadata.filterKeys { it in normalizedTexts }
        val updated = current.copy(
            locale = loc,
            textOverrides = normalizedTexts,
            textMetadata = keptMeta,
            updatedAtEpochMs = if (serverUpdatedAtMs > 0L) serverUpdatedAtMs else current.updatedAtEpochMs,
            updatedBy = serverUpdatedBy.ifBlank { current.updatedBy }
        )
        authoritativeFetchEpochByLocale[loc] = fetchedAtMs
        writeConfig(loc, updated)
        if (_activeLocale.value == loc) {
            _syncState.value = MokCmsSyncState(
                locale = loc,
                isSyncing = false,
                lastSyncedAtMs = fetchedAtMs,
                serverUpdatedAtMs = serverUpdatedAtMs,
                hasPendingRetry = false,
                lastErrorMessage = null,
                lastSavedOnServerKey = null
            )
        }
        return updated
    }

    fun markSyncStarted(locale: String = _activeLocale.value) {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        if (_activeLocale.value == loc) {
            _syncState.update { it.copy(locale = loc, isSyncing = true) }
        }
    }

    fun markSyncFailed(
        locale: String = _activeLocale.value,
        errorMessage: String?,
        lastSavedOnServerKey: String? = null
    ) {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        if (_activeLocale.value == loc) {
            _syncState.update { prev ->
                prev.copy(
                    locale = loc,
                    isSyncing = false,
                    hasPendingRetry = true,
                    lastErrorMessage = errorMessage,
                    lastSavedOnServerKey = lastSavedOnServerKey ?: prev.lastSavedOnServerKey
                )
            }
        }
    }

    private fun writeConfig(locale: String, config: MokCmsConfig) {
        _configsByLocale.update { current -> current + (locale to config) }
        if (_activeLocale.value == locale) {
            _activeCmsConfig.value = config
        }
    }
}
