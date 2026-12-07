package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.betmoDataStore: DataStore<Preferences> by preferencesDataStore(name = "betmo_prefs")

data class MusicClinicDraft(
    val service: String = "۱. بهبود نوازندگی",
    val name: String = "",
    val phone: String = "",
    val notes: String = ""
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
    private val clinicDraftNameKey = stringPreferencesKey("music_clinic_draft_name")
    private val clinicDraftPhoneKey = stringPreferencesKey("music_clinic_draft_phone")
    private val clinicDraftNotesKey = stringPreferencesKey("music_clinic_draft_notes")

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

    val musicClinicDraft: Flow<MusicClinicDraft> = context.betmoDataStore.data.map { prefs ->
        MusicClinicDraft(
            service = prefs[clinicDraftServiceKey] ?: "۱. بهبود نوازندگی",
            name = prefs[clinicDraftNameKey] ?: "",
            phone = prefs[clinicDraftPhoneKey] ?: "",
            notes = prefs[clinicDraftNotesKey] ?: ""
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

    suspend fun saveMusicClinicDraft(draft: MusicClinicDraft) {
        context.betmoDataStore.edit { prefs ->
            prefs[clinicDraftServiceKey] = draft.service
            prefs[clinicDraftNameKey] = draft.name
            prefs[clinicDraftPhoneKey] = draft.phone
            prefs[clinicDraftNotesKey] = draft.notes
        }
    }

    suspend fun clearMusicClinicDraft() {
        context.betmoDataStore.edit { prefs ->
            prefs.remove(clinicDraftServiceKey)
            prefs.remove(clinicDraftNameKey)
            prefs.remove(clinicDraftPhoneKey)
            prefs.remove(clinicDraftNotesKey)
        }
    }
}


