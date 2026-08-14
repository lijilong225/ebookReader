package com.novelreader.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.novelreader.ui.theme.ReaderBackground
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class TapLayout(val label: String) {
    THIRD("三分区"),
    QUARTER("四分区"),
    SIDES("仅左右");

    companion object {
        fun fromName(name: String): TapLayout =
            entries.firstOrNull { it.name == name } ?: THIRD
    }
}

data class ReaderPreferences(
    val fontSize: Float = 18f,
    val lineSpacing: Float = 1.5f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isDarkReader: Boolean = false,
    val background: ReaderBackground = ReaderBackground.BEIGE,
    val customBackgroundColor: Long = 0xFFFDF6E3,
    val customTextColor: Long = 0xFF212121,
    val tapLayout: TapLayout = TapLayout.THIRD
)

private val Context.dataStore by preferencesDataStore(name = "reader_prefs")

class PreferencesRepository(private val context: Context) {

    private val fontSizeKey = floatPreferencesKey("font_size")
    private val lineSpacingKey = floatPreferencesKey("line_spacing")
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val darkReaderKey = stringPreferencesKey("dark_reader")
    private val backgroundKey = stringPreferencesKey("background")
    private val customBackgroundColorKey = longPreferencesKey("custom_background_color")
    private val customTextColorKey = longPreferencesKey("custom_text_color")
    private val tapLayoutKey = stringPreferencesKey("tap_layout")

    val prefs: Flow<ReaderPreferences> = context.dataStore.data.map { prefs ->
        ReaderPreferences(
            fontSize = prefs[fontSizeKey] ?: 18f,
            lineSpacing = prefs[lineSpacingKey] ?: 1.5f,
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[themeModeKey] ?: "SYSTEM")
            }.getOrDefault(ThemeMode.SYSTEM),
            isDarkReader = prefs[darkReaderKey]?.toBoolean() ?: false,
            background = ReaderBackground.fromName(prefs[backgroundKey] ?: "BEIGE"),
            customBackgroundColor = prefs[customBackgroundColorKey] ?: 0xFFFDF6E3,
            customTextColor = prefs[customTextColorKey] ?: 0xFF212121,
            tapLayout = TapLayout.fromName(prefs[tapLayoutKey] ?: "THIRD")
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

    suspend fun setBackground(background: ReaderBackground) {
        context.dataStore.edit { it[backgroundKey] = background.name }
    }

    suspend fun setCustomColors(background: Long, text: Long) {
        context.dataStore.edit {
            it[customBackgroundColorKey] = background
            it[customTextColorKey] = text
        }
    }

    suspend fun setTapLayout(layout: TapLayout) {
        context.dataStore.edit { it[tapLayoutKey] = layout.name }
    }
}
