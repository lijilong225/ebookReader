# 小说阅读器 (Novel Reader)

Feature Name: novel-reader
Updated: 2026-08-12

## Description

小说阅读器是一款本地优先的安卓电子书阅读应用，使用 Kotlin 与 Jetpack Compose 构建，最低支持 Android 6.0 (API 23)。应用支持 txt、pdf、epub 三种格式的电子书导入与阅读，提供书架管理、断点续读、章节目录导航、字体大小调整与暗色模式等能力。所有数据存储于设备本地，无网络依赖。

## Architecture

```mermaid
graph TD
    UI["Compose UI Layer"]
    VM["ViewModel Layer"]
    USE["UseCase Layer"]
    PARSER["Parser Layer"]
    DATA["Data Layer"]
    DB["Room Database"]
    FS["App Private Storage"]

    UI --> VM
    VM --> USE
    USE --> PARSER
    USE --> DATA
    DATA --> DB
    DATA --> FS
    PARSER --> FS

    subgraph UI
        BS["BookshelfScreen"]
        RD["ReaderScreen"]
        ST["SettingsScreen"]
    end
```

应用采用 MVVM 分层架构：

- **UI 层**：Jetpack Compose 界面，包含书架、阅读器、设置三个页面。
- **ViewModel 层**：持有界面状态，通过 StateFlow 向 UI 层暴露可观察状态。
- **UseCase 层**：封装导入、删除、进度读写等业务操作。
- **Parser 层**：按格式解析 txt/epub/pdf 内容，输出统一的结构化内容模型。
- **Data 层**：Room 数据库持久化元数据与进度，文件系统管理书籍文件。

## Components and Interfaces

### 1. BookRepository（书籍仓库）

负责书籍元数据与文件的统一管理。

| 接口 | 说明 |
|------|------|
| `importBook(uri): Result<Book>` | 从内容 URI 导入书籍，复制文件到私有存储并写入数据库 |
| `deleteBook(book: Book)` | 删除书籍文件、数据库记录与进度 |
| `observeBooks(): Flow<List<Book>>` | 观察书架书籍列表 |
| `getBook(id): Book` | 按 ID 获取书籍 |

### 2. ProgressRepository（进度仓库）

负责阅读进度的读写。

| 接口 | 说明 |
|------|------|
| `getProgress(bookId): ReadingProgress?` | 获取书籍进度 |
| `saveProgress(progress: ReadingProgress)` | 保存/更新进度 |
| `deleteProgress(bookId)` | 删除进度 |

### 3. ReaderParser（阅读解析器，接口）

统一解析入口，按书籍格式分派到具体实现。

| 接口 | 说明 |
|------|------|
| `parse(book): ParsedBook` | 解析书籍，产出章节与正文内容 |
| `supports(format): Boolean` | 判断是否支持某格式 |

### 4. ParsedBook（解析结果模型）

```kotlin
data class ParsedBook(
    val title: String,
    val author: String?,
    val coverUri: Uri?,
    val chapters: List<Chapter>,
    val toc: List<TocEntry>      // 章节目录，含层级
)

data class Chapter(
    val index: Int,
    val title: String,
    val paragraphs: List<String>  // 文本段落（pdf 用页码替代）
)

data class TocEntry(
    val title: String,
    val chapterIndex: Int,
    val level: Int
)
```

### 5. 格式解析实现

#### TxtParser
- 使用 `CharsetDetector`（ICU/自定义统计）检测 UTF-8、UTF-16LE/BE、GBK 编码。
- 按行读取全文，以空行或目录标记行识别章节边界，生成 `Chapter` 列表。
- 输出 `ParsedBook` 时段落合并为自然段。

#### EpubParser
- 使用 `java.util.zip.ZipFile` 解压解析 epub 容器。
- 从 `META-INF/container.xml` 定位 OPF 文件，读取 `metadata`（书名、作者、封面）。
- 读取 `manifest` 与 `spine`，按 spine 顺序解析各内容文档（XHTML），提取段落与图片。
- 解析 NCX `navMap` 或 EPUB3 `nav` 生成带层级的 `TocEntry`。
- XHTML 文本提取使用 `Jsoup` 解析器。

#### PdfParser
- 使用系统 `android.graphics.pdf.PdfRenderer`（API 21+，兼容最低版本）。
- 按页渲染 Bitmap，章节模型退化：每页视为一个 chapter，`paragraphs` 为空，渲染走专用页面路径。
- 阅读进度记录页码。

### 6. 阅读进度模型

```kotlin
data class ReadingProgress(
    @PrimaryKey val bookId: Long,
    val chapterIndex: Int,
    val paragraphIndex: Int,
    val pageIndex: Int,          // pdf 用
    val scrollOffset: Int,       // txt 用
    val updatedAt: Long
)
```

### 7. 主题管理

```kotlin
enum class ThemeMode { SYSTEM, LIGHT, DARK }

// 阅读背景色定义
val readingBackgrounds = listOf(
    LightBackground,  // 亮色：白色/米色
    DarkBackground    // 暗色：深灰/纯黑
)
```

## Data Models

### Book 表（Room 实体）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long PK auto | 主键 |
| title | String | 标题 |
| author | String? | 作者 |
| format | String | txt/epub/pdf |
| filePath | String | 私有存储中的文件路径 |
| coverPath | String? | 封面文件路径（epub） |
| fileSize | Long | 文件大小 |
| importedAt | Long | 导入时间戳 |

### ReadingProgress 表（Room 实体）

| 字段 | 类型 | 说明 |
|------|------|------|
| bookId | Long PK | 关联书籍 |
| chapterIndex | Int | 章节索引 |
| paragraphIndex | Int | 段落索引 |
| pageIndex | Int | 页码（pdf） |
| scrollOffset | Int | 滚动偏移 |
| updatedAt | Long | 更新时间 |

### 关系

```mermaid
erDiagram
    BOOK ||--o| READING_PROGRESS : has
    BOOK {
        long id PK
        string title
        string author
        string format
        string filePath
        string coverPath
        long importedAt
    }
    READING_PROGRESS {
        long bookId PK
        int chapterIndex
        int paragraphIndex
        int pageIndex
        int scrollOffset
        long updatedAt
    }
```

## Correctness Properties

1. **数据一致性**：删除书籍必须同时删除数据库记录、进度记录与物理文件，任一失败需回滚并提示。
2. **进度唯一性**：每本书至多一条进度记录，通过 `bookId` 主键约束保证。
3. **断点续读**：阅读器退出前必须持久化进度；恢复时必须从持久化位置继续。
4. **编码正确性**：txt 读取的编码必须与文件实际编码一致，乱码视为解析失败。
5. **资源释放**：书籍切换或阅读器销毁时必须关闭 `PdfRenderer` 与 epub `ZipFile` 句柄，防止文件句柄泄漏。
6. **主题持久化**：主题与字体偏好通过 `DataStore` 持久化，重启后保持。

## Error Handling

| 场景 | 处理策略 |
|------|----------|
| 导入不支持的格式 | 对话框提示"不支持的格式"，不写数据库 |
| 重复导入同名文件 | 提示重复，跳过复制 |
| txt 编码无法检测 | 回退 UTF-8 并记录警告 |
| epub 结构损坏 | 显示解析错误，放弃打开 |
| pdf 加密/损坏 | 显示错误提示，放弃打开 |
| 进度保存失败 | 下次打开提示进度可能丢失 |
| 文件读取出错 | Snackbar 提示读取失败 |

## Test Strategy

- **单元测试**：TxtParser 编码检测与章节切分、EpubParser 元数据与目录解析（用固定测试 fixture）。
- **数据库测试**：Room DAO 增删改查、进度 upsert 唯一性。
- **UI 测试**：书架列表渲染、主题切换（Compose 测试）。
- **集成验证**：在模拟器/真机导入三种格式样书，验证阅读、翻页、断点续读全流程。
- **构建验证**：`./gradlew assembleDebug` 产出 APK，`./gradlew test` 运行单元测试。

## References

^1: (Android 官方文档) - [PdfRenderer](https://developer.android.com/reference/android/graphics/pdf/PdfRenderer)
^2: (Android 官方文档) - [Room 持久化库](https://developer.android.com/training/data-storage/room)
^3: (Android 官方文档) - [Jetpack Compose 暗色模式](https://developer.android.com/develop/ui/compose/designsystems/dark-theme)
