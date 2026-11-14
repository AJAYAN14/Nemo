# 39. 测试业务模块CMP改造与测验模型下沉避坑指南

> 本文档记录 `:feature:test` 业务模块升级为 Compose Multiplatform (CMP) 架构过程中的动画粒子库隔离、测验领域配置下沉及跨平台元数据编译的实战避坑经验。

---

## 一、背景与问题

在 Nemo 跨平台迁移工程推进至阶段九时，需要将承载模拟考试、测验流转、题目生成调度、答题交互与错题结算等复杂业务的 `:feature:test` 业务模块升级为 Compose Multiplatform (CMP) 架构。本模块面临以下典型挑战：
1. **动画与粒子引擎平台隔离**：模块中深度使用了 Konfetti 烟花粒子库（`konfetti.compose`）以及 Lottie 动画引擎（`lottie.compose`），这些库重度依赖 Android 原生绘制与 View 系统，若向上带入 `commonMain` 会直接导致多平台元数据构建崩溃。
2. **测试配置与交互状态模型的多平台下沉解耦**：`TestConfig`、`QuestionSource`、`TestContentType` 以及 `OptionStatus` 作为测验大厅、设置面板与答题卡片交互的核心模型，需要在解耦 Android 平台的同时，为上层 ViewModel 与视图消费方提供原子恒定的调用契约。

---

## 二、避坑复盘对照表

| 坑是什么 | 怎么避 | 相关工具 / 文件 | 统一原则 |
| :--- | :--- | :--- | :--- |
| **1. 原生动效与粒子库跨平台污染**：误将 Konfetti 或 Lottie 等 Android 专有动效库引入 `commonMain` 导致跨平台编译报错。 | 严格将 `libs.konfetti.compose` 与 `libs.lottie.compose` 隔离在 `androidMain` 源集，`commonMain` 仅引入 `compose.*` 跨平台核心图元与 `kotlinx.serialization`。 | `feature/test/build.gradle.kts` | **专用库平台下沉隔离公理**：尚未具备成熟多平台统一支持的复杂图形与粒子引擎，坚决封装于宿主源集，跨平台层保持轻量中立。 |
| **2. 测验配置下沉时包名错乱引发大面积断链**：抽离 `TestConfig`、`QuestionSource`、`OptionStatus` 等模型时改变了原有包名路径。 | 下沉至 `commonMain` 时严格保持原有完整包路径 `com.jian.nemo.feature.test.domain.model.*` 与 `presentation.model.*`，确保 Android 侧调用方零改动。 | `domain/model/*`, `OptionStatus.kt` | **契约路径恒定原则**：跨平台数据模型与枚举提取过程中，命名空间、模型字段及默认入参保持原子恒定，保障上层视图消费方零感迁移。 |
| **3. 测试作用域注解处理器未隔离导致构建冲突**：在测试源集引入 Hilt 测试扩展时，未同步限定 `kspAndroidTest`。 | 同时声明 `add("kspAndroid", libs.hilt.compiler)` 与 `add("kspAndroidTest", libs.hilt.compiler)`，确保单元测试与插桩测试均处于受控的 Android 作用域中。 | `feature/test/build.gradle.kts` | **工具链平台边界清晰原则**：Android 专有代码生成与测试扩展必须严格绑定特定平台作用域，严禁侵入多平台公共编译链。 |

---

## 三、架构拓扑与沉淀成果

```mermaid
graph TD
    subgraph "feature:test 跨平台架构模型"
        direction TB
        subgraph commonMain ["commonMain (跨平台测试配置与交互契约)"]
            Config["TestConfig (测验参数配置契约)"]
            Sources["QuestionSource & TestContentType (数据源与类型枚举)"]
            Status["OptionStatus (选项状态枚举)"]
            PureCompose["跨平台 Compose 图元与协程/序列化支持"]
        end

        subgraph androidMain ["androidMain (Android 视图与专属动画引擎)"]
            Screens["业务页面: TestScreen, TestDashboardScreen, TestSettingsScreen 等"]
            ViewModels["Hilt ViewModel: TestViewModel, TestDashboardViewModel 等"]
            LottieAnim["Lottie 动画引擎与 anim_ai_thinking.json"]
            KonfettiFx["Konfetti 烟花庆祝粒子系统"]
            Components["UI 扩展组件: ExplanationCard, AnimatedButton 等"]
        end

        androidMain -->|"消费纯粹业务契约"| commonMain
    end
```

---

## 四、验证基线

1. **跨平台元数据编译**：`:feature:test:compileCommonMainKotlinMetadata` 与全项目 9 个跨平台模块联合元数据编译全部通过。
2. **单元测试与回归**：`:feature:test:testDebugUnitTest --rerun-tasks`（87 个任务全绿）。
3. **整包 Release 构建**：`assembleRelease` 构建成功（614 个构建任务全绿，生成正式 Release APK）。
4. **真实设备运行验证**：Pixel 6 Pro 模拟器（`emulator-5554`）覆盖安装 Release APK，冷启动稳定，测试大厅卡片与交互入口流畅运行，高清截图留存至 `docs/screen_phase9_test_dashboard.png`。
