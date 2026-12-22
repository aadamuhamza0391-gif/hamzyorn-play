package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hamzyornDataStore by preferencesDataStore(name = "hamzyorn_prefs")

class ThemePreferences(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val LAST_GAME_KEY = stringPreferencesKey("last_game_key")
        val LAST_LESSON_ID = stringPreferencesKey("last_lesson_id")
    }

    val isDarkMode: Flow<Boolean> = context.hamzyornDataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE] ?: true
    }

    val isSoundEnabled: Flow<Boolean> = context.hamzyornDataStore.data.map { prefs ->
        prefs[Keys.SOUND_ENABLED] ?: true
    }

    val lastGameKey: Flow<String> = context.hamzyornDataStore.data.map { prefs ->
        prefs[Keys.LAST_GAME_KEY] ?: GameKeys.MATH
    }

    val lastLessonId: Flow<String> = context.hamzyornDataStore.data.map { prefs ->
        prefs[Keys.LAST_LESSON_ID] ?: "lesson_math_1"
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.hamzyornDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.hamzyornDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setLastGameKey(key: String) {
        context.hamzyornDataStore.edit { it[Keys.LAST_GAME_KEY] = key }
    }

    suspend fun setLastLessonId(id: String) {
        context.hamzyornDataStore.edit { it[Keys.LAST_LESSON_ID] = id }
    }
}
