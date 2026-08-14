# 九宫格触摸布局自定义 (Tap Grid Customization)

Feature Name: tap-grid-customization
Updated: 2026-08-14

## Description

将阅读器翻页触摸区域从"预设式布局"（三分区/四分区/仅左右）升级为"九宫格自定义"：屏幕内容区域按横纵三等分划分 3x3 网格，每个单元格可独立配置点击动作（向前翻页 / 向后翻页 / 显示功能设定）。设置界面以九宫格预览图形式展示并支持逐格点选配置，配置持久化到 DataStore。旧的预设布局概念被完全移除。

## Architecture

```mermaid
graph TD
    RD["ReaderScreen"]
    RVM["ReaderViewModel"]
    PREFS["PreferencesRepository"]
    DS["DataStore"]

    RD --> RVM
    RVM --> PREFS
    PREFS --> DS
```

实现仍保持 MVVM 分层，核心改动：

- **数据层**：`TapLayout` 枚举替换为 `TapGridCell` 动作枚举与九格配置模型 `TapGridConfig`（9 个动作，按索引 0..8 排列）。
- **UI 层**：`tapAction` 改为按九宫格坐标 + 单元格配置映射；`TapLayoutSheet` 重写为九宫格预览点选面板。
- **ViewModel 层**：`tapLayout` 字段替换为九格配置，暴露对应设置方法。

## Components and Interfaces

### 1. 动作与配置模型（PreferencesRepository.kt）

```kotlin
enum class TapGridAction(val label: String) {
    PREV_PAGE("向前翻页"),
    NEXT_PAGE("向后翻页"),
    TOGGLE_CONTROLS("显示功能设定");
}

data class TapGridConfig(
    val actions: List<TapGridAction> = defaultActions() // 9 个动作，行主序 0..8
) {
    fun actionAt(row: Int, col: Int): TapGridAction
    fun withAction(row: Int, col: Int, action: TapGridAction): TapGridConfig
    companion object {
        fun defaultActions(): List<TapGridAction>
        fun fromString(s: String): TapGridConfig  // "PPPMMMNNN" 格式解析，非法回退默认
        fun toString(c: TapGridConfig): String    // 每格动作首字符拼接，如 "PPPMMMNNN"
    }
}
```

- 单元格索引行主序：索引 = `row * 3 + col`。
- 默认配置：左列（col=0）PREV_PAGE、中列（col=1）TOGGLE_CONTROLS、右列（col=2）NEXT_PAGE。
- 序列化格式为 9 字符字符串（`P`=向前、`M`=控制栏、`N`=向后），存入单个 DataStore key。

### 2. 触摸映射（ReaderScreen.kt）

```kotlin
fun tapAction(config: TapGridConfig, x: Float, y: Float,
              width: Float, height: Float): TapAction
```

- 将触摸点换算到九宫格：`row = (y / height * 3).coerceIn(0,2).toInt()`、`col = (x / width * 3).coerceIn(0,2).toInt()`。
- 从 `config.actionAt(row, col)` 取得动作返回。
- 仍为纯函数，txt 与 pdf 共用，高度参数由各阅读器传入内容区实际高度。
- `TapAction` 枚举保留（PREV_PAGE / NEXT_PAGE / TOGGLE_CONTROLS），作为动作统一出口。

### 3. 设置面板（ReaderScreen.kt）

```kotlin
@Composable
private fun TapGridSheet(
    config: TapGridConfig,
    onSelect: (TapGridConfig) -> Unit,
    onDismiss: () -> Unit,
    scheme: ReaderBackgroundScheme
)
```

- 顶部展示 3x3 网格预览图，每个格子显示动作图标/首字符与含义。
- 点击某格弹出动作选择（3 个动作按钮），选定后更新该格并回传新配置。
- 支持"还原默认"按钮，一键恢复左中右默认布局。

### 4. 偏好持久化（PreferencesRepository.kt）

`ReaderPreferences.tapLayout: TapLayout` 字段替换为：

```kotlin
val tapGrid: TapGridConfig = TapGridConfig()
```

| Key | 类型 | 默认 |
|-----|------|------|
| `tap_grid` | String | `"PMNPMNPMN"`（左列向前、中列控制栏、右列向后，行主序 9 字符） |

- 新增方法：`setTapGrid(config: TapGridConfig)`。
- `tapAction` 相关旧调用点、`setTapLayout` 方法一并移除/替换。

## Data Models

无新增数据库表；九宫格配置作为单个字符串偏好存入 DataStore，模型见上文 `TapGridConfig`。

## Correctness Properties

1. **网格确定性**：同一坐标、同一配置必须映射到同一动作，`tapAction` 为纯函数。
2. **配置完整性**：任何读写路径下配置始终为 9 个动作；非法序列化值回退默认配置。
3. **位置保持**：修改九宫格配置不得改变当前章节与段落位置。
4. **偏好持久化**：任一单元格改动后完整配置写入 DataStore，重启恢复。
5. **全格式覆盖**：txt、epub、pdf 阅读器共用同一九宫格映射与配置。

## Error Handling

| 场景 | 处理策略 |
|------|----------|
| `tap_grid` 序列化值非法（长度≠9 或含未知字符） | `TapGridConfig.fromString` 回退默认配置，不阻塞渲染 |
| DataStore 读取失败 | 使用默认九宫格配置 |
| 触摸点在边界（坐标为负或超范围） | 坐标按 `coerceIn` 收敛到 0..8 单元格 |

## Test Strategy

- **单元测试**：九宫格坐标→单元格映射（9 个格子全覆盖）；默认配置动作排列；`fromString`/`toString` 往返一致与非法输入回退；`withAction` 修改单格后其余格不变。
- **持久化测试**：`PreferencesRepository` 九宫格配置写入读出回读一致。
- **UI 验证**：真机/模拟器打开设置面板，逐格设定动作，确认点击行为即时生效且重启后保持。
- **构建验证**：`./gradlew assembleDebug testDebugUnitTest` 通过。

## References

^1: (Android 官方文档) - [DataStore 存储偏好](https://developer.android.com/topic/libraries/architecture/datastore)
