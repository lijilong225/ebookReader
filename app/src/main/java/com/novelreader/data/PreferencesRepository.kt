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

enum class TapGridAction(val label: String, val token: Char) {
    PREV_PAGE("向前翻页", 'P'),
    NEXT_PAGE("向后翻页", 'N'),
    TOGGLE_CONTROLS("显示功能设定", 'M');

    companion object {
        fun fromToken(token: Char): TapGridAction? =
            entries.firstOrNull { it.token == token }
    }
}

data class TapGridConfig(
    val actions: List<TapGridAction> = defaultActions()
) {
    init {
        require(actions.size == GRID_SIZE) { "TapGridConfig must have exactly $GRID_SIZE actions" }
    }

    fun actionAt(row: Int, col: Int): TapGridAction =
        actions[row * 3 + col]

    fun withAction(row: Int, col: Int, action: TapGridAction): TapGridConfig =
        TapGridConfig(actions.toMutableList().also { it[row * 3 + col] = action })

    fun toSerialized(): String = actions.joinToString("") { it.token.toString() }

    companion object {
        const val GRID_SIZE = 9

        fun defaultActions(): List<TapGridAction> = listOf(
            TapGridAction.PREV_PAGE,       TapGridAction.TOGGLE_CONTROLS, TapGridAction.NEXT_PAGE,
            TapGridAction.PREV_PAGE,       TapGridAction.TOGGLE_CONTROLS, TapGridAction.NEXT_PAGE,
            TapGridAction.PREV_PAGE,       TapGridAction.TOGGLE_CONTROLS, TapGridAction.NEXT_PAGE
        )

        fun fromSerialized(s: String): TapGridConfig {
            if (s.length != GRID_SIZE) return TapGridConfig()
            val actions = s.map { TapGridAction.fromToken(it) }
            if (actions.any { it == null }) return TapGridConfig()
            return TapGridConfig(actions.map { it!! })
        }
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
    val tapGrid: TapGridConfig = TapGridConfig()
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
    private val tapGridKey = stringPreferencesKey("tap_grid")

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
            tapGrid = TapGridConfig.fromSerialized(prefs[tapGridKey] ?: "")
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

    suspend fun setTapGrid(config: TapGridConfig) {
        context.dataStore.edit { it[tapGridKey] = config.toSerialized() }
    }
}
