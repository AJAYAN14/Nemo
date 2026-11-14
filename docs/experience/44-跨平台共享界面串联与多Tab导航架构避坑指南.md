# 44-跨平台共享界面串联与多Tab导航架构避坑指南

> **模块归属**：`:shared` / 跨平台共享 UI / 多 Tab 导航架构  
> **更新时间**：2026-11-14  
> **核心任务**：串联学习、词库、统计与设置四大跨平台共享界面，搭建中立导航架构与 G2 连续平滑曲率视觉基座

---

## 一、技术复盘与避坑对照

| 坑是什么 (Pitfall) | 怎么避 (Workaround / Solution) | 相关工具 / 文件 | 统一原则 (Principle) |
| :--- | :--- | :--- | :--- |
| **Android 强依赖泄露进公共源集**<br>若在 `commonMain` 中直接调用 Android 特有的 Context、Hilt `hiltViewModel()` 或 Activity 栈，会导致 iOS 编译阶段直接发生符号未定义中断。 | **状态与展示解耦分层**：在共享视图层直接消费已下沉的纯 Kotlin 数据模型与状态契约（如 `SharedNavigationTab`, `NemoShapes`），将平台专属依赖隔离在宿主壳工程中。 | `SharedRootView.kt`, `SharedNavigationTab.kt` | **平台强依赖纯净隔离公理**：公共源集仅承载跨平台通用 Compose 图元与中立领域模型，严禁平台专属 API 逆向污染。 |
| **底部导航栏安全区重合与手势条遮挡**<br>在 iOS 设备上底部存在 Home Indicator 手势横条，若底部导航栏写死死固定高度未配合 Scaffold 或 WindowInsets 处理，会导致文字被遮挡。 | **Scaffold 弹性内边距承载**：在 `SharedRootView` 中统一通过 `Scaffold(bottomBar = { SharedBottomBar(...) })` 托管，并在内容区承接 `innerPadding` 动态内缩。 | `SharedRootView.kt`, `SharedBottomBar.kt` | **系统安全区协同公理**：底部栏布局必须与系统手势区实现声明式避让，保障全屏沉浸与手势操作互不干扰。 |
| **深浅色双模式背景色阶割裂**<br>若各个 Tab 内容各自手写背景色或保留局部硬编码色值，会导致在切换系统深浅色时出现色块拼合或对比度失衡。 | **统一绑定 DesignSystem 语义槽位**：容器背景严格使用 `MaterialTheme.colorScheme.surface`，文字严格绑定 `onSurface` 与 `onSurfaceVariant`，纯正支持 OLED 纯黑与明度梯阶。 | `SharedLearningTab.kt`, `Theme.kt` | **设计系统单一真实源公理**：全应用视图严格继承统一调色板与语义槽位，严禁自发衍生私有色值。 |
| **多 Tab 切换内存激增与状态重置**<br>若多 Tab 切换时每次粗暴销毁重构包含大列表的视图，容易引发内存抖动和首帧顿挫。 | **枚举状态机控制轻量渲染**：使用单源 `mutableStateOf(SharedNavigationTab)` 驱动轻量分发，结合 `verticalScroll` 与 G2 连续曲率优化，保障流体级滑动帧率。 | `SharedRootView.kt` | **轻量状态驱动流体渲染原则**：主导航状态收敛在最小不可变集合，配合连续平滑几何算法提供极致响应手感。 |

---

## 二、跨平台共享视图架构

```
SharedAppEntry
 └── NemoTheme (DesignSystem 主题容器)
      └── SharedRootView (Scaffold 主干)
           ├── SharedLearningTab (今日待学、复习指标、FSRS 周期、专项工具)
           ├── SharedLibraryTab (JLPT N5~N1 分级词库卡片与知识大厅)
           ├── SharedStatisticsTab (连续打卡、总复习量、记忆保持率、活跃度)
           ├── SharedSettingsTab (云端同步状态、深浅主题、记忆引擎、版本信息)
           └── SharedBottomBar (G2 连续曲率高质感底部栏)
```
