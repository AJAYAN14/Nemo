# 43-iosApp宿主工程与Xcode自动化构建配置避坑指南

> **模块归属**：`iosApp` / Xcode 宿主工程 / embedAndSignAppleFrameworkForXcode  
> **更新时间**：2026-11-14  
> **核心任务**：搭建标准苹果 Xcode 宿主壳工程、SwiftUI 容器桥接、自动化嵌入签名脚本与共享 Scheme 配置

---

## 一、技术复盘与避坑对照

| 坑是什么 (Pitfall) | 怎么避 (Workaround / Solution) | 相关工具 / 文件 | 统一原则 (Principle) |
| :--- | :--- | :--- | :--- |
| **Xcode 缺少共享构建配置**<br>若仅生成本地私有 Scheme（xcuserdata），其他机器或 CI 拉取代码后打开 Xcode 会提示“No scheme”导致无法直接点击运行或归档打包。 | **共享 Scheme 显式持久化**：在 `iosApp.xcodeproj/xcshareddata/xcschemes/` 下显式提交 `iosApp.xcscheme`，将主 Target 绑定至项目级共享方案。 | `iosApp.xcscheme`, `project.pbxproj` | **项目级方案无感开箱原则**：构建 Scheme 必须纳入版本控制，杜绝团队成员或新设备缺少运行目标的窘境。 |
| **Gradle 与 Xcode 编译时序竞争**<br>若在 Xcode 编译阶段直接由 Sources 引用未生成的 Framework，会导致首帧找不到 `SharedApp` 模块而抛出 `No such module 'SharedApp'`。 | **前置 Run Script 触发 embedAndSign**：在 `project.pbxproj` 的 `buildPhases` 首位声明 `PBXShellScriptBuildPhase`，优先调用 `./gradlew :shared:embedAndSignAppleFrameworkForXcode` 完成框架编译与符号链接。 | `project.pbxproj`, `shared/build.gradle.kts` | **依赖先于链接时序公理**：Native Framework 产物生成必须严格先于 Swift 源文件编译与链接阶段。 |
| **SwiftUI 安全区黑边与缩放失真**<br>若在包裹 `ComposeView` 时未配置 `ignoresSafeArea()`，Compose 顶层液态玻璃顶栏与全面屏手势条会被系统硬性内缩，破坏全面屏浸润感。 | **顶层声明 ignoresSafeArea()**：在 `ContentView.swift` 中对桥接的 `ComposeView()` 显式附加 `.ignoresSafeArea()`，将屏幕全物理尺寸控制权让渡给 Compose。 | `ContentView.swift`, `MainViewController.kt` | **视口沉浸权让渡公理**：跨平台 UI 容器顶层全屏接管视口，由 Compose 内部统一处理安全区与状态栏避让。 |
| **团队 ID 与签名死锁**<br>若在工程配置中硬编码特定的 `DEVELOPMENT_TEAM`，外部开发者克隆代码在本地使用免费 Apple ID 或自签名时会出现 Code Signing Error。 | **自动签名与 Team 解耦**：配置 `CODE_SIGN_STYLE = Automatic` 并留空默认 Team，通过 `Config.xcconfig` 动态解耦，使自用免上架打包可自由切换证书。 | `Config.xcconfig`, `project.pbxproj` | **签名配置解耦原则**：工程配置脱离私有开发者账号，保障无障碍自签与跨设备迁移。 |

---

## 二、架构拓扑

```
Nemo (Root)
 ├── iosApp (NEW: 标准 Xcode 宿主工程)
 │    ├── Configuration/Config.xcconfig (解耦 BundleID 与 TeamID)
 │    ├── iosApp/iOSApp.swift (SwiftUI @main 入口)
 │    ├── iosApp/ContentView.swift (桥接 ComposeUIViewController)
 │    ├── iosApp/Info.plist (Nemo 规范配置与方向支持)
 │    ├── iosApp/Assets.xcassets (Nemo 官方自适应图标与调色板)
 │    └── iosApp.xcodeproj (包含 project.pbxproj 与共享 xcshareddata scheme)
 ├── shared (KMP 统一聚合与 SharedApp.framework 导出)
 ├── core (6 个核心模块全部 CMP/KMP 架构化)
 └── feature (7 个业务功能模块全部 CMP 架构化)
```
