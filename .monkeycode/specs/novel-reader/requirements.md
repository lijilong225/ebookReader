# Requirements Document

## Introduction

小说阅读器是一款本地优先的安卓电子书阅读应用，使用 Kotlin 与 Jetpack Compose 构建。应用支持导入并阅读 txt、pdf、epub 三种格式的电子书，提供书架管理、断点续读、阅读偏好设置（字体大小、主题）等核心能力。所有数据均在设备本地存储，无需联网。

## Glossary

- **书籍（Book）**: 用户导入到应用中的电子书文件及其元数据记录。
- **书架（Bookshelf）**: 展示用户已导入书籍的列表界面。
- **阅读器（Reader）**: 用于渲染和阅读书籍内容的界面。
- **阅读进度（Reading Progress）**: 用户在某本书上的阅读位置记录。
- **章节（Chapter）**: 书籍内容的结构化分段。
- **格式（Format）**: 电子书的文件类型，包括 txt、pdf、epub。
- **主题（Theme）**: 应用的亮色/暗色/跟随系统外观方案。
- **分页（Pagination）**: 将书籍内容切分为适合屏幕显示的页。

## Requirements

### Requirement 1: 书籍导入

**User Story:** AS 读者，I want 从设备存储导入电子书文件，so that 我可以阅读自己的小说。

#### Acceptance Criteria

1. WHEN 用户在书架页面点击"导入"按钮，系统 SHALL 打开系统文件选择器并允许选择 txt、pdf、epub 文件。
2. WHEN 用户选择一个格式受支持的电子书文件，系统 SHALL 复制该文件到应用私有存储目录并创建书籍元数据记录。
3. IF 用户选择的文件格式不受支持，系统 SHALL 显示错误提示并拒绝导入。
4. WHEN 用户选择导入一个已存在于书架中的同名文件，系统 SHALL 提示用户并跳过重复导入。
5. WHEN 书籍导入成功，系统 SHALL 在书架页面展示该书籍并标记导入时间。

### Requirement 2: 书架管理

**User Story:** AS 读者，I want 浏览和管理书架上的书籍，so that 我可以快速找到并开始阅读。

#### Acceptance Criteria

1. WHEN 书架页面加载，系统 SHALL 按最近导入时间倒序展示所有已导入书籍的封面、标题和格式标识。
2. WHEN 用户点击书架上的某本书，系统 SHALL 跳转到阅读器页面并加载该书籍。
3. WHEN 用户在书籍详情菜单中执行"删除"，系统 SHALL 从应用私有存储中移除书籍文件、删除元数据并返回书架页面。
4. IF 删除书籍时该书籍存在未保存的阅读进度，系统 SHALL 一并删除该进度记录。
5. WHEN 用户长按书籍条目，系统 SHALL 显示包含"删除"和"详情"选项的上下文菜单。

### Requirement 3: 书籍阅读

**User Story:** AS 读者，I want 在阅读器中阅读书籍内容，so that 我可以获得舒适的阅读体验。

#### Acceptance Criteria

1. WHEN 用户打开一本书，系统 SHALL 从上次保存的阅读进度处继续渲染内容。
2. WHEN 用户滑动或点击翻页区域，系统 SHALL 向前或向后翻页。
3. WHEN 阅读器处于活动状态，系统 SHALL 每 5 秒或在用户离开阅读器时自动保存当前阅读位置。
4. IF 书籍没有历史进度记录，系统 SHALL 从书籍开头开始渲染。
5. WHEN 用户点击阅读器中央区域，系统 SHALL 显示或隐藏控制栏。
6. WHEN 用户切换书籍文件，系统 SHALL 释放前一本书籍占用的渲染资源。

### Requirement 4: txt 格式支持

**User Story:** AS 读者，I want 阅读 txt 格式的电子书，so that 我可以阅读常见的文本小说。

#### Acceptance Criteria

1. WHEN 系统打开 txt 文件，系统 SHALL 自动检测文件编码（支持 UTF-8、UTF-16、GBK）并以正确编码读取内容。
2. WHEN txt 内容超过屏幕单页容量，系统 SHALL 按自然段边界进行分页并支持翻页浏览。
3. WHEN txt 文件存在目录标记行，系统 SHALL 解析并生成章节导航目录。
4. IF txt 文件编码无法检测，系统 SHALL 以 UTF-8 编码读取并记录解析警告。

### Requirement 5: epub 格式支持

**User Story:** AS 读者，I want 阅读 epub 格式的电子书，so that 我可以阅读保留版式的数字出版物。

#### Acceptance Criteria

1. WHEN 系统打开 epub 文件，系统 SHALL 解析 OPF 元数据并读取书名、作者和封面。
2. WHEN 系统打开 epub 文件，系统 SHALL 解析 spine 文档顺序并按其顺序渲染各内容文档。
3. WHEN 系统打开 epub 文件，系统 SHALL 解析 NCX/TOC 导航结构并生成章节目录。
4. WHEN epub 内容文档内含有图片资源，系统 SHALL 在渲染时展示图片。
5. IF epub 文件结构损坏或缺失必需文件，系统 SHALL 显示解析错误提示并放弃打开。

### Requirement 6: pdf 格式支持

**User Story:** AS 读者，I want 阅读 pdf 格式的电子书，so that 我可以阅读排版固定的文档。

#### Acceptance Criteria

1. WHEN 系统打开 pdf 文件，系统 SHALL 使用系统 PdfRenderer 渲染页面。
2. WHEN 用户翻页，系统 SHALL 渲染对应的 pdf 页面并支持缩放到屏幕宽度。
3. WHEN 用户打开 pdf，系统 SHALL 以当前页作为阅读进度记录。
4. IF pdf 文件加密或损坏，系统 SHALL 显示错误提示并放弃打开。

### Requirement 7: 阅读进度保存

**User Story:** AS 读者，I want 阅读进度被自动保存，so that 我下次打开时可以从上次位置继续。

#### Acceptance Criteria

1. WHEN 用户退出阅读器，系统 SHALL 将当前阅读位置、章节和页面信息写入本地数据库。
2. WHEN 用户重新打开同一本书，系统 SHALL 恢复到上次保存的阅读位置。
3. WHEN 系统更新书籍阅读进度，系统 SHALL 保留每本书唯一的进度记录。
4. IF 进度保存失败，系统 SHALL 在下次打开时提示用户进度可能丢失。

### Requirement 8: 阅读偏好设置

**User Story:** AS 读者，I want 调整阅读显示偏好，so that 我可以按个人习惯阅读。

#### Acceptance Criteria

1. WHEN 用户在阅读器中调整字体大小，系统 SHALL 实时重新分页并刷新内容显示。
2. WHEN 用户在设置页面选择主题，系统 SHALL 应用亮色、暗色或跟随系统三种模式之一。
3. WHEN 系统切换主题，系统 SHALL 在切换后保持当前阅读位置不变。
4. WHEN 用户调整阅读背景颜色，系统 SHALL 将背景色与文字颜色应用于阅读器页面。
5. WHEN 用户修改阅读偏好，系统 SHALL 将偏好持久化到本地存储，并在重启应用后保持生效。

### Requirement 9: 暗色模式

**User Story:** AS 读者，I want 在暗色模式下阅读，so that 我在夜间阅读时不刺眼。

#### Acceptance Criteria

1. WHEN 系统处于暗色模式，系统 SHALL 使用深色背景与浅色文字渲染应用界面。
2. WHEN 系统处于暗色模式，系统 SHALL 保证书架、阅读器和设置界面的对比度满足可读性要求。
3. WHEN 用户选择"跟随系统"，系统 SHALL 根据系统外观设置自动切换亮色或暗色模式。

### Requirement 10: 本地数据存储

**User Story:** AS 读者，I want 应用数据保存在设备本地，so that 我可以离线使用且数据不依赖网络。

#### Acceptance Criteria

1. WHEN 系统创建书籍记录，系统 SHALL 将书籍元数据持久化到本地 Room 数据库。
2. WHEN 系统保存阅读进度，系统 SHALL 将进度数据持久化到本地 Room 数据库。
3. WHEN 系统导入书籍文件，系统 SHALL 将文件复制到应用私有外部存储目录。
4. WHEN 应用被系统终止后重启，系统 SHALL 从本地数据库恢复书架、书籍元数据和阅读进度。
5. WHEN 用户删除书籍，系统 SHALL 同步删除数据库记录与应用私有存储中的文件。
