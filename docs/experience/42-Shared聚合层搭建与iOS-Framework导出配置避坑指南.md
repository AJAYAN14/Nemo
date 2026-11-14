# 42-Shared聚合层搭建与iOS-Framework导出配置避坑指南

> **模块归属**：`:shared` / KMP 聚合架构 / iOS Framework 导出  
> **更新时间**：2026-11-14  
> **核心任务**：跨平台顶层聚合模块构建、Framework 导出配置与 iOS UIViewController 桥接入孔落地

---

## 一、技术复盘与避坑对照

| 坑是什么 (Pitfall) | 怎么避 (Workaround / Solution) | 相关工具 / 文件 | 统一原则 (Principle) |
| :--- | :--- | :--- | :--- |
| **分散 Framework 链接陷阱**<br>若在各底层或 feature 库中分别导出 Framework，iOS Xcode 工程无法同时链接多个共享运行时，会产生类型冲突与二进制冗余。 | **单核聚合单导出原则**：在工程顶层创建独立的 `:shared` 模块，通过 `api()` 汇聚各底层与业务依赖，在 `binaries.framework` 中统一定义 `baseName = "SharedApp"` 和 `isStatic = true`。 | `shared/build.gradle.kts`, `settings.gradle.kts` | **单一出口公理**：全工程跨平台能力统一通过单核共享模块编译输出单一 Framework，杜绝分散打包。 |
| **Framework 符号丢失与未导出**<br>在 Kotlin/Native 配置 `export(project(...))` 时，若对应模块在 `sourceSets.commonMain` 仅声明为 `implementation`，会导致符号链接阶段被隐藏或未定义错误。 | **export 配套 api 依赖**：凡在 `binaries.framework` 中配置 `export` 的模块，在 `commonMain.dependencies` 中必须严格使用 `api(...)` 依赖，以确保符号在 Native 头文件完整暴露。 | `shared/build.gradle.kts` | **符号导出对称性原则**：导出符号声明与 API 依赖传递严格对等，保证宿主平台可见性。 |
| **UIKit 桥接生命周期割裂**<br>在 `iosMain` 桥接时如果私自实现控制器或缺少 Compose Multiplatform 标准包裹，可能引发视图尺寸计算错误或状态脱轨。 | **官方标准 ComposeUIViewController 桥接**：统一调用 `ComposeUIViewController { SharedAppEntry() }` 作为 iOS 根视图，内嵌 `NemoTheme` 主题容器以承载标准设计系统。 | `shared/src/iosMain/.../MainViewController.kt` | **官方标准驱动原则**：宿主视图映射严格依托 JetBrains 官方容器规范，规避自研脆弱胶水。 |
| **非 macOS 构建环境目标失活**<br>在 Windows 机器上编译时，如果没有配置禁用原生工具链严格检查，可能会因缺少 Xcode/clang 导致全工程构建脚本报错终止。 | **配置忽略非兼容 Native targets**：在 `gradle.properties` 中预置 `kotlin.native.ignoreDisabledTargets=true`，使开发环境能平滑执行元数据编译与多平台分析。 | `gradle.properties`, `compileCommonMainKotlinMetadata` | **跨平台弹性编译原则**：构建脚本具备平台弹性容错能力，在非 Apple 主机上保障通用元数据验证闭环。 |

---

## 二、架构演进成果速览

```
Nemo (Root)
 ├── app (Android 宿主，Release 构建持续绿灯)
 ├── shared (NEW: 跨平台统一聚合与 iOS 导出模块)
 │    ├── build.gradle.kts (binaries.framework { baseName = "SharedApp" })
 │    └── src
 │         ├── commonMain (SharedAppEntry, SharedRootView, 聚合 12 个模块)
 │         └── iosMain (MainViewController(): UIViewController)
 ├── core (6 个核心模块全部 CMP/KMP 架构化)
 └── feature (7 个业务功能模块全部 CMP 架构化)
```
