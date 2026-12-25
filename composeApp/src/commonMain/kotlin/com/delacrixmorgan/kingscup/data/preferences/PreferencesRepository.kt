package com.delacrixmorgan.kingscup.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.delacrixmorgan.kingscup.data.preferences.model.LocalePreference
import com.delacrixmorgan.kingscup.data.preferences.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The language isn't here, because the system keeps it. See LocaleHelper. */
class PreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    companion object {
        private val KEY_OLD_LANGUAGE = stringPreferencesKey("GoqLZdFnasfFBnsgfQfm")
        private const val OLD_KOREAN_CODE = "kr" // Saved by versions up to 2026.5
        private val KEY_THEME = stringPreferencesKey("hzYuGtNdgwJTBrCPspAP")
        private val KEY_JOKER_ENABLED = booleanPreferencesKey("ffhrUNfmCXujeNiwVrPH")
        private val KEY_COUNTS_VISITS = booleanPreferencesKey("counts_visits")
    }

    val themeFlow: Flow<ThemePreference>
        get() = dataStore.data
            .map { ThemePreference.valueOf(it[KEY_THEME] ?: ThemePreference.Default.name) }

    suspend fun saveTheme(value: ThemePreference) {
        dataStore.edit { it[KEY_THEME] = value.name }
    }

    val jokerEnabledFlow: Flow<Boolean>
        get() = dataStore.data
            .map { it[KEY_JOKER_ENABLED] ?: true }

    suspend fun saveJokerEnabled(value: Boolean) {
        dataStore.edit { it[KEY_JOKER_ENABLED] = value }
    }

    /** Whether visits to the web version may be counted. Null as long as nobody answered. */
    val countsVisitsFlow: Flow<Boolean?>
        get() = dataStore.data
            .map { it[KEY_COUNTS_VISITS] }

    suspend fun saveCountsVisits(value: Boolean) {
        dataStore.edit { it[KEY_COUNTS_VISITS] = value }
    }

    /** Versions up to 2026.6 kept the language here. Null when there is none, and after [forgetOldLanguage]. */
    suspend fun oldLanguage(): LocalePreference? {
        val code = dataStore.data.first()[KEY_OLD_LANGUAGE]
        return if (code == OLD_KOREAN_CODE) LocalePreference.Korean else LocalePreference.entries.firstOrNull { it.code == code }
    }

    suspend fun forgetOldLanguage() {
        dataStore.edit { it.remove(KEY_OLD_LANGUAGE) }
    }
}
