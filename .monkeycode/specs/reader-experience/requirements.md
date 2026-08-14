# Requirements Document

## Introduction

本需求为小说阅读器新增阅读体验增强功能，包含三部分：多套预置阅读背景与自定义背景色、预设式翻页触摸区域布局、底部常驻阅读进度条（百分比 + 页码数）。所有偏好均持久化到本地，跨会话保持。

## Glossary

- **阅读背景（Reading Background）**: 阅读器内容区域的背景色与配套文字色组合方案。
- **背景方案（Background Scheme）**: 预置或自定义的背景与文字颜色对。
- **翻页触摸布局（Tap Layout）**: 阅读器屏幕触摸区域划分模式，决定点击翻页与唤出控制栏的响应区域。
- **阅读进度（Reading Progress）**: 当前阅读位置相对整本书的完成比例。
- **进度条（Progress Bar）**: 阅读器底部常驻显示完成度的可视组件。

## Requirements

### Requirement 1: 预置阅读背景方案

**User Story:** AS 读者，I want 在多套阅读背景间切换，so that 我可以按环境选择舒适的配色。

#### Acceptance Criteria

1. WHEN 用户进入阅读器，系统 SHALL 展示当前生效的阅读背景方案。
2. WHEN 用户在控制栏中选择背景方案，系统 SHALL 在至少五套预置方案（米黄、护眼绿、纯白、夜间黑、墨蓝）间切换。
3. WHEN 背景方案切换成功，系统 SHALL 立即将新背景色与配套文字色应用于阅读器内容区域。
4. WHEN 用户切换背景方案，系统 SHALL 保持当前章节与段落位置不变。
5. WHEN 用户修改背景方案，系统 SHALL 将该选择持久化到本地存储，并在下次打开阅读器时恢复。

### Requirement 2: 自定义阅读背景色

**User Story:** AS 读者，I want 自定义任意阅读背景色，so that 我可以获得符合个人偏好的阅读配色。

#### Acceptance Criteria

1. WHEN 用户选择"自定义背景色"，系统 SHALL 提供颜色选取入口。
2. WHEN 用户选定一个背景色，系统 SHALL 根据背景亮度自动计算对比度达标的文字色（深底浅字、浅底深字）。
3. WHEN 自定义背景色应用后，系统 SHALL 与预置方案一样立即刷新阅读器内容区域并保持阅读位置。
4. WHEN 用户保存自定义背景色，系统 SHALL 将其持久化，并在后续会话中作为可选方案使用。

### Requirement 3: 翻页触摸区域布局

**User Story:** AS 读者，I want 选择翻页触摸区域布局，so that 我可以按习惯点击屏幕翻页或唤出菜单。

#### Acceptance Criteria

1. WHEN 用户在控制栏中选择触摸布局，系统 SHALL 提供至少三种预设布局：三分区（左/中/右）、四分区（左/中左/中右/右）、仅左右（整屏点击翻页）。
2. WHEN 用户选择一种布局，系统 SHALL 立即按该布局重新映射屏幕触摸区域行为。
3. WHEN 用户点击翻页区域，系统 SHALL 执行向前或向后翻页。
4. WHEN 用户点击菜单区域，系统 SHALL 显示或隐藏控制栏。
5. WHEN 用户修改触摸布局，系统 SHALL 持久化该偏好，并在后续阅读会话中应用。

### Requirement 4: 底部常驻阅读进度条

**User Story:** AS 读者，I want 在阅读时看到当前进度，so that 我可以了解阅读完成情况。

#### Acceptance Criteria

1. WHEN 阅读器内容加载完成，系统 SHALL 在阅读器底部常驻显示一条进度条。
2. WHEN 进度条可见，系统 SHALL 同时显示完成百分比与页码数。
3. WHEN 用户翻页或滚动，系统 SHALL 实时更新进度百分比与页码数。
4. WHEN 用户阅读 txt/epub 书籍，系统 SHALL 按当前章节内位置与总内容量计算百分比，并显示"第 X 章 / 共 Y 章"。
5. WHEN 用户阅读 pdf 书籍，系统 SHALL 按当前页与总页数计算百分比，并显示"第 X / 总 Y 页"。
6. WHEN 控制栏显示时，系统 SHALL 保证进度条仍可见且不被遮挡。

### Requirement 5: 偏好持久化

**User Story:** AS 读者，I want 阅读外观偏好被记住，so that 我无需每次重新设置。

#### Acceptance Criteria

1. WHEN 用户修改背景方案、自定义背景色或触摸布局，系统 SHALL 将偏好写入本地 DataStore。
2. WHEN 应用重启后打开阅读器，系统 SHALL 恢复最近一次保存的背景、文字色与触摸布局。
3. IF 本地读取偏好失败，系统 SHALL 回退到默认方案（米黄背景、三分区布局）并正常渲染。
