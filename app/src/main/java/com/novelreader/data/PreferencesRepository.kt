package com.novelreader.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class ReaderPreferences(
    val fontSize: Float = 18f,
    val lineSpacing: Float = 1.5f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isDarkReader: Boolean = false
)

private val Context.dataStore by preferencesDataStore(name = "reader_prefs")

class PreferencesRepository(private val context: Context) {

    private val fontSizeKey = floatPreferencesKey("font_size")
    private val lineSpacingKey = floatPreferencesKey("line_spacing")
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val darkReaderKey = stringPreferencesKey("dark_reader")

    val prefs: Flow<ReaderPreferences> = context.dataStore.data.map { prefs ->
        ReaderPreferences(
            fontSize = prefs[fontSizeKey] ?: 18f,
            lineSpacing = prefs[lineSpacingKey] ?: 1.5f,
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[themeModeKey] ?: "SYSTEM")
            }.getOrDefault(ThemeMode.SYSTEM),
            isDarkReader = prefs[darkReaderKey]?.toBoolean() ?: false
        )
    }

    suspend fun setFontSize(size: Float) {
        context.dataStore.edit { it[fontSizeKey] = size }
    }

    suspend fun setLineSpacing(spacing: Float) {
        context.dataStore.edit { it[lineSpacingKey] = spacing }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[themeModeKey] = mode.name }
    }

    suspend fun setDarkReader(dark: Boolean) {
        context.dataStore.edit { it[darkReaderKey] = dark.toString() }
    }
}
