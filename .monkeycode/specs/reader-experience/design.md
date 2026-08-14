# 阅读体验增强 (Reader Experience)

Feature Name: reader-experience
Updated: 2026-08-14

## Description

为小说阅读器新增三项阅读体验增强：多套预置阅读背景与自定义背景色、预设式翻页触摸区域布局、底部常驻阅读进度条。背景方案与触摸布局偏好通过 DataStore 持久化，跨会话保持。

## Architecture

```mermaid
graph TD
    RD["ReaderScreen"]
    RVM["ReaderViewModel"]
    PREFS["PreferencesRepository"]
    DS["DataStore"]
    COLOR["Color.kt 背景方案定义"]

    RD --> RVM
    RVM --> PREFS
    PREFS --> DS
    RD --> COLOR
```

实现保持 MVVM 分层，改动集中在 UI 层与偏好数据层：

- **偏好层**：`ReaderPreferences` 扩展背景方案与触摸布局字段，`PreferencesRepository` 增加对应读写方法。
- **UI 层**：`ReaderScreen` 根据偏好渲染背景、映射触摸区域、显示底部进度条；控制栏新增背景选择与触摸布局选择入口。
- **ViewModel 层**：暴露背景、布局、进度相关状态与操作。

## Components and Interfaces

### 1. 阅读背景方案（Color.kt）

```kotlin
enum class ReaderBackground {
    BEIGE,      // 米黄  背景 0xFFFDF6E3 文字 0xFF212121
    GREEN,      // 护眼绿 背景 0xFFC7EDCC 文字 0xFF1B5E20
    WHITE,      // 纯白  背景 0xFFFFFFFF 文字 0xFF212121
    NIGHT,      // 夜间黑 背景 0xFF1A1A1A 文字 0xFFE0E0E0
    INK_BLUE,   // 墨蓝  背景 0xFF1E2A3A 文字 0xFFB0C4DE
    CUSTOM      // 自定义（背景色+文字色由用户设定）
}

data class ReaderBackgroundScheme(
    val name: String,
    val background: Color,
    val text: Color
)

val PresetBackgrounds: Map<ReaderBackground, ReaderBackgroundScheme> = ...
```

- `ReaderBackgroundScheme` 封装背景色与文字色组合，UI 统一从该模型取色。
- `CUSTOM` 方案的背景色与文字色来自用户自定义存储。

### 2. 翻页触摸布局（ReaderScreen.kt）

```kotlin
enum class TapLayout {
    THIRD,          // 三分区：左翻上页 / 中菜单 / 右翻下页
    QUARTER,        // 四分区：左翻上页 / 中左菜单 / 中右菜单 / 右翻下页
    SIDES           // 仅左右：整屏左半翻上页 / 右半翻下页，点击菜单需用控制栏
}

fun tapAction(layout: TapLayout, x: Float, width: Float): TapAction
```

- `tapAction` 将触摸坐标映射为 `TapAction`（PREV_PAGE / NEXT_PAGE / TOGGLE_CONTROLS）。
- 布局映射逻辑为纯函数，便于单元测试。
- pdf 与 txt 阅读器共用该映射。

### 3. 阅读进度（ReaderScreen.kt + ReaderViewModel.kt）

```kotlin
data class ReadingProgressUi(
    val percent: Float,   // 0..1
    val label: String     // 例如 "第 3 / 共 20 章" 或 "第 12 / 总 100 页"
)

fun computeTxtProgress(currentChapter: Int, totalChapters: Int,
                       currentParagraph: Int, chapterParagraphs: Int): ReadingProgressUi

fun computePdfProgress(currentPage: Int, pageCount: Int): ReadingProgressUi
```

- 进度条为阅读器底部常驻组件（`LinearProgressIndicator` + 百分比文本 + 页码文本）。
- 控制栏显示时进度条仍保留在底部，位于控制栏之上。
- txt/epub 计算：章节加权百分比 `(currentChapter + currentParagraph/chapterParagraphs) / totalChapters`。
- pdf 计算：`(currentPage + 1) / pageCount`。

### 4. 偏好持久化（PreferencesRepository.kt）

```kotlin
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
```

新增 DataStore keys：

| Key | 类型 | 默认 |
|-----|------|------|
| `background` | String | `BEIGE` |
| `custom_background_color` | Long | 米黄 |
| `custom_text_color` | Long | 深灰 |
| `tap_layout` | String | `THIRD` |

新增方法：`setBackground`, `setCustomColors`, `setTapLayout`。

## Data Models

无新增数据库表；全部为 DataStore 偏好字段，模型见上文 `ReaderPreferences`。

## Correctness Properties

1. **位置保持**：切换背景或触摸布局不得改变当前章节与段落位置。
2. **对比度可达**：自定义背景色必须自动推导对比度达标的文字色（深底配浅字、浅底配深字）。
3. **进度准确性**：txt 百分比随章节与段落实时更新；pdf 百分比与页码严格对应。
4. **偏好持久化**：背景、布局、自定义色均写入 DataStore，重启后恢复。
5. **布局映射确定性**：同一坐标在同一布局下必须映射到同一动作，为纯函数。

## Error Handling

| 场景 | 处理策略 |
|------|----------|
| DataStore 读取偏好失败 | 回退默认值（米黄背景、三分区布局），不阻塞渲染 |
| 自定义背景色对比度过低 | 自动取反色阶并调整亮度，保证文字可读 |
| 触摸布局存储值非法 | 解析失败时回退三分区布局 |

## Test Strategy

- **单元测试**：`tapAction` 三分区/四分区/仅左右映射正确性；txt/pdf 进度计算；背景对比度推导。
- **持久化测试**：`PreferencesRepository` 背景与布局读写回读一致。
- **UI 验证**：真机/模拟器切换背景、选择触摸布局、观察底部进度条更新。
- **构建验证**：`./gradlew assembleDebug testDebugUnitTest` 通过。

## References

^1: (Android 官方文档) - [DataStore 存储偏好](https://developer.android.com/topic/libraries/architecture/datastore)
^2: (Jetpack Compose) - [LinearProgressIndicator](https://developer.android.com/reference/kotlin/androidx/compose/material3/package-summary#LinearProgressIndicator)
