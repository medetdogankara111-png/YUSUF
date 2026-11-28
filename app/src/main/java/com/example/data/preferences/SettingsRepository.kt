package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "wordnote_settings")

enum class ThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Açık"),
    DARK("Koyu")
}

enum class QuizDirection(val label: String) {
    EN_TO_TR("İngilizce → Türkçe"),
    TR_TO_EN("Türkçe → İngilizce")
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val dailyGoal: Int = 10,
    val defaultQuizDirection: QuizDirection = QuizDirection.EN_TO_TR,
    val defaultQuizCount: Int = 10 // -1 means All
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val DEFAULT_QUIZ_DIRECTION = stringPreferencesKey("default_quiz_direction")
        val DEFAULT_QUIZ_COUNT = intPreferencesKey("default_quiz_count")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: ThemeMode.LIGHT
        val goal = (prefs[Keys.DAILY_GOAL] ?: 10).coerceIn(3, 50)
        val direction = prefs[Keys.DEFAULT_QUIZ_DIRECTION]?.let { name ->
            QuizDirection.entries.firstOrNull { it.name == name }
        } ?: QuizDirection.EN_TO_TR
        val count = prefs[Keys.DEFAULT_QUIZ_COUNT] ?: 10

        UserSettings(
            themeMode = theme,
            dailyGoal = goal,
            defaultQuizDirection = direction,
            defaultQuizCount = count
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDailyGoal(goal: Int) {
        context.dataStore.edit { it[Keys.DAILY_GOAL] = goal.coerceIn(3, 50) }
    }

    suspend fun setDefaultQuizDirection(direction: QuizDirection) {
        context.dataStore.edit { it[Keys.DEFAULT_QUIZ_DIRECTION] = direction.name }
    }

    suspend fun setDefaultQuizCount(count: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_QUIZ_COUNT] = count }
    }
}
