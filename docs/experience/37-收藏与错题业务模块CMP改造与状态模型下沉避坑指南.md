# 37. 收藏与错题业务模块CMP改造与状态模型下沉避坑指南

> 本文档记录 `:feature:collection` 业务模块升级为 Compose Multiplatform (CMP) 架构过程中的源集目录标准化、状态契约模型下沉及跨平台元数据编译的实战避坑经验。

---

## 一、背景与问题

在 Nemo 跨平台迁移工程推进至阶段七时，需要将承载词汇收藏、语法收藏、错题本与复习清运等核心业务的 `:feature:collection` 模块升级为 Compose Multiplatform (CMP) 架构。本模块面临以下典型挑战：
1. **原生库清单文件缺失与源集平移陷阱**：该模块在单平台时期未显式配置 `src/main/AndroidManifest.xml`，依赖 AGP 默认生成，若按既定脚本机械执行文件迁移会导致 `git mv` 异常中断。
2. **收藏与错题 UI 状态模型（UiState）的多平台下沉解耦**：`FavoritesUiState` 与 `MistakesUiState` 作为收藏夹与错题大厅的核心 UI 状态承载器，需要解耦平台依赖，下沉至 `commonMain` 为后续多平台 UI 呈现提供统一业务契约。

---

## 二、避坑复盘对照表

| 坑是什么 | 怎么避 | 相关工具 / 文件 | 统一原则 |
| :--- | :--- | :--- | :--- |
| **1. 库模块缺失显式 Manifest 导致迁移中断**：盲目执行 `git mv .../AndroidManifest.xml` 在原本缺少显式清单文件的模块中报 `fatal: bad source` 错误。 | 先探测文件是否存在，若不存在则在标准位置新建最简合规清单文件，显式声明模块基础包结构。 | `feature/collection/src/androidMain/AndroidManifest.xml` | **清单文件标准化公理**：所有 KMP Android 目标模块均需具备明确且合规的 Manifest 基础，杜绝隐式缺失导致的构建隐患。 |
| **2. UI 状态契约跨平台下沉与包名漂移**：下沉 `FavoritesUiState` 与 `MistakesUiState` 时随意修改包名路径，破坏消费方依赖。 | 保持原有包名 `com.jian.nemo.feature.collection.*` 绝对恒定，确保 Android 侧 ViewModel、Screen 与测试用例零感复用。 | `FavoritesUiState.kt` / `MistakesUiState.kt` | **契约路径恒定原则**：跨平台状态契约下沉过程中，命名空间、模型字段及默认入参保持原子恒定，保障上层视图零感迁移。 |
| **3. 多平台工程 Hilt 编译器与调试工具配置混乱**：在 KMP 架构中误用非标准 configuration 引入 Hilt 或 Compose Tooling。 | 严格使用 `add("kspAndroid", libs.hilt.compiler)` 限定 Hilt 仅在 Android 目标运行，使用顶层 `add("debugImplementation", ...)` 隔离调试依赖。 | `feature/collection/build.gradle.kts` | **工具链平台边界清晰原则**：Android 专有代码生成与调试扩展必须严格绑定特定平台作用域，严禁侵入多平台公共编译链。 |

---

## 三、架构拓扑与沉淀成果

```mermaid
graph TD
    subgraph "feature:collection 跨平台架构模型"
        direction TB
        subgraph commonMain ["commonMain (跨平台业务状态契约)"]
            FState["FavoritesUiState (单词/语法/题目收藏状态)"]
            MState["MistakesUiState (单词/语法错题状态)"]
            PureDeps["纯 Kotlin 数据契约与标准库集合"]
        end

        subgraph androidMain ["androidMain (Android 交互视图与业务编排)"]
            Views["业务页面: FavoritesScreen, MistakesScreen, FavoriteWordsScreen 等"]
            ViewModels["Hilt ViewModel: FavoritesViewModel, MistakesViewModel 等"]
            Components["复用组件: WrongAnswerCard, WordListItem 等"]
        end

        androidMain -->|"消费纯粹业务契约"| commonMain
    end
```

---

## 四、验证基线

1. **跨平台元数据编译**：`:feature:collection:compileCommonMainKotlinMetadata` 与全项目 7 个跨平台模块联合元数据编译全部通过。
2. **单元测试与回归**：`:feature:collection:testDebugUnitTest --rerun-tasks`（87 个测试任务全绿）。
3. **整包 Release 构建**：`assembleRelease` 构建成功（612 个构建任务全绿，生成正式 Release APK）。
4. **真实设备运行验证**：Pixel 6 Pro 模拟器（`emulator-5554`）覆盖安装 Release APK，冷启动稳定，生词收藏列表与错题本流畅运行，2 张高清截图留存至 `docs/`。
