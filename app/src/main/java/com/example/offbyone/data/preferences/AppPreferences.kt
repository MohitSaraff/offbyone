package com.example.offbyone.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.offbyone.core.ui.theme.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "offbyone_prefs")

@Singleton
class AppPreferences internal constructor(
    private val dataStore: DataStore<Preferences>
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(context.appDataStore)

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CODE_FONT_SIZE = intPreferencesKey("code_font_size")
        val AUDIENCE = stringPreferencesKey("selected_audience")
        val LAST_PROBLEM_SLUG = stringPreferencesKey("last_problem_slug")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
    }

    val themeMode: Flow<ThemeMode> = dataStore.data.map { prefs ->
        when (prefs[Keys.THEME_MODE]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.SYSTEM.name -> ThemeMode.SYSTEM
            else -> ThemeMode.DARK
        }
    }

    val codeFontSizeSp: Flow<Int> = dataStore.data.map { prefs ->
        (prefs[Keys.CODE_FONT_SIZE] ?: 14).coerceIn(11, 22)
    }

    val selectedAudience: Flow<String> = dataStore.data.map { prefs ->
        prefs[Keys.AUDIENCE] ?: "student"
    }

    val lastOpenedSlug: Flow<String?> = dataStore.data.map { prefs ->
        prefs[Keys.LAST_PROBLEM_SLUG]
    }

    val dailyGoal: Flow<Int> = dataStore.data.map { prefs ->
        (prefs[Keys.DAILY_GOAL] ?: 3).coerceIn(1, 20)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setCodeFontSizeSp(sizeSp: Int) {
        dataStore.edit { it[Keys.CODE_FONT_SIZE] = sizeSp.coerceIn(11, 22) }
    }

    suspend fun setSelectedAudience(audience: String) {
        dataStore.edit { it[Keys.AUDIENCE] = audience }
    }

    suspend fun setLastOpenedSlug(slug: String) {
        dataStore.edit { it[Keys.LAST_PROBLEM_SLUG] = slug }
    }

    suspend fun setDailyGoal(goal: Int) {
        dataStore.edit { it[Keys.DAILY_GOAL] = goal.coerceIn(1, 20) }
    }
}
