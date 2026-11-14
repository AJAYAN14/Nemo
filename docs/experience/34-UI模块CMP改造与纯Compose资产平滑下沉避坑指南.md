# 34. UI模块CMP改造与纯Compose资产平滑下沉避坑指南

> 本文档记录 `:core:ui` 模块升级为 Compose Multiplatform (CMP) 过程中的架构依赖拓扑、纯 Compose 视觉与导航资产平滑下沉、跨平台 Volatile 注解规范与动画作用域解耦的实战避坑经验。

---

## 一、背景与问题

在推进 Nemo 跨平台迁移工程阶段四中，需要将核心 UI 呈现与视觉交互模块 `:core:ui` 升级为 Compose Multiplatform (CMP) 模块，并下沉纯 Compose 视觉与导航路由资产至 `src/commonMain/kotlin`。在迁移实施过程中，遇到了以下几类核心挑战：
1. **跨平台 Volatile 注解断层**：原有 `DetailContextHolder.kt` 依靠 JVM 原生隐式引入的 `@Volatile`，在 KMP `commonMain` 编译时报 `Unresolved reference 'Volatile'`。
2. **转场可见性 CompositionLocal 跨源集断层**：`SubScreenTransitionModifier.kt` 需要消费 `LocalNavAnimatedVisibilityScope`，而原声明位于带有 Android 平台实验性特性的 `SharedTransitionContext.kt` 中，若直接下沉会导致引用断层。
3. **Android 平台 Material3 Expressive 特有 API 解析**：在 CMP 环境下，`androidMain` 编译 Android 目标时，部分组件（如 `NemoChasingDotsLoader.kt`）依赖 Google 原生 `androidx.compose.material3:1.4.0-alpha08` 的 `ExperimentalMaterial3ExpressiveApi` 与 `LoadingIndicator`，若在 `androidMain` 漏加 `libs.androidx.compose.material3` 会导致 Android 目标编译失败。

---

## 二、避坑复盘对照表

| 坑是什么 | 怎么避 | 相关工具 / 文件 | 统一原则 |
| :--- | :--- | :--- | :--- |
| **1. 跨平台并发注解平台绑定**：KMP `commonMain` 中使用 JVM 隐式 `@Volatile` 导致非 JVM 编译及元数据编译解析失败。 | 严格显式引入 Kotlin 跨平台标准并发注解 `import kotlin.concurrent.Volatile`，确保在 Android、iOS 及元数据源集下一致解析。 | `DetailContextHolder.kt`, Kotlin Multiplatform 标准库 | **跨平台并发中立公理**：在 KMP 公共源集中，凡并发与内存屏障注解一律采用 `kotlin.concurrent.*` 标准库，严禁使用 JVM/Java 专有修饰符。 |
| **2. 转场作用域 CompositionLocal 循环/越级依赖**：`commonMain` 组件引用了位于 `androidMain` 的 CompositionLocal，导致跨源集越级编译失败。 | 将纯 Compose 的 CompositionLocal（`LocalNavAnimatedVisibilityScope`）上浮定义在 `commonMain`（与 `SubScreenTransitionModifier` 同包），`androidMain` 中同包名文件直接复用，彻底解除越级依赖。 | `SubScreenTransitionModifier.kt`, `SharedTransitionContext.kt`, `compose.animation` | **低层抽象向上提供原则**：依赖关系只能由 `platformMain` 指向 `commonMain`，共享上下文与 CompositionLocal 必须收敛在公共源集，平台实现单向消费。 |
| **3. CMP 模块与宿主平台特有 Compose 依赖缺漏**：在 CMP `commonMain` 配置 `compose.material3` 后，`androidMain` 若未显式补充平台特有 M3 依赖，会导致依赖更高版本 Expressive API 的 Android 专有组件编译报错。 | 在 `core/ui/build.gradle.kts` 的 `androidMain` 依赖块中显式保留 `implementation(libs.androidx.compose.material3)`，与顶层 BOM 协同，为 Android 目标注入完整的 1.4.0-alpha08 高级特性支持。 | `core/ui/build.gradle.kts`, `NemoChasingDotsLoader.kt` | **宿主能力精准供给公理**：CMP 模块下沉不代表抹除平台优势，宿主特有的前沿扩展能力应在 `androidMain` 显式供给，与跨平台核心平滑并存。 |
| **4. 纯 Compose 视觉与路由资产平滑下沉**：下沉过多依赖平台能力的组件会导致大量工作阻断。 | 首批精准筛选出 10 个 100% 纯 Compose、纯 Kotlin 的路由协议、形状桥接与无平台依赖修饰符下沉，Shader、Blur、SoundPool 等高平台粘性组件稳健隔离在 `androidMain`。 | `NavDestination.kt`, `LocalSettingIconStyle.kt`, `JlptTag.kt`, `Squircle.kt`, `TiltModifier.kt` | **渐进式分层下沉公理**：优先下沉稳定无副作用的协议契约与纯 Compose 绘制逻辑，平台强依赖组件稳固封包，确保全流程无缝编译与零功能退化。 |

---

## 三、架构拓扑与沉淀成果

```mermaid
graph TD
    subgraph "core:ui 跨平台架构模型"
        direction TB
        subgraph commonMain ["commonMain (跨平台纯 Compose 核心)"]
            Nav["路由契约: NavDestination, DetailContextHolder"]
            Style["设置风格: LocalSettingIconStyle"]
            Models["视觉模型: DiscoveryBarModels"]
            PureUI["纯 Compose 绘制: JlptTag, Squircle, SlidingDotIndicator"]
            Modifiers["跨平台手势与动画: TiltModifier, ListItemAnimation, SubScreenTransitionModifier"]
            LocalScope["公共转场作用域: LocalNavAnimatedVisibilityScope"]
        end

        subgraph androidMain ["androidMain (Android 平台专有扩展)"]
            SharedTx["共享元素转场: SharedTransitionContext.kt (复用 LocalScope)"]
            Expressive["M3 Expressive: NemoChasingDotsLoader.kt"]
            NativeUI["底层着色器/模糊/图片: GlasenseMaterialShader, Haze, Coil"]
        end

        androidMain -->|"单向依赖复用"| commonMain
    end
```

---

## 四、验证基线

1. **跨平台元数据编译**：`:core:ui:compileCommonMainKotlinMetadata` 与核心模块联合元数据编译全部通过。
2. **单元测试与回归**：`:core:ui:testDebugUnitTest --rerun-tasks` 61 个任务全量通过。
3. **整包 Release 构建**：`assembleRelease` 构建成功（R8/Lint/签名全部零警告阻断通过）。
4. **真实设备运行验证**：Pixel 6 Pro 模拟器（`emulator-5554`）覆盖安装 Release APK，冷启动稳定，多视角切换无崩溃无视觉退化。
