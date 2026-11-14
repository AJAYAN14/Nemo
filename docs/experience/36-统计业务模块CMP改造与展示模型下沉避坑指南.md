# 36. 统计业务模块CMP改造与展示模型下沉避坑指南

> 本文档记录 `:feature:statistics` 业务模块升级为 Compose Multiplatform (CMP) 架构过程中的外部图表库隔离、展示模型下沉与跨平台源集依赖拓扑治理的实战避坑经验。

---

## 一、背景与问题

在 Nemo 跨平台迁移工程推进至阶段六时，需要将包含大量统计看板、年度热力图、学习日历与遗忘曲线图表的 `:feature:statistics` 业务模块升级为 Compose Multiplatform (CMP) 架构。本模块面临以下典型挑战：
1. **外部第三方专用图表库的平台隔离**：模块中深度使用了 Vico 图表库（`com.patrykandpatrick.vico:compose` 等），该库目前主要运行于 Android 平台，若直接将其放入 `commonMain` 会导致非 Android 目标构建断层。
2. **统计展示模型的领域层与呈现层解耦**：`StatisticDisplayItem` 作为今日学习、历史统计与等级分析列表中高频流转的数据载体，需要在保持上游 `:core:domain` 模型纯粹的同时，为多平台 UI 提供平台中立的显示模型。

---

## 二、避坑复盘对照表

| 坑是什么 | 怎么避 | 相关工具 / 文件 | 统一原则 |
| :--- | :--- | :--- | :--- |
| **1. 第三方专属图表库跨平台污染**：将依赖 Android 绘图引擎的图表库引入 `commonMain` 导致跨平台元数据编译失败。 | 将 Vico 图表库（`com.patrykandpatrick.vico:*`）严格收敛于 `androidMain` 源集，`commonMain` 仅承载通用数据模型与跨平台 Compose 基础组件。 | `feature/statistics/build.gradle.kts` | **专用库平台下沉隔离公理**：尚未具备官方多平台成熟支持的复杂 UI 渲染库，一律封装在宿主平台源集（`androidMain`），严禁向上污染跨平台公共契约。 |
| **2. 展示模型跨源集共享与包名漂移**：下沉数据模型时随意变更包名路径，导致下游 ViewModel 与 Screen 出现大量 Import 报错。 | 下沉至 `commonMain` 时严格保持原有包名 `com.jian.nemo.feature.statistics.model`，保持字段、构造入参与默认值 100% 不变。 | `StatisticDisplayItem.kt` | **契约路径恒定原则**：跨平台数据模型提取过程中，命名空间与方法签名保持原子恒定，保障上层视图消费方零感迁移。 |
| **3. 业务模块依赖拓扑向上层级错乱**：在业务模块中误将下游依赖当作上游暴露。 | `feature/statistics` 的 `commonMain` 仅引入底层核心（`:core:domain`, `:core:designsystem`, `:core:ui`），`androidMain` 引入 `:core:data` 与 `:core:backdrop`，保持清晰单向拓扑。 | `feature/statistics/build.gradle.kts` | **单向依赖清洁度公理**：Feature 模块遵循严格的分层单向依赖原则，业务间保持独立隔离，仅消费公共基础设施。 |

---

## 三、架构拓扑与沉淀成果

```mermaid
graph TD
    subgraph "feature:statistics 跨平台架构模型"
        direction TB
        subgraph commonMain ["commonMain (跨平台数据契约)"]
            Model["纯数据模型: StatisticDisplayItem, StatisticSource"]
            PureCompose["跨平台 Compose 图元与协程基础支持"]
        end

        subgraph androidMain ["androidMain (Android 图表与业务看板)"]
            Charts["Vico 图表引擎: 遗忘曲线绘制与坐标轴渲染"]
            Screens["业务页面: StatisticsScreen, ActivityHeatmapScreen, LearningCalendarScreen"]
            ViewModels["Hilt ViewModel: StatisticsViewModel, LearningCalendarViewModel"]
        end

        androidMain -->|"单向复用"| commonMain
    end
```

---

## 四、验证基线

1. **跨平台元数据编译**：`:feature:statistics:compileCommonMainKotlinMetadata` 与全核心模块联合元数据编译全部通过。
2. **单元测试与回归**：`:feature:statistics:testDebugUnitTest --rerun-tasks` 全部通过。
3. **整包 Release 构建**：`assembleRelease` 构建成功（生成正式 Release APK）。
4. **真实设备运行验证**：Pixel 6 Pro 模拟器（`emulator-5554`）覆盖安装 Release APK，冷启动稳定，统计大厅与年度热力图多视角切换正常，2 张截图留存。
