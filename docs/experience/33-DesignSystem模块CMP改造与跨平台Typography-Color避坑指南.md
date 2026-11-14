# 33-DesignSystem模块CMP改造与跨平台Typography-Color避坑指南

> **文档性质**：`:core:designsystem` Compose Multiplatform 跨平台改造与设计系统下沉技术总结  
> **更新时间**：2026-11-14  
> **适用模块**：`:core:designsystem`, Compose Multiplatform, SourceSets

---

## 核心避坑对照表

| 坑是什么 | 怎么避 | 相关工具 / 文件 | 统一原则 |
| :--- | :--- | :--- | :--- |
| **commonMain 中使用 JVM 的 String.format 报未解析引用**：`Color.toHex()` 原使用 `String.format("#%02X%02X%02X", ...)`，该 API 属于 Java 标准库，导致公共元数据编译失败。 | 重构为 Kotlin 多平台标准库原生扩展：`"#" + r.toString(16).padStart(2, '0').uppercase() + ...`，不仅跨平台通用而且运行性能更高。 | `Color.kt`<br>`compileCommonMainKotlinMetadata` | **纯 Kotlin 跨平台格式化公理**：公共工具函数严禁使用平台私有格式化引擎，一律基于纯 Kotlin 标准库实现确定性转换。 |
| **公共 Theme 引用 Android 私有 Typography 造成断层**：`NemoTheme` 需要注入 `NemoTypography`，而 `Typography.kt` 依赖 Google Fonts，无法直接放入 `commonMain`。 | 在 `commonMain` 声明 `expect val NemoTypography: Typography`；在 `androidMain` 中实现包含全量 Google Fonts 的 `actual val NemoTypography`；在 `iosMain` 中提供对应的 `actual val NemoTypography` 适配桩，使 `NemoTheme` 成为纯跨平台 Composable。 | `Typography.kt`<br>`Theme.kt`<br>`expect/actual` | **设计系统抽象层级单一中立原则与平台实现解耦公理**：公共设计系统与几何算法必须具备全平台普适性，宿主平台特有的字体加载引擎与硬件 API 必须通过声明式抽象剥离到 Target 实现中，严禁平台强依赖污染设计系统通用图元。 |
| **Android Target 缺少 Compose BOM 导致扩展依赖未解析**：在 Android SourceSet 中引入 `material-icons-extended` 或 `ui-text-google-fonts` 时，若未注入 BOM 平台依赖会导致无版本构件解析失败。 | 在最外层 `dependencies` 块中使用 `add("androidMainImplementation", platform(libs.androidx.compose.bom))` 统一为 Android Target 注入版本约束。 | `core/designsystem/build.gradle.kts` | **Target 配置命名对齐与 BOM 作用域原则**：在 KMP 模块中必须将平台 BOM 明确绑定至对应 Target 的 Implementation 配置中，保障平台级版本闭环。 |

---

## 阶段复盘与架构收益

1. **视觉体系 100% 跨平台就绪**：`:core:designsystem` 全量 11 个 G2 连续平滑曲率形状算法（`shape/*`）与核心调色板（`Color.kt`, `ColorExtensions.kt`, `Shape.kt`, `Theme.kt`）完整下沉至 `commonMain`；
2. **多模块联合编译零冲突**：与 `:core:backdrop`、`:core:common`、`:core:domain`、`:core:data` 五大核心模块联合元数据编译全部通过；
3. **真实环境零退化**：Pixel 6 Pro 模拟器安装正式 Release APK 运行验证，卡片几何曲率、胶囊组件与色彩系统渲染完美无瑕。
