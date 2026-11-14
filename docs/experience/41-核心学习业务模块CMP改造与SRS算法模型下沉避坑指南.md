# 核心学习业务模块 CMP 改造与 SRS 算法模型下沉避坑指南

> 本文档总结 Nemo 核心学习业务模块（`:feature:learning`）在向 Compose Multiplatform (CMP) 与 Kotlin Multiplatform (KMP) 架构迁移时沉淀的技术经验与避坑复盘。

---

## 经验四列对照表

| 坑是什么 (Pitfall) | 怎么避 (Avoidance Strategy) | 相关工具 / 文件 | 统一原则 (Guiding Axiom) |
| :--- | :--- | :--- | :--- |
| **1. 算法下沉时强依赖 Java/Android 专有注解导致跨平台编译报错**：下沉纯 SRS 算法（`SrsIntervalPreview`）时，原代码引入了 `javax.inject.Inject`，在 `commonMain` 编译元数据时产生无法解析符号报错。 | **引入中立依赖注入别名抽象**：在 `:core:common` 模块统一封装 `com.jian.nemo.core.common.di.Inject` 跨平台类型别名（在 JVM/Android 端映射为 `javax.inject.Inject`），下沉模块统一引入中立别名，兼顾 Android Hilt 自动注入与跨平台编译中立性。 | `SrsIntervalPreview.kt`<br>`:core:common` | **跨平台依赖注入中立性公理**：公共源集不得直接依赖 JSR-330 或特定容器框架，必须通过工程级类型别名进行平滑映射。 |
| **2. Android 强绑定多媒体与动效引擎污染公共源集**：学习模块重度依赖 Konfetti 烟花粒子库、Lottie 动画引擎、Android 原生 TTS 语音引擎与 Coil SVG 渲染器，若草率下沉将导致 iOS 目标无法构建。 | **平台专用实现严格限定于 androidMain**：`commonMain` 仅定义平台中立的数据契约（`LearningModels.kt`）与纯算法（`SrsIntervalPreview.kt`），涉及 Canvas 动效、系统音频服务与硬件振动的逻辑坚决隔离在 `androidMain`。 | `build.gradle.kts`<br>`TtsManager.kt`<br>`LearningScreen.kt` | **重型多媒体与动效平台隔离公理**：未提供成熟跨平台多端统一绑定的音视频与物理粒子系统，坚决收敛于宿主平台源集，杜绝侵入通用层。 |
| **3. 数据模型下沉过程中的包路径漂移风险**：若因下沉改变了 `LearningModels.kt`（含 `LearningItem`、`CardBadge` 等）的原有包路径，将引发 `androidMain` 几十个 Presentation 和 Delegate 组件的引用断裂。 | **保持完全同名包名原子下沉**：在 `commonMain` 中创建与原路径完全一致的 `com.jian.nemo.feature.learning.presentation` 包，直接原位承接数据模型，实现下游平滑零感知。 | `LearningModels.kt`<br>`androidMain/presentation` | **公共模型包名路径原子恒定公理**：下沉至 commonMain 的状态与契约模型必须维持原有全限定包名，杜绝重命名引发的级联变更。 |
| **4. 测试套件跨平台平移路径缺失与配置断层**：原有测试代码位于 `src/test/java`，若直接平移至 `src/androidUnitTest/kotlin`，可能因配置未识别而丢失 91 个测试用例的覆盖。 | **规范化平移测试目录与双重运行保障**：标准平移至 `src/androidUnitTest/kotlin`，并执行 `./gradlew.bat testDebugUnitTest --rerun-tasks` 验证 91 个任务全绿无遗漏。 | `src/androidUnitTest/kotlin`<br>`gradlew testDebugUnitTest` | **测试基线零退化原则**：架构迁移必须确保既有测试用例在目标源集 100% 映射执行，且全部任务绿灯通过。 |

---

## 落地成果与架构验证
1. **纯净数据契约**：`LearningItem`（包含 `WordItem`、`GrammarItem`）与 `CardBadge` 纯 Kotlin 化下沉至 `commonMain`，只依赖 `:core:domain` 的平台中立实体。
2. **算法跨平台共享**：`SrsIntervalPreview` 纯算法迁移至 `commonMain`，通过中立 DI 别名自适应双端。
3. **构建与测试全绿**：元数据编译 `compileCommonMainKotlinMetadata`、无缓存单测（91个任务全通过）、正式 Release 构建 `assembleRelease` 均一次性闭环。
