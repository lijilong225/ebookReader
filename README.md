# 小说阅读器 (Novel Reader)

一款本地优先的安卓电子书阅读应用，使用 **Kotlin + Jetpack Compose** 构建，最低支持 **Android 6.0 (API 23)**。

## 功能特性

- **三种格式支持**：txt、pdf、epub
  - txt：自动检测编码（UTF-8 / UTF-16 / GBK），按章节标题切分，生成目录导航
  - epub：解析 OPF 元数据、spine 内容顺序与封面，生成章节目录
  - pdf：基于系统 PdfRenderer 按页渲染，支持翻页与缩放
- **书架管理**：导入 / 删除书籍，按导入时间排序
- **断点续读**：阅读进度自动保存，重新打开从上次位置继续
- **阅读偏好**：字体大小、行距调整，亮色 / 暗色 / 跟随系统三种主题
- **本地存储**：Room 数据库 + 应用私有存储，完全离线可用

## 技术栈

| 组件 | 说明 |
|------|------|
| Kotlin 1.9.22 + Jetpack Compose (BOM 2024.02.01) | UI 与状态管理 |
| Material 3 | 组件库 |
| Room 2.6.1 | 本地数据库 |
| DataStore | 偏好持久化 |
| Navigation Compose | 页面导航 |
| Jsoup 1.17.2 | epub XHTML 解析 |
| PdfRenderer | PDF 渲染 |

## 项目结构

```
app/src/main/java/com/novelreader/
├── MainActivity.kt           # 入口 Activity
├── NovelReaderApplication.kt # Application
├── data/                     # 数据层
│   ├── Book.kt               # 书籍实体
│   ├── ReadingProgress.kt    # 进度实体
│   ├── BookDao.kt / ProgressDao.kt
│   ├── AppDatabase.kt        # Room 数据库
│   ├── BookRepository.kt     # 书籍仓库
│   ├── ProgressRepository.kt # 进度仓库
│   ├── PreferencesRepository.kt # DataStore 偏好
│   └── FileStore.kt          # 文件管理
├── parser/                   # 格式解析层
│   ├── ParsedBook.kt         # 统一解析模型
│   ├── TxtParser.kt          # txt 解析（编码检测 + 章节切分）
│   ├── EpubParser.kt         # epub 解析
│   ├── PdfParser.kt          # PDF 页数/渲染
│   └── ParserRegistry.kt     # 解析器注册
└── ui/                       # UI 层
    ├── theme/                # 主题（亮/暗/跟随系统）
    ├── bookshelf/            # 书架页面
    ├── reader/               # 阅读器页面
    └── settings/             # 设置页面
```

## 构建

```bash
# 前置：JDK 17、Android SDK（compileSdk 34）
export ANDROID_HOME=/path/to/android-sdk

# 构建 debug APK
./gradlew assembleDebug
# 产物: app/build/outputs/apk/debug/app-debug.apk

# 运行单元测试
./gradlew testDebugUnitTest
```

## 使用说明

1. 安装 APK 后打开应用，进入书架页面
2. 点击右下角 **+** 按钮选择 txt / pdf / epub 文件导入
3. 点击书籍封面进入阅读器
4. 点击正文切换控制栏（返回、上下章、字号、行距、亮暗、保存进度）
5. 长按书架上的书籍可删除

## 测试

单元测试覆盖 txt 编码检测、章节切分、epub 元数据与内容解析，共 14 个用例。

## 规格文档

需求与技术设计文档位于 `.monkeycode/specs/novel-reader/`：
- `requirements.md` - EARS 规范需求文档
- `design.md` - 架构与技术设计
