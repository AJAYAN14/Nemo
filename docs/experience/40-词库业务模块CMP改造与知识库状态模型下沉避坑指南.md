# 40. 词库业务模块CMP改造与知识库状态模型下沉避坑指南

> 本文档记录 `:feature:library` 业务模块升级为 Compose Multiplatform (CMP) 架构过程中的清单文件规范化、词库状态契约模型下沉及跨平台元数据编译的实战避坑经验。

---

## 一、背景与问题

在 Nemo 跨平台迁移工程推进至阶段十时，需要将承载 JLPT 各等级单词与语法大厅、分类词库、常用表达手册以及本地全局词典检索的 `:feature:library` 业务模块升级为 Compose Multiplatform (CMP) 架构。本模块面临以下典型挑战：
1. **隐式 AndroidManifest 缺失陷阱**：该模块在单平台时期依赖 AGP 自动生成清单，未配置显式 `src/main/AndroidManifest.xml`。若盲目执行目录平移会导致 `git mv` 异常中断。
2. **列表分级聚合与过滤状态（UiState）的多平台下沉解耦**：`WordListUiState`、`GrammarListUiState` 与 `StudyFilter` 作为词库与语法分组展示的核心状态载体，依赖上游 `:core:domain` 的纯实体 `Word` 与 `GrammarPreloadItem`。需要在解耦平台的同时，为上层 ViewModel 与视图消费方提供原子恒定的调用契约。

---

## 二、避坑复盘对照表

| 坑是什么 | 怎么避 | 相关工具 / 文件 | 统一原则 |
| :--- | :--- | :--- | :--- |
| **1. 库模块缺失显式 Manifest 导致平移中断**：盲目执行 `git mv .../AndroidManifest.xml` 在原本缺少显式清单文件的模块中报 `fatal: bad source` 错误。 | 先探测文件是否存在，若不存在则在标准位置新建最简合规清单文件，显式声明模块基础包结构。 | `feature/library/src/androidMain/AndroidManifest.xml` | **清单文件标准化公理**：所有 KMP Android 目标模块均需具备明确且合规的 Manifest 基础，杜绝隐式缺失导致的构建隐患。 |
| **2. 状态契约模型跨平台下沉与包名漂移**：下沉 `WordListUiState`、`GrammarListUiState` 与 `StudyFilter` 时随意修改包名路径，破坏消费方依赖。 | 保持原有包名 `com.jian.nemo.feature.library.presentation.list` 绝对恒定，确保 Android 侧 ViewModel、Screen 与单元测试用例零感复用。 | `WordListUiState.kt` / `GrammarListUiState.kt` | **契约路径恒定原则**：跨平台状态契约下沉过程中，命名空间、模型字段及默认入参保持原子恒定，保障上层视图消费方零感迁移。 |
| **3. 多平台工程 Hilt 编译器与调试工具配置混乱**：在 KMP 架构中误用非标准 configuration 引入 Hilt 或 Compose Tooling。 | 严格使用 `add("kspAndroid", libs.hilt.compiler)` 限定 Hilt 仅在 Android 目标运行，使用顶层 `add("debugImplementation", ...)` 隔离调试依赖。 | `feature/library/build.gradle.kts` | **工具链平台边界清晰原则**：Android 专有代码生成与调试扩展必须严格绑定特定平台作用域，严禁侵入多平台公共编译链。 |

---

## 三、架构拓扑与沉淀成果

```mermaid
graph TD
    subgraph "feature:library 跨平台架构模型"
        direction TB
        subgraph commonMain ["commonMain (跨平台词库状态契约)"]
            WState["WordListUiState (单词列表状态与分级映射)"]
            GState["GrammarListUiState (语法列表状态与分级映射)"]
            Filter["StudyFilter (全部/已学/未学过滤枚举)"]
            PureCompose["跨平台 Compose 图元与协程基础支持"]
        end

        subgraph androidMain ["androidMain (Android 交互视图与业务编排)"]
            Screens["业务页面: WordListScreen, GrammarListScreen, CategoryWordsScreen 等"]
            ViewModels["Hilt ViewModel: WordListViewModel, GrammarListViewModel 等"]
            Details["详情页面: WordDetailScreen, GrammarDetailScreen"]
            Components["复用组件: LibraryListComponents"]
        end

        androidMain -->|"消费纯粹业务契约"| commonMain
    end
```

---

## 四、验证基线

1. **跨平台元数据编译**：`:feature:library:compileCommonMainKotlinMetadata` 与全项目 10 个跨平台模块联合元数据编译全部通过。
2. **单元测试与回归**：`:feature:library:testDebugUnitTest --rerun-tasks`（91 个任务全绿）。
3. **整包 Release 构建**：`assembleRelease` 构建成功（615 个构建任务全绿，生成正式 Release APK）。
4. **真实设备运行验证**：Pixel 6 Pro 模拟器（`emulator-5554`）覆盖安装 Release APK，冷启动稳定，词库大厅卡片与交互入口流畅运行，2 张高清截图留存至 `docs/`。
