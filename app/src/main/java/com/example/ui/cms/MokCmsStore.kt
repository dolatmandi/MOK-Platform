package com.example.ui.cms

import android.util.Log
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Temporary, single-flag toggleable diagnostic logger for CMS synchronization.
 *
 * Security invariant: NEVER logs Authorization headers, tokens, passwords,
 * session credentials, signed URLs, or personal information. Large values are
 * summarized to a short safe preview + hash code.
 */
object MokCmsSyncDiagnostics {
    const val TAG = "CMS_SYNC"

    @Volatile
    var CMS_DEBUG_LOGGING: Boolean = true

    private val urlRegex = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
    private val bearerRegex = Regex("""Bearer\s+[A-Za-z0-9\-._~+/=]+""", RegexOption.IGNORE_CASE)
    private val keySources = ConcurrentHashMap<String, String>()
    private val keySeqs = ConcurrentHashMap<String, Long>()

    fun recordKeySource(locale: String, key: String, source: String, seq: Long) {
        val mapKey = "$locale|$key"
        keySources[mapKey] = source
        keySeqs[mapKey] = seq
    }

    fun sourceFor(locale: String, key: String): String =
        keySources["$locale|$key"] ?: "default"

    fun seqFor(locale: String, key: String): Long =
        keySeqs["$locale|$key"] ?: 0L

    fun safePreview(raw: String?): String {
        if (raw == null) return "<null>"
        if (raw.isEmpty()) return "<empty>"
        val scrubbed = bearerRegex.replace(urlRegex.replace(raw, "[url]"), "Bearer [redacted]")
            .replace('\n', ' ')
            .replace('\r', ' ')
        return if (scrubbed.length <= 32) {
            "\"$scrubbed\""
        } else {
            "\"${scrubbed.take(24)}…\"(len=${raw.length},h=${raw.hashCode()})"
        }
    }

    private fun emit(line: String) {
        if (!CMS_DEBUG_LOGGING) return
        runCatching { Log.d(TAG, line) }
    }

    fun logAfterPost(key: String, value: String?, seq: Long) {
        emit("afterPost key=$key value=${safePreview(value)} seq=$seq source=server-confirmed")
    }

    fun logBeforeGet(locale: String, seq: Long, generation: Long) {
        emit("beforeGet locale=$locale seq=$seq generation=$generation")
    }

    fun logAfterGet(key: String, value: String?, seq: Long, accepted: Boolean, reason: String = "") {
        val suffix = if (reason.isNotBlank()) " reason=$reason" else ""
        emit("afterGet key=$key value=${safePreview(value)} seq=$seq accepted=$accepted$suffix")
    }

    fun logRenderCard(key: String, value: String?, source: String, seq: Long) {
        emit("renderCard key=$key value=${safePreview(value)} source=$source seq=$seq")
    }

    fun logBundleGuard(locale: String, acceptedTexts: Boolean, acceptedVisibility: Boolean, reason: String, seq: Long) {
        emit("bundleGuard locale=$locale texts=$acceptedTexts visibility=$acceptedVisibility seq=$seq reason=$reason")
    }

    fun logKeyMismatch(rawKey: String, normalizedKey: String?) {
        emit("keyMismatch raw=${safePreview(rawKey)} normalized=${normalizedKey ?: "<invalid>"}")
    }
}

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
        if (trimmedMatch != null && trimmedMatch.key != cleanKey) {
            MokCmsSyncDiagnostics.logKeyMismatch(trimmedMatch.key, cleanKey)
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
    val lastSavedOnServerKey: String? = null,
    val latestAppliedSeq: Long = 0L,
    val valueSource: String = "default"
)

/**
 * Single Source of Truth for CMS texts, visibility overrides, locale isolation,
 * and synchronization state within a repository/app graph.
 *
 * Concurrency & ordering guarantees (protected by [stateLock]):
 * - Strictly monotonic per-locale request sequence IDs (`nextGeneration`).
 * - Both `latestMutationSeq` AND `latestAppliedSeq` are checked on every incoming GET
 *   so neither a pre-POST GET nor an out-of-order concurrent GET (e.g. #10 finishing after #11)
 *   can ever overwrite newer state.
 * - Legacy portal bundle payloads (`mok_cms_config` / `mok_btmo_showcase.cmsConfig`) can NEVER
 *   overwrite `textOverrides` once authoritative `GET /api/public/cms/texts` or a confirmed
 *   server mutation has populated that locale (eliminates delayed ~30s auto-sync reversion).
 * - Delayed DataStore hydration never overwrites a fresher fetch or save.
 * - Failed refreshes never wipe the last valid state.
 */
class MokCmsStore(
    initialLocale: String = MokCmsKeyNormalizer.DEFAULT_LOCALE
) {
    private val stateLock = Any()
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
    private val hasAuthoritativeTextsByLocale = ConcurrentHashMap<String, Boolean>()
    private val mutationSeqByLocale = ConcurrentHashMap<String, Long>()
    private val appliedSeqByLocale = ConcurrentHashMap<String, Long>()
    private val sourceByLocale = ConcurrentHashMap<String, String>()
    private val keySourceByLocale = ConcurrentHashMap<String, MutableMap<String, String>>()

    private fun generationCounter(locale: String): AtomicLong {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        return generationsByLocale.getOrPut(loc) { AtomicLong(0L) }
    }

    fun currentGeneration(locale: String = _activeLocale.value): Long =
        generationCounter(locale).get()

    fun nextGeneration(locale: String = _activeLocale.value): Long =
        generationCounter(locale).incrementAndGet()

    fun latestAppliedSeq(locale: String = _activeLocale.value): Long =
        appliedSeqByLocale[MokCmsKeyNormalizer.normalizeLocale(locale)] ?: 0L

    fun latestMutationSeq(locale: String = _activeLocale.value): Long =
        mutationSeqByLocale[MokCmsKeyNormalizer.normalizeLocale(locale)] ?: 0L

    fun sourceForKey(key: String, locale: String = _activeLocale.value): String {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        val cleanKey = MokCmsKeyNormalizer.normalizeKey(key) ?: return "default"
        val map = keySourceByLocale[loc]
        return map?.get(cleanKey)
            ?: if (currentConfig(loc).hasTextOverride(cleanKey)) (sourceByLocale[loc] ?: "cache") else "default"
    }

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
        synchronized(stateLock) {
            val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
            _activeLocale.value = loc
            val nextCfg = _configsByLocale.value[loc] ?: MokCmsConfig(locale = loc)
            _configsByLocale.update { current ->
                if (current.containsKey(loc)) current else current + (loc to nextCfg)
            }
            _activeCmsConfig.value = nextCfg
            _syncState.update { state ->
                if (state.locale == loc) state else MokCmsSyncState(
                    locale = loc,
                    latestAppliedSeq = appliedSeqByLocale[loc] ?: 0L,
                    valueSource = sourceByLocale[loc] ?: "default"
                )
            }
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
    ): Boolean = synchronized(stateLock) {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        if (currentGeneration(loc) != expectedGeneration) return false
        if (hasAuthoritativeTextsByLocale[loc] == true) return false
        if ((appliedSeqByLocale[loc] ?: 0L) > 0L) return false
        if ((mutationSeqByLocale[loc] ?: 0L) > 0L) return false
        val stamped = cached.copy(locale = loc)
        sourceByLocale[loc] = "cache"
        val keySources = keySourceByLocale.getOrPut(loc) { ConcurrentHashMap() }
        stamped.textOverrides.keys.forEach { k ->
            keySources[k] = "cache"
            MokCmsSyncDiagnostics.recordKeySource(loc, k, "cache", expectedGeneration)
        }
        writeConfigLocked(loc, stamped)
        if (_activeLocale.value == loc) {
            _syncState.update { it.copy(locale = loc, valueSource = "cache") }
        }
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
    ): MokCmsConfig = synchronized(stateLock) {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        val stamped = config.copy(locale = loc)
        val seq = if (bumpGeneration) {
            nextGeneration(loc).also { newSeq ->
                mutationSeqByLocale[loc] = newSeq
                appliedSeqByLocale[loc] = newSeq
            }
        } else {
            currentGeneration(loc)
        }
        hasAuthoritativeTextsByLocale[loc] = true
        sourceByLocale[loc] = "network"
        val keySources = keySourceByLocale.getOrPut(loc) { ConcurrentHashMap() }
        stamped.textOverrides.keys.forEach { k ->
            keySources[k] = "network"
            MokCmsSyncDiagnostics.recordKeySource(loc, k, "network", seq)
        }
        writeConfigLocked(loc, stamped)
        if (_activeLocale.value == loc) {
            _syncState.update {
                it.copy(
                    locale = loc,
                    latestAppliedSeq = appliedSeqByLocale[loc] ?: seq,
                    valueSource = "network"
                )
            }
        }
        stamped.textOverrides.entries.firstOrNull()?.let { (k, v) ->
            MokCmsSyncDiagnostics.logAfterPost(k, v, seq)
        }
        return stamped
    }

    /**
     * Authoritatively commits a successful POST /api/admin/cms/element response.
     *
     * Even if the server embeds an incomplete or slightly outdated `cmsConfig` snapshot in the
     * POST body, the explicitly saved `fieldValues` / `explicitRestoreKeys` / `restoreAll`
     * are overlaid deterministically on top so the just-confirmed values are never dropped.
     */
    fun applyServerConfirmedElement(
        serverConfig: MokCmsConfig?,
        componentId: String,
        fieldValues: Map<String, String>,
        explicitRestoreKeys: Set<String> = emptySet(),
        isHidden: Boolean? = null,
        restoreAll: Boolean = false,
        allComponentKeys: List<String> = emptyList(),
        updatedBy: String = "",
        serverUpdatedAtMs: Long = 0L,
        locale: String = _activeLocale.value
    ): MokCmsConfig = synchronized(stateLock) {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        val base = (serverConfig ?: currentConfig(loc)).copy(locale = loc)
        val nowMs = if (serverUpdatedAtMs > 0L) {
            maxOf(serverUpdatedAtMs, base.updatedAtEpochMs)
        } else {
            maxOf(base.updatedAtEpochMs + 1L, currentConfig(loc).updatedAtEpochMs + 1L, System.currentTimeMillis())
        }
        var next = base
        val normalizedRestoreKeys = explicitRestoreKeys.mapNotNullTo(mutableSetOf()) {
            MokCmsKeyNormalizer.normalizeKey(it)
        }
        if (restoreAll) {
            allComponentKeys.forEach { key ->
                next = next.restoreTextKey(key, updatedBy = updatedBy, nowMs = nowMs)
            }
            if (!next.isProtectedComponent(componentId)) {
                next = next.withVisibility(componentId, hidden = false, updatedBy = updatedBy, nowMs = nowMs)
            }
        } else {
            fieldValues.forEach { (rawKey, value) ->
                val cleanKey = MokCmsKeyNormalizer.normalizeKey(rawKey)
                if (cleanKey == null) {
                    MokCmsSyncDiagnostics.logKeyMismatch(rawKey, null)
                    return@forEach
                }
                if (rawKey != cleanKey) {
                    MokCmsSyncDiagnostics.logKeyMismatch(rawKey, cleanKey)
                }
                next = if (cleanKey in normalizedRestoreKeys) {
                    next.restoreTextKey(cleanKey, updatedBy = updatedBy, nowMs = nowMs)
                } else {
                    next.withTextOverride(cleanKey, value, updatedBy = updatedBy, nowMs = nowMs)
                }
            }
            if (isHidden != null && !next.isProtectedComponent(componentId)) {
                next = next.withVisibility(componentId, hidden = isHidden, updatedBy = updatedBy, nowMs = nowMs)
            }
        }
        val seq = nextGeneration(loc)
        mutationSeqByLocale[loc] = seq
        appliedSeqByLocale[loc] = seq
        hasAuthoritativeTextsByLocale[loc] = true
        sourceByLocale[loc] = "optimistic"
        val keySources = keySourceByLocale.getOrPut(loc) { ConcurrentHashMap() }
        if (restoreAll) {
            allComponentKeys.forEach { rawKey ->
                MokCmsKeyNormalizer.normalizeKey(rawKey)?.let { cleanKey ->
                    keySources[cleanKey] = "default"
                    MokCmsSyncDiagnostics.recordKeySource(loc, cleanKey, "default", seq)
                    MokCmsSyncDiagnostics.logAfterPost(cleanKey, null, seq)
                }
            }
        } else {
            fieldValues.keys.forEach { rawKey ->
                MokCmsKeyNormalizer.normalizeKey(rawKey)?.let { cleanKey ->
                    if (cleanKey in normalizedRestoreKeys) {
                        keySources[cleanKey] = "default"
                        MokCmsSyncDiagnostics.recordKeySource(loc, cleanKey, "default", seq)
                        MokCmsSyncDiagnostics.logAfterPost(cleanKey, null, seq)
                    } else {
                        keySources[cleanKey] = "optimistic"
                        MokCmsSyncDiagnostics.recordKeySource(loc, cleanKey, "optimistic", seq)
                        MokCmsSyncDiagnostics.logAfterPost(cleanKey, next.textOverrides[cleanKey], seq)
                    }
                }
            }
        }
        writeConfigLocked(loc, next)
        if (_activeLocale.value == loc) {
            _syncState.update {
                it.copy(
                    locale = loc,
                    latestAppliedSeq = seq,
                    valueSource = "optimistic",
                    lastSavedOnServerKey = fieldValues.keys.firstOrNull() ?: componentId
                )
            }
        }
        return next
    }

    /**
     * Applies remote legacy portal bundle config (`mok_cms_config` / `mok_btmo_showcase.cmsConfig`).
     *
     * CRITICAL REVERSION GUARD:
     * The portal bundle is NOT the authoritative source for `textOverrides` — `GET /api/public/cms/texts`
     * is. Once authoritative texts or a server-confirmed mutation have been applied for a locale,
     * this method NEVER overwrites `textOverrides` or `textMetadata` from a portal bundle!
     * It may only merge `visibilityOverrides` when the bundle is not stale.
     */
    fun applyRemotePortalBundleConfig(
        remote: MokCmsConfig,
        locale: String = remote.locale,
        expectedGeneration: Long? = null
    ): Boolean = synchronized(stateLock) {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        val latestMutation = mutationSeqByLocale[loc] ?: 0L
        val latestApplied = appliedSeqByLocale[loc] ?: 0L
        if (expectedGeneration != null && (expectedGeneration < latestMutation || expectedGeneration < latestApplied)) {
            MokCmsSyncDiagnostics.logBundleGuard(loc, false, false, "stale_generation", latestApplied)
            return false
        }
        val current = currentConfig(loc)
        if (current.updatedAtEpochMs > 0L && remote.updatedAtEpochMs < current.updatedAtEpochMs) {
            MokCmsSyncDiagnostics.logBundleGuard(loc, false, false, "older_timestamp", latestApplied)
            return false
        }
        val textsAlreadyAuthoritative = hasAuthoritativeTextsByLocale[loc] == true || latestMutation > 0L
        if (textsAlreadyAuthoritative) {
            // Preserve authoritative textOverrides & textMetadata untouched; only accept visibilityOverrides if fresh.
            if (remote.visibilityOverrides == current.visibilityOverrides) {
                MokCmsSyncDiagnostics.logBundleGuard(loc, false, false, "authoritative_texts_preserved_no_vis_diff", latestApplied)
                return false
            }
            val merged = current.copy(
                locale = loc,
                visibilityOverrides = remote.visibilityOverrides.filterKeys { !current.isProtectedComponent(it) },
                updatedAtEpochMs = maxOf(current.updatedAtEpochMs, remote.updatedAtEpochMs)
            )
            writeConfigLocked(loc, merged)
            MokCmsSyncDiagnostics.logBundleGuard(loc, false, true, "authoritative_texts_preserved_vis_merged", latestApplied)
            return true
        }
        // Cold-start fallback before first authoritative GET /api/public/cms/texts completes.
        if (current.updatedAtEpochMs > 0L && remote.updatedAtEpochMs == 0L) {
            MokCmsSyncDiagnostics.logBundleGuard(loc, false, false, "zero_timestamp_ignored", latestApplied)
            return false
        }
        val merged = remote.copy(locale = loc)
        sourceByLocale[loc] = "cache"
        val keySources = keySourceByLocale.getOrPut(loc) { ConcurrentHashMap() }
        merged.textOverrides.keys.forEach { k ->
            keySources[k] = "cache"
            MokCmsSyncDiagnostics.recordKeySource(loc, k, "cache", latestApplied)
        }
        writeConfigLocked(loc, merged)
        MokCmsSyncDiagnostics.logBundleGuard(loc, true, true, "cold_start_bootstrap", latestApplied)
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
    ): MokCmsConfig = applyServerConfirmedElement(
        serverConfig = null,
        componentId = componentId,
        fieldValues = fieldValues,
        explicitRestoreKeys = explicitRestoreKeys,
        isHidden = isHidden,
        restoreAll = restoreAll,
        allComponentKeys = allComponentKeys,
        updatedBy = updatedBy,
        serverUpdatedAtMs = serverUpdatedAtMs,
        locale = locale
    )

    /**
     * Invalidates a single key in the store (e.g., after rollback to default/null).
     */
    fun invalidateKey(
        contentKey: String,
        locale: String = _activeLocale.value,
        updatedBy: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): MokCmsConfig = synchronized(stateLock) {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        val cleanKey = MokCmsKeyNormalizer.normalizeKey(contentKey) ?: return currentConfig(loc)
        val current = currentConfig(loc)
        val updated = current.restoreTextKey(cleanKey, updatedBy = updatedBy, nowMs = nowMs).copy(locale = loc)
        val seq = nextGeneration(loc)
        mutationSeqByLocale[loc] = seq
        appliedSeqByLocale[loc] = seq
        hasAuthoritativeTextsByLocale[loc] = true
        keySourceByLocale.getOrPut(loc) { ConcurrentHashMap() }[cleanKey] = "default"
        MokCmsSyncDiagnostics.recordKeySource(loc, cleanKey, "default", seq)
        writeConfigLocked(loc, updated)
        MokCmsSyncDiagnostics.logAfterPost(cleanKey, null, seq)
        return updated
    }

    /**
     * Authoritatively replaces textOverrides for a locale with the exact map returned by
     * GET /api/public/cms/texts?locale=<loc>.
     * - Monotonically rejects responses where `expectedGeneration < latestMutationSeq` OR
     *   `expectedGeneration < latestAppliedSeq` (prevents out-of-order concurrent GET overwrites!).
     * - Preserves visibilityOverrides.
     * - Empty map `{}` IS applied when it is strictly the newest authoritative response.
     */
    fun applyAuthoritativePublicTexts(
        locale: String,
        remoteTexts: Map<String, String>,
        serverUpdatedAtMs: Long = 0L,
        serverUpdatedBy: String = "",
        expectedGeneration: Long? = null,
        fetchedAtMs: Long = System.currentTimeMillis(),
        loggedKeyHint: String? = null
    ): MokCmsConfig? = synchronized(stateLock) {
        val loc = MokCmsKeyNormalizer.normalizeLocale(locale)
        val latestMutation = mutationSeqByLocale[loc] ?: 0L
        val latestApplied = appliedSeqByLocale[loc] ?: 0L
        if (expectedGeneration != null) {
            if (expectedGeneration < latestMutation) {
                val hintKey = loggedKeyHint ?: remoteTexts.keys.firstOrNull().orEmpty()
                MokCmsSyncDiagnostics.logAfterGet(
                    key = hintKey,
                    value = remoteTexts[hintKey],
                    seq = expectedGeneration,
                    accepted = false,
                    reason = "superseded_by_mutation_$latestMutation"
                )
                return null
            }
            if (expectedGeneration < latestApplied) {
                val hintKey = loggedKeyHint ?: remoteTexts.keys.firstOrNull().orEmpty()
                MokCmsSyncDiagnostics.logAfterGet(
                    key = hintKey,
                    value = remoteTexts[hintKey],
                    seq = expectedGeneration,
                    accepted = false,
                    reason = "out_of_order_latest_$latestApplied"
                )
                return null
            }
        }
        val acceptedSeq = expectedGeneration ?: nextGeneration(loc)
        val current = currentConfig(loc)
        val normalizedTexts = LinkedHashMap<String, String>()
        remoteTexts.forEach { (rawKey, rawVal) ->
            val cleanKey = MokCmsKeyNormalizer.normalizeKey(rawKey)
            if (cleanKey == null) {
                MokCmsSyncDiagnostics.logKeyMismatch(rawKey, null)
                return@forEach
            }
            if (rawKey != cleanKey) {
                MokCmsSyncDiagnostics.logKeyMismatch(rawKey, cleanKey)
            }
            normalizedTexts[cleanKey] = rawVal.take(4000)
        }
        val keptMeta = current.textMetadata.filterKeys { it in normalizedTexts }
        val updated = current.copy(
            locale = loc,
            textOverrides = normalizedTexts,
            textMetadata = keptMeta,
            updatedAtEpochMs = maxOf(current.updatedAtEpochMs, serverUpdatedAtMs),
            updatedBy = serverUpdatedBy.ifBlank { current.updatedBy }
        )
        appliedSeqByLocale[loc] = maxOf(latestApplied, acceptedSeq)
        authoritativeFetchEpochByLocale[loc] = fetchedAtMs
        hasAuthoritativeTextsByLocale[loc] = true
        sourceByLocale[loc] = "network"
        val keySources = ConcurrentHashMap<String, String>()
        normalizedTexts.keys.forEach { k ->
            keySources[k] = "network"
            MokCmsSyncDiagnostics.recordKeySource(loc, k, "network", acceptedSeq)
        }
        keySourceByLocale[loc] = keySources
        writeConfigLocked(loc, updated)
        if (_activeLocale.value == loc) {
            _syncState.value = MokCmsSyncState(
                locale = loc,
                isSyncing = false,
                lastSyncedAtMs = fetchedAtMs,
                serverUpdatedAtMs = maxOf(current.updatedAtEpochMs, serverUpdatedAtMs),
                hasPendingRetry = false,
                lastErrorMessage = null,
                lastSavedOnServerKey = null,
                latestAppliedSeq = appliedSeqByLocale[loc] ?: acceptedSeq,
                valueSource = "network"
            )
        }
        val logKey = loggedKeyHint?.let { MokCmsKeyNormalizer.normalizeKey(it) }
            ?: normalizedTexts.keys.firstOrNull().orEmpty()
        MokCmsSyncDiagnostics.logAfterGet(
            key = logKey.ifBlank { "<empty_map>" },
            value = if (logKey.isNotBlank()) normalizedTexts[logKey] else "<count=${normalizedTexts.size}>",
            seq = acceptedSeq,
            accepted = true,
            reason = "count=${normalizedTexts.size}"
        )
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

    private fun writeConfigLocked(locale: String, config: MokCmsConfig) {
        _configsByLocale.update { current -> current + (locale to config) }
        if (_activeLocale.value == locale) {
            _activeCmsConfig.value = config
        }
    }
}
