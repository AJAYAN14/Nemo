# 35. 业务Feature模块CMP改造与业务缓存算法下沉避坑指南

> 本文档记录首个业务模块 `:feature:settings` 升级为 Compose Multiplatform (CMP) 架构过程中的 Hilt 编译器精准注入、纯算法与协程双重锁内存缓存下沉、平台内存裁剪事件中立解耦的实战避坑经验。

---

## 一、背景与问题

在 Nemo 跨平台迁移工程推进至阶段五时，我们从底层核心库（`:core:common`, `:core:domain`, `:core:data`, `:core:designsystem`, `:core:ui`）正式迈入业务功能模块（`:feature:settings`）。业务模块相比于基础库，具备更复杂的框架依赖：
1. **Dagger Hilt 与 KSP 在 KMP 中的精准注入**：业务模块大量使用 `@HiltViewModel` 与依赖注入，在升级为 KMP 架构后，若直接配置 top-level `ksp(...)` 会导致非 Android 目标（如 iOS targets）因缺少 Android 运行时符号而编译报错。
2. **多平台源集 debug 依赖配置命名**：在原 Android Library 中通过 `debugImplementation(...)` 引入的 UI tooling 依赖，在 KMP 模块中若盲目使用 `androidDebugImplementation` 会出现 `Configuration with name 'androidDebugImplementation' not found`。
3. **Android 平台内存裁剪接口与跨平台缓存解耦**：关于界面的品牌 Logo 预解码缓存管理器 `AboutLogoCacheManager` 原本依赖 `android.content.ComponentCallbacks2` 监听低内存事件（`TRIM_MEMORY_*`），若直接下沉会导致 `commonMain` 引入 Android 专有运行时。

---

## 二、避坑复盘对照表

| 坑是什么 | 怎么避 | 相关工具 / 文件 | 统一原则 |
| :--- | :--- | :--- | :--- |
| **1. KMP 模块中 Hilt 注解处理器平台逃逸**：使用顶层 `ksp(libs.hilt.compiler)` 导致非 Android 编译目标（iOS/Desktop）被注入 Hilt 报错。 | 在 `dependencies` 块中使用 `add("kspAndroid", libs.hilt.compiler)`，精准锁定仅对 Android 目标进行 Hilt 代码生成。 | `feature/settings/build.gradle.kts`, KSP Gradle Plugin | **注解处理器平台专一性公理**：宿主专属的 DI 或注解处理器必须严格通过 target 作用域限定（如 `kspAndroid`），严禁泛化至全平台编译链。 |
| **2. KMP 模块 Debug Configuration 命名混淆**：使用 `androidDebugImplementation` 导致 Gradle 构建脚本抛出 Configuration 找不到异常。 | 在 KMP 构建脚本的顶层 `dependencies` 块中，直接使用 AGP 暴露的标准 `add("debugImplementation", ...)`。 | `feature/settings/build.gradle.kts`, AGP | **Gradle 配置命名对齐原则**：AGP 注入的标准 Variant Configuration 在 KMP 模块中依然保持 `debugImplementation`，不得自行拼凑前缀。 |
| **3. 内存裁剪事件（TrimMemory）平台绑定**：缓存组件直接依赖 `android.content.ComponentCallbacks2` 阻碍向 `commonMain` 平滑下沉。 | 将内存裁剪判断抽象为纯整型数值比较，并在伴生对象中声明平台中立常量（`TRIM_MEMORY_UI_HIDDEN = 20`, `TRIM_MEMORY_RUNNING_LOW = 10` 等，数值 100% 对齐系统规范），实现零 Android 依赖解耦。 | `AboutLogoCacheManager.kt`, `AboutLogoCache.kt` | **平台事件中立映射公理**：操作系统级生命周期与内存事件，在跨平台核心抽象中应退化为中立数值或策略接口，宿主环境单向桥接分发。 |
| **4. 业务纯算法与视图渲染平滑剥离**：视图层包含大量数学计算逻辑（如点阵生成算法），直接下沉整个 Screen 会因 Android Context 与 Resources 产生大量断层。 | 优先将无上下文的纯数学算法（`buildArtisticNoisePoints`）与泛型缓存核心（`AboutLogoCacheManager<T>`）剥离下沉至 `commonMain`，Screen 保留在 `androidMain` 无缝消费。 | `ArtisticNoise.kt`, `AboutScreen.kt` | **纯逻辑优先剥离公理**：业务模块跨平台化应坚持“纯算法/纯缓存先行，状态模型协同，UI 界面按需桥接”的三层推进节奏。 |

---

## 三、架构拓扑与沉淀成果

```mermaid
graph TD
    subgraph "feature:settings 跨平台架构模型"
        direction TB
        subgraph commonMain ["commonMain (跨平台纯逻辑核心)"]
            Noise["艺术点阵算法: ArtisticNoisePoints, buildArtisticNoisePoints"]
            Cache["泛型协程双重锁缓存: AboutLogoCacheManager<T>"]
            Constants["平台中立内存常量与尺寸安全区间"]
        end

        subgraph androidMain ["androidMain (Android 业务界面与平台扩展)"]
            Screens["业务界面: SettingsScreen, AboutScreen (复用 Noise)"]
            LogoCache["Logo 应用级缓存入口: AboutLogoCache (ComponentCallbacks2 桥接)"]
            Hilt["Hilt 依赖注入: SettingsViewModel, AboutViewModel"]
            NativeUI["硬件与原生能力: Vibrator, AppIconManager, Konfetti"]
        end

        androidMain -->|"单向依赖复用"| commonMain
    end
```

---

## 四、验证基线

1. **跨平台元数据编译**：`:feature:settings:compileCommonMainKotlinMetadata` 与全工程核心模块联合元数据编译全部通过。
2. **单元测试与回归**：`:feature:settings:testDebugUnitTest --rerun-tasks` 90 个任务全量通过。
3. **整包 Release 构建**：`assembleRelease` 构建成功（R8/Lint/签名全部零警告阻断通过，生成正式 Release APK）。
4. **真实设备运行验证**：Pixel 6 Pro 模拟器（`emulator-5554`）覆盖安装 Release APK，冷启动稳定，设置大厅与关于界面冷启动与交互完全正常，4 张多视角截图留存。
