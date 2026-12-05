package vn.camviet.progress

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import vn.camviet.domain.learning.ContextPreference
import vn.camviet.domain.learning.Voice

/**
 * Learner settings (TECH_DESIGN_PHASE1 §6.1): DataStore file datastore/settings.preferences_pb,
 * included in Auto Backup (backup_rules.xml, data_extraction_rules.xml). No personal data, no ad consent here.
 */
class SettingsStore(private val store: DataStore<Preferences>) {
    val contextPreference: Flow<ContextPreference> = store.data.map { p ->
        ContextPreference.entries.firstOrNull { it.track == p[CONTEXT] } ?: ContextPreference.ALL
    }

    /** Reading voice (female / male). */
    val voice: Flow<Voice> = store.data.map { p -> Voice.of(p[VOICE]) ?: Voice.DEFAULT }

    suspend fun setVoice(value: Voice) {
        store.edit { it[VOICE] = value.key }
    }

    suspend fun contextPreference(): ContextPreference = contextPreference.first()

    suspend fun setContextPreference(value: ContextPreference) {
        store.edit { it[CONTEXT] = value.track }
    }

    /** Earned badges as "id:millis" (kept for good; part of Auto Backup with the rest of this file). */
    suspend fun badges(): Set<String> = store.data.first()[BADGES].orEmpty()

    suspend fun addBadges(values: Set<String>) {
        store.edit { it[BADGES] = it[BADGES].orEmpty() + values }
    }

    /** Phrasebook situations the learner has opened (badge "Tự tin giao tiếp"). */
    suspend fun situationsOpened(): Set<String> = store.data.first()[SITUATIONS].orEmpty()

    suspend fun markSituationOpened(id: String) {
        store.edit { it[SITUATIONS] = it[SITUATIONS].orEmpty() + id }
    }

    companion object {
        /** Must stay "settings": the backup rules name datastore/settings.preferences_pb. */
        const val FILE = "settings"
        private val CONTEXT = stringPreferencesKey("context_preference")
        private val VOICE = stringPreferencesKey("voice")
        private val BADGES = stringSetPreferencesKey("badges")
        private val SITUATIONS = stringSetPreferencesKey("phrase_situations_opened")
        private val Context.settingsDataStore by preferencesDataStore(FILE)

        fun of(context: Context) = SettingsStore(context.applicationContext.settingsDataStore)
    }
}
