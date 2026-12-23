package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.mapper.PortalJsonMappers
import com.example.data.model.ActiveAccountMode
import com.example.data.model.AngelsColorGroup
import com.example.data.model.AngelsStatus
import com.example.data.model.AuthAudience
import com.example.data.model.BargRizanVideoSort
import com.example.data.model.ChatAppearancePreferences
import com.example.data.model.PortalAuthSession
import com.example.data.model.UserPosition
import com.example.data.model.UserRole
import com.example.ui.cms.MokCmsConfig
import com.example.ui.theme.MokCardThemeConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.betmoDataStore: DataStore<Preferences> by preferencesDataStore(name = "betmo_prefs")

data class MusicClinicDraft(
    val service: String = "کلینیک موسیقی",
    val selectedCategoryId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val name: String = "",
    val phone: String = "",
    val instrumentType: String = "",
    val notes: String = "",
    val selectedProblemIds: Set<String> = emptySet(),
    val problemDescription: String = "",
    val extraNotes: String = ""
)

class PreferencesRepository(private val context: Context) {
    private val skipWelcomeKey = booleanPreferencesKey("skip_welcome_screen")
    private val reduceMotionKey = booleanPreferencesKey("reduce_motion_mode")
    private val likedNewsIdsKey = stringSetPreferencesKey("liked_news_ids")
    private val bookmarkedNewsIdsKey = stringSetPreferencesKey("bookmarked_news_ids")
    private val selectedBandPathIdKey = stringPreferencesKey("selected_band_path_id")
    private val selectedHouseIdKey = stringPreferencesKey("selected_primary_house_id")
    private val joinedClubIdsKey = stringSetPreferencesKey("joined_club_ids")
    private val clinicDraftServiceKey = stringPreferencesKey("music_clinic_draft_service")
    private val clinicDraftCategoryIdKey = stringPreferencesKey("music_clinic_draft_category_id")
    private val clinicDraftFirstNameKey = stringPreferencesKey("music_clinic_draft_first_name")
    private val clinicDraftLastNameKey = stringPreferencesKey("music_clinic_draft_last_name")
    private val clinicDraftNameKey = stringPreferencesKey("music_clinic_draft_name")
    private val clinicDraftPhoneKey = stringPreferencesKey("music_clinic_draft_phone")
    private val clinicDraftInstrumentKey = stringPreferencesKey("music_clinic_draft_instrument")
    private val clinicDraftNotesKey = stringPreferencesKey("music_clinic_draft_notes")
    private val clinicDraftProblemsKey = stringSetPreferencesKey("music_clinic_draft_problems")
    private val clinicDraftProblemDescKey = stringPreferencesKey("music_clinic_draft_problem_desc")
    private val clinicDraftExtraNotesKey = stringPreferencesKey("music_clinic_draft_extra_notes")
    private val chairPollVotesKey = stringSetPreferencesKey("free_chair_poll_votes")
    private val smartMembershipRecordsKey = stringSetPreferencesKey("smart_membership_records")
    private val authSessionJsonKey = stringPreferencesKey("auth_session_json")
    private val cardThemeConfigJsonKey = stringPreferencesKey("mok_card_theme_config_json")
    private val cmsConfigJsonKey = stringPreferencesKey("mok_cms_config_json")
    private val smartTrebleClefConfigJsonKey = stringPreferencesKey("mok_smart_treble_clef_config_json")
    private val appUpdateConfigJsonKey = stringPreferencesKey("mok_app_update_config_json")
    private val activeEnsemblesConfigJsonKey = stringPreferencesKey("mok_active_ensembles_config_json")
    private val dismissedOptionalUpdateCodeKey = intPreferencesKey("mok_dismissed_optional_update_code")
    private val dismissedOptionalUpdateNameKey = stringPreferencesKey("mok_dismissed_optional_update_name")
    private val lastInstalledVersionCodeKey = intPreferencesKey("mok_last_installed_version_code")
    private val readNotificationIdsKey = stringSetPreferencesKey("mok_read_notification_ids")
    private val shownOsNotificationIdsKey = stringSetPreferencesKey("mok_shown_os_notification_ids")
    private val pushDeviceTokenKey = stringPreferencesKey("mok_push_device_token")
    private val notificationsEnabledKey = booleanPreferencesKey("mok_notifications_enabled")
    private val chatAppearanceByAccountJsonKey = stringPreferencesKey("mok_chat_appearance_by_account_json")
    private val pinnedChatRoomsByAccountJsonKey = stringPreferencesKey("mok_pinned_chat_rooms_by_account_json")
    private val pinnedChatMessagesByAccountJsonKey = stringPreferencesKey("mok_pinned_chat_messages_by_account_json")
    private val btmoPublicOverviewJsonKey = stringPreferencesKey("mok_btmo_public_overview_json")
    private val guestEngagementIdKey = stringPreferencesKey("mok_guest_engagement_id")
    private val activeAccountModeKey = stringPreferencesKey("mok_active_account_mode")
    private val eventVideoSortPrefsJsonKey = stringPreferencesKey("mok_event_video_sort_prefs_json")
    private val ounBaManSnapshotJsonKey = stringPreferencesKey("mok_oun_ba_man_snapshot_json")

    val savedSessionJson: Flow<String> = context.betmoDataStore.data.map { prefs ->
        prefs[authSessionJsonKey] ?: ""
    }

    val activeAccountMode: Flow<ActiveAccountMode> = context.betmoDataStore.data.map { prefs ->
        ActiveAccountMode.fromRaw(prefs[activeAccountModeKey])
    }

    val eventVideoSortPrefsJson: Flow<String> = context.betmoDataStore.data.map { prefs ->
        prefs[eventVideoSortPrefsJsonKey] ?: ""
    }

    val savedCardThemeConfigJson: Flow<String> = context.betmoDataStore.data.map { prefs ->
        prefs[cardThemeConfigJsonKey] ?: ""
    }

    private fun cmsConfigJsonKeyForLocale(locale: String) =
        when (val clean = com.example.ui.cms.MokCmsKeyNormalizer.normalizeLocale(locale)) {
            com.example.ui.cms.MokCmsKeyNormalizer.DEFAULT_LOCALE -> cmsConfigJsonKey
            else -> stringPreferencesKey("mok_cms_config_json_$clean")
        }

    fun observeCmsConfigJson(locale: String): Flow<String> {
        val key = cmsConfigJsonKeyForLocale(locale)
        return context.betmoDataStore.data.map { prefs ->
            prefs[key] ?: ""
        }
    }

    val savedCmsConfigJson: Flow<String> = context.betmoDataStore.data.map { prefs ->
        prefs[cmsConfigJsonKey] ?: ""
    }

    val savedSmartTrebleClefConfigJson: Flow<String> = context.betmoDataStore.data.map { prefs ->
        prefs[smartTrebleClefConfigJsonKey] ?: ""
    }

    val savedAppUpdateConfigJson: Flow<String> = context.betmoDataStore.data.map { prefs ->
        prefs[appUpdateConfigJsonKey] ?: ""
    }

    val savedActiveEnsemblesConfigJson: Flow<String> = context.betmoDataStore.data.map { prefs ->
        prefs[activeEnsemblesConfigJsonKey] ?: ""
    }

    val savedBtmoPublicOverviewJson: Flow<String> = context.betmoDataStore.data.map { prefs ->
        prefs[btmoPublicOverviewJsonKey] ?: ""
    }

    val guestEngagementId: Flow<String> = context.betmoDataStore.data.map { prefs ->
        prefs[guestEngagementIdKey] ?: ""
    }

    suspend fun getOrCreateGuestEngagementId(): String {
        val existing = context.betmoDataStore.data.first()[guestEngagementIdKey].orEmpty()
            .trim()
            .replace(Regex("[^a-zA-Z0-9_-]"), "")
        if (existing.length >= 8) return existing
        val generated = "g_${UUID.randomUUID().toString().replace("-", "").take(24)}"
        context.betmoDataStore.edit { prefs ->
            prefs[guestEngagementIdKey] = generated
        }
        return generated
    }

    val dismissedOptionalUpdateVersionCode: Flow<Int> = context.betmoDataStore.data.map { prefs ->
        prefs[dismissedOptionalUpdateCodeKey] ?: 0
    }

    val dismissedOptionalUpdateVersionName: Flow<String> = context.betmoDataStore.data.map { prefs ->
        prefs[dismissedOptionalUpdateNameKey] ?: ""
    }

    val lastInstalledVersionCode: Flow<Int> = context.betmoDataStore.data.map { prefs ->
        prefs[lastInstalledVersionCodeKey] ?: 0
    }

    val readNotificationIds: Flow<Set<String>> = context.betmoDataStore.data.map { prefs ->
        prefs[readNotificationIdsKey] ?: emptySet()
    }

    val shownOsNotificationIds: Flow<Set<String>> = context.betmoDataStore.data.map { prefs ->
        prefs[shownOsNotificationIdsKey] ?: emptySet()
    }

    val pushDeviceToken: Flow<String> = context.betmoDataStore.data.map { prefs ->
        prefs[pushDeviceTokenKey] ?: ""
    }

    val notificationsEnabled: Flow<Boolean> = context.betmoDataStore.data.map { prefs ->
        prefs[notificationsEnabledKey] ?: true
    }

    val chatAppearanceByAccount: Flow<Map<String, ChatAppearancePreferences>> = context.betmoDataStore.data.map { prefs ->
        val raw = prefs[chatAppearanceByAccountJsonKey] ?: ""
        if (raw.isBlank()) return@map emptyMap()
        runCatching {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    put(key, PortalJsonMappers.mapChatAppearancePreferences(obj))
                }
            }
        }.getOrDefault(emptyMap())
    }

    val pinnedChatRoomsByAccount: Flow<Map<String, Set<String>>> = context.betmoDataStore.data.map { prefs ->
        val raw = prefs[pinnedChatRoomsByAccountJsonKey] ?: ""
        if (raw.isBlank()) return@map emptyMap()
        runCatching {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val accountKey = keys.next()
                    val arr = root.optJSONArray(accountKey) ?: continue
                    val ids = buildSet {
                        for (i in 0 until arr.length()) {
                            arr.optString(i).trim().takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                    put(accountKey, ids)
                }
            }
        }.getOrDefault(emptyMap())
    }

    val pinnedChatMessagesByAccount: Flow<Map<String, Map<String, String>>> = context.betmoDataStore.data.map { prefs ->
        val raw = prefs[pinnedChatMessagesByAccountJsonKey] ?: ""
        if (raw.isBlank()) return@map emptyMap()
        runCatching {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val accountKey = keys.next()
                    val obj = root.optJSONObject(accountKey) ?: continue
                    val roomMap = buildMap {
                        val roomKeys = obj.keys()
                        while (roomKeys.hasNext()) {
                            val roomId = roomKeys.next()
                            val msgId = obj.optString(roomId, "").trim()
                            if (roomId.isNotBlank() && msgId.isNotBlank()) {
                                put(roomId, msgId)
                            }
                        }
                    }
                    put(accountKey, roomMap)
                }
            }
        }.getOrDefault(emptyMap())
    }

    val skipWelcome: Flow<Boolean> = context.betmoDataStore.data.map { prefs ->
        prefs[skipWelcomeKey] ?: false
    }

    val reduceMotion: Flow<Boolean> = context.betmoDataStore.data.map { prefs ->
        prefs[reduceMotionKey] ?: false
    }

    val likedNewsIds: Flow<Set<String>> = context.betmoDataStore.data.map { prefs ->
        prefs[likedNewsIdsKey] ?: emptySet()
    }

    val bookmarkedNewsIds: Flow<Set<String>> = context.betmoDataStore.data.map { prefs ->
        prefs[bookmarkedNewsIdsKey] ?: emptySet()
    }

    val selectedBandPathId: Flow<String> = context.betmoDataStore.data.map { prefs ->
        prefs[selectedBandPathIdKey] ?: ""
    }

    val selectedHouseId: Flow<String> = context.betmoDataStore.data.map { prefs ->
        prefs[selectedHouseIdKey] ?: ""
    }

    val joinedClubIds: Flow<Set<String>> = context.betmoDataStore.data.map { prefs ->
        prefs[joinedClubIdsKey] ?: emptySet()
    }

    val chairPollVotes: Flow<Map<String, String>> = context.betmoDataStore.data.map { prefs ->
        (prefs[chairPollVotesKey] ?: emptySet()).mapNotNull { entry ->
            val parts = entry.split("|", limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank()) parts[0] to parts[1] else null
        }.toMap()
    }

    val smartMembershipByUser: Flow<Map<String, String>> = context.betmoDataStore.data.map { prefs ->
        (prefs[smartMembershipRecordsKey] ?: emptySet()).mapNotNull { entry ->
            val parts = entry.split("|", limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) parts[0] to parts[1] else null
        }.toMap()
    }

    val musicClinicDraft: Flow<MusicClinicDraft> = context.betmoDataStore.data.map { prefs ->
        val legacyNotes = prefs[clinicDraftNotesKey] ?: ""
        val probDesc = prefs[clinicDraftProblemDescKey] ?: legacyNotes
        val savedName = prefs[clinicDraftNameKey] ?: ""
        val savedFirst = prefs[clinicDraftFirstNameKey] ?: ""
        val savedLast = prefs[clinicDraftLastNameKey] ?: ""
        MusicClinicDraft(
            service = prefs[clinicDraftServiceKey] ?: "کلینیک موسیقی",
            selectedCategoryId = prefs[clinicDraftCategoryIdKey] ?: "",
            firstName = savedFirst,
            lastName = savedLast,
            name = savedName.ifBlank { listOf(savedFirst, savedLast).filter { it.isNotBlank() }.joinToString(" ") },
            phone = prefs[clinicDraftPhoneKey] ?: "",
            instrumentType = prefs[clinicDraftInstrumentKey] ?: "",
            notes = legacyNotes,
            selectedProblemIds = prefs[clinicDraftProblemsKey] ?: emptySet(),
            problemDescription = probDesc,
            extraNotes = prefs[clinicDraftExtraNotesKey] ?: ""
        )
    }

    suspend fun setSkipWelcome(skip: Boolean) {
        context.betmoDataStore.edit { prefs ->
            prefs[skipWelcomeKey] = skip
        }
    }

    suspend fun setReduceMotion(reduce: Boolean) {
        context.betmoDataStore.edit { prefs ->
            prefs[reduceMotionKey] = reduce
        }
    }

    suspend fun setLikedNewsIds(ids: Set<String>) {
        context.betmoDataStore.edit { prefs ->
            prefs[likedNewsIdsKey] = ids
        }
    }

    suspend fun setBookmarkedNewsIds(ids: Set<String>) {
        context.betmoDataStore.edit { prefs ->
            prefs[bookmarkedNewsIdsKey] = ids
        }
    }

    suspend fun setSelectedBandPathId(pathId: String) {
        context.betmoDataStore.edit { prefs ->
            prefs[selectedBandPathIdKey] = pathId
        }
    }

    suspend fun setSelectedHouseId(houseId: String) {
        context.betmoDataStore.edit { prefs ->
            prefs[selectedHouseIdKey] = houseId
        }
    }

    suspend fun setJoinedClubIds(ids: Set<String>) {
        context.betmoDataStore.edit { prefs ->
            prefs[joinedClubIdsKey] = ids
        }
    }

    suspend fun setChairPollVote(chairId: String, vote: String) {
        if (chairId.isBlank()) return
        context.betmoDataStore.edit { prefs ->
            val current = (prefs[chairPollVotesKey] ?: emptySet())
                .filterNot { it.startsWith("$chairId|") }
                .toMutableSet()
            if (vote.isNotBlank()) current.add("$chairId|${vote.uppercase()}")
            prefs[chairPollVotesKey] = current
        }
    }

    suspend fun saveMusicClinicDraft(draft: MusicClinicDraft) {
        context.betmoDataStore.edit { prefs ->
            val mergedFullName = listOf(draft.firstName.trim(), draft.lastName.trim())
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { draft.name }
            prefs[clinicDraftServiceKey] = draft.service
            prefs[clinicDraftCategoryIdKey] = draft.selectedCategoryId
            prefs[clinicDraftFirstNameKey] = draft.firstName
            prefs[clinicDraftLastNameKey] = draft.lastName
            prefs[clinicDraftNameKey] = mergedFullName
            prefs[clinicDraftPhoneKey] = draft.phone
            prefs[clinicDraftInstrumentKey] = draft.instrumentType
            val mergedDesc = draft.problemDescription.ifBlank { draft.notes }
            prefs[clinicDraftNotesKey] = mergedDesc
            prefs[clinicDraftProblemDescKey] = mergedDesc
            prefs[clinicDraftProblemsKey] = draft.selectedProblemIds
            prefs[clinicDraftExtraNotesKey] = draft.extraNotes
        }
    }

    suspend fun clearMusicClinicDraft() {
        context.betmoDataStore.edit { prefs ->
            prefs.remove(clinicDraftServiceKey)
            prefs.remove(clinicDraftCategoryIdKey)
            prefs.remove(clinicDraftFirstNameKey)
            prefs.remove(clinicDraftLastNameKey)
            prefs.remove(clinicDraftNameKey)
            prefs.remove(clinicDraftPhoneKey)
            prefs.remove(clinicDraftInstrumentKey)
            prefs.remove(clinicDraftNotesKey)
            prefs.remove(clinicDraftProblemsKey)
            prefs.remove(clinicDraftProblemDescKey)
            prefs.remove(clinicDraftExtraNotesKey)
        }
    }

    suspend fun saveSmartMembershipRecord(userKey: String, payloadJson: String) {
        val cleanKey = userKey.trim().ifBlank { "guest" }
        if (payloadJson.isBlank()) return
        context.betmoDataStore.edit { prefs ->
            val current = (prefs[smartMembershipRecordsKey] ?: emptySet())
                .filterNot { it.startsWith("$cleanKey|") }
                .toMutableSet()
            current.add("$cleanKey|$payloadJson")
            prefs[smartMembershipRecordsKey] = current
        }
    }

    suspend fun saveSessionJson(session: PortalAuthSession) {
        if (!session.authenticated || session.isRevoked || session.token.isBlank()) {
            clearSessionJson()
            return
        }
        val encoded = encodePortalSession(session)
        context.betmoDataStore.edit { prefs ->
            prefs[authSessionJsonKey] = encoded
        }
    }

    suspend fun clearSessionJson() {
        context.betmoDataStore.edit { prefs ->
            prefs.remove(authSessionJsonKey)
        }
    }

    suspend fun getActiveAccountMode(): ActiveAccountMode {
        val raw = context.betmoDataStore.data.first()[activeAccountModeKey]
        return ActiveAccountMode.fromRaw(raw)
    }

    suspend fun setActiveAccountMode(mode: ActiveAccountMode) {
        context.betmoDataStore.edit { prefs ->
            prefs[activeAccountModeKey] = mode.storageKey
        }
    }

    suspend fun getEventVideoSort(eventKey: String, accountScope: String = "guest"): BargRizanVideoSort? {
        val cleanEvent = eventKey.trim().uppercase()
        if (cleanEvent.isBlank()) return null
        val cleanScope = accountScope.trim().ifBlank { "guest" }
        val raw = context.betmoDataStore.data.first()[eventVideoSortPrefsJsonKey].orEmpty()
        if (raw.isBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            val scopedKey = "$cleanScope:$cleanEvent"
            val value = obj.optString(scopedKey, "")
            if (value.isBlank()) null else BargRizanVideoSort.fromApiKey(value)
        }.getOrNull()
    }

    suspend fun saveEventVideoSort(eventKey: String, sort: BargRizanVideoSort, accountScope: String = "guest") {
        val cleanEvent = eventKey.trim().uppercase()
        if (cleanEvent.isBlank()) return
        val cleanScope = accountScope.trim().ifBlank { "guest" }
        val scopedKey = "$cleanScope:$cleanEvent"
        context.betmoDataStore.edit { prefs ->
            val currentRaw = prefs[eventVideoSortPrefsJsonKey].orEmpty()
            val obj = runCatching {
                if (currentRaw.isBlank()) JSONObject() else JSONObject(currentRaw)
            }.getOrDefault(JSONObject())
            obj.put(scopedKey, sort.apiKey)
            prefs[eventVideoSortPrefsJsonKey] = obj.toString()
        }
    }

    suspend fun getOunBaManSnapshotJson(): String {
        return context.betmoDataStore.data.first()[ounBaManSnapshotJsonKey].orEmpty()
    }

    suspend fun saveOunBaManSnapshotJson(rawJson: String) {
        context.betmoDataStore.edit { prefs ->
            prefs[ounBaManSnapshotJsonKey] = rawJson
        }
    }

    suspend fun saveCardThemeConfig(config: MokCardThemeConfig) {
        val raw = config.toJson().toString()
        context.betmoDataStore.edit { prefs ->
            prefs[cardThemeConfigJsonKey] = raw
        }
    }

    suspend fun clearCardThemeConfig() {
        context.betmoDataStore.edit { prefs ->
            prefs.remove(cardThemeConfigJsonKey)
        }
    }

    suspend fun saveCmsConfig(
        config: MokCmsConfig,
        locale: String = config.locale
    ) {
        val cleanLocale = com.example.ui.cms.MokCmsKeyNormalizer.normalizeLocale(locale)
        val stamped = if (config.locale == cleanLocale) config else config.copy(locale = cleanLocale)
        val raw = stamped.toJson().toString()
        val key = cmsConfigJsonKeyForLocale(cleanLocale)
        context.betmoDataStore.edit { prefs ->
            prefs[key] = raw
        }
    }

    suspend fun clearCmsConfig(locale: String = com.example.ui.cms.MokCmsKeyNormalizer.DEFAULT_LOCALE) {
        val key = cmsConfigJsonKeyForLocale(locale)
        context.betmoDataStore.edit { prefs ->
            prefs.remove(key)
        }
    }

    suspend fun saveSmartTrebleClefConfig(config: com.example.data.model.SmartTrebleClefConfig) {
        val raw = config.toJson().toString()
        context.betmoDataStore.edit { prefs ->
            prefs[smartTrebleClefConfigJsonKey] = raw
        }
    }

    suspend fun clearSmartTrebleClefConfig() {
        context.betmoDataStore.edit { prefs ->
            prefs.remove(smartTrebleClefConfigJsonKey)
        }
    }

    suspend fun saveAppUpdateConfig(config: com.example.data.model.AppUpdateConfig) {
        val raw = config.toJson().toString()
        context.betmoDataStore.edit { prefs ->
            prefs[appUpdateConfigJsonKey] = raw
        }
    }

    suspend fun saveActiveEnsemblesConfig(config: com.example.data.model.ActiveEnsemblesConfig) {
        val raw = config.toJson().toString()
        context.betmoDataStore.edit { prefs ->
            prefs[activeEnsemblesConfigJsonKey] = raw
        }
    }

    suspend fun clearActiveEnsemblesConfig() {
        context.betmoDataStore.edit { prefs ->
            prefs.remove(activeEnsemblesConfigJsonKey)
        }
    }

    suspend fun saveBtmoPublicOverviewJson(rawJson: String) {
        context.betmoDataStore.edit { prefs ->
            prefs[btmoPublicOverviewJsonKey] = rawJson
        }
    }

    suspend fun saveDismissedOptionalUpdate(versionCode: Int, versionName: String) {
        context.betmoDataStore.edit { prefs ->
            prefs[dismissedOptionalUpdateCodeKey] = versionCode.coerceAtLeast(0)
            prefs[dismissedOptionalUpdateNameKey] = versionName.trim()
        }
    }

    suspend fun clearDismissedOptionalUpdate() {
        context.betmoDataStore.edit { prefs ->
            prefs.remove(dismissedOptionalUpdateCodeKey)
            prefs.remove(dismissedOptionalUpdateNameKey)
        }
    }

    suspend fun saveLastInstalledVersionCode(versionCode: Int) {
        context.betmoDataStore.edit { prefs ->
            prefs[lastInstalledVersionCodeKey] = versionCode.coerceAtLeast(0)
        }
    }

    suspend fun addReadNotificationIds(ids: Collection<String>) {
        val clean = ids.filter { it.isNotBlank() }
        if (clean.isEmpty()) return
        context.betmoDataStore.edit { prefs ->
            val current = (prefs[readNotificationIdsKey] ?: emptySet()).toMutableSet()
            current.addAll(clean)
            prefs[readNotificationIdsKey] = if (current.size > 1000) current.toList().takeLast(1000).toSet() else current
        }
    }

    suspend fun clearReadNotificationIds() {
        context.betmoDataStore.edit { prefs ->
            prefs.remove(readNotificationIdsKey)
        }
    }

    suspend fun addShownOsNotificationIds(ids: Collection<String>) {
        val clean = ids.filter { it.isNotBlank() }
        if (clean.isEmpty()) return
        context.betmoDataStore.edit { prefs ->
            val current = (prefs[shownOsNotificationIdsKey] ?: emptySet()).toMutableSet()
            current.addAll(clean)
            prefs[shownOsNotificationIdsKey] = if (current.size > 500) current.toList().takeLast(500).toSet() else current
        }
    }

    suspend fun savePushDeviceToken(token: String) {
        context.betmoDataStore.edit { prefs ->
            prefs[pushDeviceTokenKey] = token
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.betmoDataStore.edit { prefs ->
            prefs[notificationsEnabledKey] = enabled
        }
    }

    suspend fun saveChatAppearancePreferences(accountKey: String, appearance: ChatAppearancePreferences) {
        val cleanKey = accountKey.trim().ifBlank { "guest" }
        context.betmoDataStore.edit { prefs ->
            val currentRaw = prefs[chatAppearanceByAccountJsonKey] ?: "{}"
            val root = runCatching { JSONObject(currentRaw) }.getOrElse { JSONObject() }
            root.put(cleanKey, PortalJsonMappers.encodeChatAppearancePreferences(appearance))
            prefs[chatAppearanceByAccountJsonKey] = root.toString()
        }
    }

    suspend fun savePinnedChatRooms(accountKey: String, roomIds: Set<String>) {
        val cleanKey = accountKey.trim().ifBlank { "guest" }
        context.betmoDataStore.edit { prefs ->
            val currentRaw = prefs[pinnedChatRoomsByAccountJsonKey] ?: "{}"
            val root = runCatching { JSONObject(currentRaw) }.getOrElse { JSONObject() }
            val arr = JSONArray()
            roomIds.filter { it.isNotBlank() }.forEach { arr.put(it) }
            root.put(cleanKey, arr)
            prefs[pinnedChatRoomsByAccountJsonKey] = root.toString()
        }
    }

    suspend fun savePinnedChatMessages(accountKey: String, pinnedByRoom: Map<String, String>) {
        val cleanKey = accountKey.trim().ifBlank { "guest" }
        context.betmoDataStore.edit { prefs ->
            val currentRaw = prefs[pinnedChatMessagesByAccountJsonKey] ?: "{}"
            val root = runCatching { JSONObject(currentRaw) }.getOrElse { JSONObject() }
            val obj = JSONObject()
            pinnedByRoom.forEach { (roomId, msgId) ->
                if (roomId.isNotBlank() && msgId.isNotBlank()) {
                    obj.put(roomId, msgId)
                }
            }
            root.put(cleanKey, obj)
            prefs[pinnedChatMessagesByAccountJsonKey] = root.toString()
        }
    }

    companion object {
        fun encodePortalSession(session: PortalAuthSession): String {
            val permsArr = JSONArray().apply {
                session.permissions.forEach { put(it) }
            }
            val metaObj = JSONObject().apply {
                session.profileMeta.forEach { (k, v) ->
                    if (!com.example.util.IdentityValidators.isLegacyNationalIdKey(k)) {
                        put(k, v)
                    }
                }
            }
            val missingArr = JSONArray().apply {
                session.missingIdentityFields.forEach { put(it) }
            }
            val photosArr = JSONArray().apply {
                session.profilePhotos.forEach { photo ->
                    put(
                        JSONObject().apply {
                            put("id", photo.id)
                            put("userId", photo.userId)
                            put("imageUrl", photo.imageUrl)
                            put("thumbnailUrl", photo.thumbnailUrl)
                            put("mimeType", photo.mimeType)
                            put("width", photo.width)
                            put("height", photo.height)
                            put("sizeBytes", photo.sizeBytes)
                            put("sortOrder", photo.sortOrder)
                            put("isPrimary", photo.isPrimary)
                            put("createdAt", photo.createdAt)
                        }
                    )
                }
            }
            return JSONObject().apply {
                put("authenticated", session.authenticated)
                put("audience", session.audience.name)
                put("userId", session.userId)
                put("displayName", session.displayName)
                put("firstName", session.firstName)
                put("lastName", session.lastName)
                put("phone", session.phone)
                put("phoneVerified", session.phoneVerified)
                put("username", session.username)
                put("publicUsername", session.resolvedPublicUsername)
                put("role", session.role.backendValue)
                put("roleLabel", session.roleLabel)
                put("angelsStatus", session.angelsStatus.key)
                put("angelsColorGroup", session.angelsColorGroup.key)
                put("studentVerified", session.studentVerified)
                put("membershipApplied", session.membershipApplied)
                put("organizationId", session.organizationId)
                put("position", session.position.key)
                put("chatRulesAccepted", session.chatRulesAccepted)
                put("permissions", permsArr)
                put("mustChangePassword", session.mustChangePassword)
                put("token", session.token)
                put("tokenVersion", session.tokenVersion)
                put("ageGroup", session.ageGroup)
                put("primaryInstrument", session.primaryInstrument)
                put("goalSummary", session.goalSummary)
                put("profileMeta", metaObj)
                put("managedOrganizationId", session.managedOrganizationId)
                put("displayTitle", session.displayTitle)
                put("isRevoked", session.isRevoked)
                put("avatarUrl", session.resolvedAvatarUrl)
                put("identityComplete", session.identityComplete)
                put("missingIdentityFields", missingArr)
                put("profilePhotos", photosArr)
                put("isPrimaryOwner", session.isPrimaryOwner)
                put("adminTier", session.adminTier)
                put("accountStatus", session.accountStatus)
                put("city", session.city)
                put("specialty", session.specialty)
                put("bio", session.bio)
                put("isProfileCreated", session.isProfileCreated)
                put("isProfileComplete", session.isProfileComplete)
                put("profileCompletedBy", session.profileCompletedBy)
                put("profileCompletionPercent", session.profileCompletionPercent)
                put("profileCreatedAt", session.profileCreatedAt)
                put("profileUpdatedAt", session.profileUpdatedAt)
                put("createdAt", session.createdAt)
            }.toString()
        }

        fun decodePortalSession(rawJson: String): PortalAuthSession? {
            if (rawJson.isBlank()) return null
            return runCatching {
                val o = JSONObject(rawJson)
                val authenticated = o.optBoolean("authenticated", false)
                val token = o.optString("token", "")
                val isRevoked = o.optBoolean("isRevoked", false)
                if (!authenticated || isRevoked || token.isBlank()) return@runCatching null

                val rawAudience = o.optString("audience", "VISITOR")
                val parsedAudience = runCatching { AuthAudience.valueOf(rawAudience) }
                    .getOrDefault(AuthAudience.VISITOR)
                val parsedRole = UserRole.fromRaw(o.optString("role", "GUEST"))
                val phoneVerified = o.optBoolean("phoneVerified", false)

                // Fail-closed: never restore an unverified management session from local storage.
                val effectiveAudience = if (
                    parsedAudience == AuthAudience.ADMIN &&
                    parsedRole.isManagementRole &&
                    phoneVerified
                ) {
                    AuthAudience.ADMIN
                } else if (parsedAudience == AuthAudience.ADMIN) {
                    return@runCatching null
                } else {
                    parsedAudience
                }
                val effectiveRole = if (parsedRole.isManagementRole && effectiveAudience != AuthAudience.ADMIN) {
                    UserRole.USER
                } else {
                    parsedRole
                }

                val permsArr = o.optJSONArray("permissions") ?: JSONArray()
                val perms = if (effectiveAudience == AuthAudience.ADMIN) {
                    buildList {
                        for (i in 0 until permsArr.length()) {
                            permsArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                } else {
                    emptyList()
                }
                val metaObj = o.optJSONObject("profileMeta")
                val metaMap = buildMap {
                    if (metaObj != null) {
                        val keys = metaObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            if (!com.example.util.IdentityValidators.isLegacyNationalIdKey(k)) {
                                put(k, metaObj.optString(k, ""))
                            }
                        }
                    }
                }
                val missingArr = o.optJSONArray("missingIdentityFields") ?: JSONArray()
                val missingFields = buildList {
                    for (i in 0 until missingArr.length()) {
                        missingArr.optString(i).takeIf { it.isNotBlank() && !com.example.util.IdentityValidators.isLegacyNationalIdKey(it) }?.let(::add)
                    }
                }
                val photosArr = o.optJSONArray("profilePhotos") ?: JSONArray()
                val photos = buildList {
                    for (i in 0 until photosArr.length()) {
                        val po = photosArr.optJSONObject(i) ?: continue
                        val imgUrl = po.optString("imageUrl", "")
                        if (imgUrl.isBlank()) continue
                        add(
                            com.example.data.model.ProfilePhotoItem(
                                id = po.optString("id", ""),
                                userId = po.optString("userId", ""),
                                imageUrl = imgUrl,
                                thumbnailUrl = po.optString("thumbnailUrl", imgUrl),
                                mimeType = po.optString("mimeType", "image/jpeg"),
                                width = po.optInt("width", 0),
                                height = po.optInt("height", 0),
                                sizeBytes = po.optLong("sizeBytes", 0L),
                                sortOrder = po.optInt("sortOrder", i),
                                isPrimary = po.optBoolean("isPrimary", false),
                                createdAt = po.optString("createdAt", "")
                            )
                        )
                    }
                }.sortedBy { it.sortOrder }

                val firstName = o.optString("firstName", "")
                val lastName = o.optString("lastName", "")
                val phone = o.optString("phone", "")
                val computedMissing = if (missingFields.isNotEmpty()) {
                    missingFields
                } else {
                    com.example.util.IdentityValidators.computeMissingIdentityFields(
                        firstName = firstName,
                        lastName = lastName,
                        phone = phone,
                        isAdminSession = effectiveAudience == AuthAudience.ADMIN
                    )
                }

                PortalAuthSession(
                    authenticated = true,
                    audience = effectiveAudience,
                    userId = o.optString("userId", ""),
                    displayName = o.optString("displayName", ""),
                    firstName = firstName,
                    lastName = lastName,
                    phone = phone,
                    phoneVerified = phoneVerified,
                    username = if (effectiveAudience == AuthAudience.ADMIN) o.optString("username", "") else "",
                    publicUsername = o.optString("publicUsername", metaMap["publicUsername"].orEmpty()),
                    role = effectiveRole,
                    roleLabel = o.optString("roleLabel", effectiveRole.persianLabel).ifBlank { effectiveRole.persianLabel },
                    angelsStatus = AngelsStatus.fromRaw(o.optString("angelsStatus", "NONE")),
                    angelsColorGroup = AngelsColorGroup.fromRaw(o.optString("angelsColorGroup", "NONE")),
                    studentVerified = o.optBoolean("studentVerified", false),
                    membershipApplied = o.optBoolean("membershipApplied", false),
                    organizationId = o.optString("organizationId", ""),
                    position = UserPosition.fromRaw(o.optString("position", "PUBLIC")),
                    chatRulesAccepted = o.optBoolean("chatRulesAccepted", false),
                    permissions = perms,
                    mustChangePassword = o.optBoolean("mustChangePassword", false),
                    token = token,
                    tokenVersion = o.optLong("tokenVersion", 1L),
                    ageGroup = o.optString("ageGroup", ""),
                    primaryInstrument = o.optString("primaryInstrument", ""),
                    goalSummary = o.optString("goalSummary", ""),
                    profileMeta = metaMap,
                    managedOrganizationId = o.optString("managedOrganizationId", ""),
                    displayTitle = o.optString("displayTitle", ""),
                    isRevoked = false,
                    avatarUrl = o.optString("avatarUrl", metaMap["avatarUrl"].orEmpty()),
                    identityComplete = o.optBoolean("identityComplete", computedMissing.isEmpty()),
                    missingIdentityFields = computedMissing,
                    profilePhotos = photos,
                    isPrimaryOwner = o.optBoolean("isPrimaryOwner", false),
                    adminTier = o.optInt("adminTier", 0),
                    accountStatus = o.optString("accountStatus", "ACTIVE"),
                    city = o.optString("city", metaMap["city"].orEmpty()),
                    specialty = o.optString("specialty", metaMap["specialty"].orEmpty()),
                    bio = o.optString("bio", o.optString("goalSummary", "")),
                    isProfileCreated = o.optBoolean("isProfileCreated", firstName.isNotBlank() || lastName.isNotBlank()),
                    isProfileComplete = o.optBoolean("isProfileComplete", computedMissing.isEmpty()),
                    profileCompletedBy = o.optString("profileCompletedBy", "NONE"),
                    profileCompletionPercent = o.optInt("profileCompletionPercent", 0),
                    profileCreatedAt = o.optString("profileCreatedAt", ""),
                    profileUpdatedAt = o.optString("profileUpdatedAt", ""),
                    createdAt = o.optString("createdAt", "")
                )
            }.getOrNull()
        }
    }
}


