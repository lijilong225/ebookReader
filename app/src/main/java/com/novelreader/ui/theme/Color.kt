package com.novelreader.ui.theme

import androidx.compose.ui.graphics.Color

val Primary = Color(0xFF3F51B5)
val PrimaryDark = Color(0xFF303F9F)
val PrimaryLight = Color(0xFFC5CAE9)
val Accent = Color(0xFFFF6E40)

val LightBackground = Color(0xFFFDF6E3)
val DarkBackground = Color(0xFF1A1A1A)

val TextPrimary = Color(0xFF212121)
val TextSecondary = Color(0xFF757575)
val DividerColor = Color(0xFFE0E0E0)

val DarkSurface = Color(0xFF2D2D2D)
val DarkSurfaceHigh = Color(0xFF3A3A3A)

enum class ReaderBackground(val label: String) {
    BEIGE("米黄"),
    GREEN("护眼绿"),
    WHITE("纯白"),
    NIGHT("夜间黑"),
    INK_BLUE("墨蓝"),
    CUSTOM("自定义");

    companion object {
        fun fromName(name: String): ReaderBackground =
            entries.firstOrNull { it.name == name } ?: BEIGE
    }
}

data class ReaderBackgroundScheme(
    val name: String,
    val background: Color,
    val text: Color
)

val PresetBackgrounds: Map<ReaderBackground, ReaderBackgroundScheme> = mapOf(
    ReaderBackground.BEIGE to ReaderBackgroundScheme(
        name = "米黄",
        background = Color(0xFFFDF6E3),
        text = Color(0xFF212121)
    ),
    ReaderBackground.GREEN to ReaderBackgroundScheme(
        name = "护眼绿",
        background = Color(0xFFC7EDCC),
        text = Color(0xFF1B5E20)
    ),
    ReaderBackground.WHITE to ReaderBackgroundScheme(
        name = "纯白",
        background = Color(0xFFFFFFFF),
        text = Color(0xFF212121)
    ),
    ReaderBackground.NIGHT to ReaderBackgroundScheme(
        name = "夜间黑",
        background = Color(0xFF1A1A1A),
        text = Color(0xFFE0E0E0)
    ),
    ReaderBackground.INK_BLUE to ReaderBackgroundScheme(
        name = "墨蓝",
        background = Color(0xFF1E2A3A),
        text = Color(0xFFB0C4DE)
    )
)

fun brightnessOf(color: Color): Float =
    0.299f * color.red + 0.587f * color.green + 0.114f * color.blue

fun deriveTextColor(background: Color): Color =
    if (brightnessOf(background) > 0.5f) Color(0xFF212121) else Color(0xFFE0E0E0)
