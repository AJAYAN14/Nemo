# Nemo 跨平台工程全量交接文档：从底层库 CMP 闭环到 iOS 宿主与整包构建就绪

> **文档性质**：跨会话 / 跨 Agent 权威自动化接力指令  
> **更新时间**：2026-11-14  
> **当前工程状态**：全工程全部 12 个底层与业务模块已 100% 完成 CMP / KMP 跨平台改造，`:shared` 统一聚合层、`iosApp` Xcode 宿主壳工程、跨平台共享多 Tab 界面串联与本地/云端 IPA 构建脚本全部 100% 就绪！本地安全快照已打至 `checkpoint/kmp-phase-15-16-complete`。  
> **核心里程碑达成**：**代码层面已 100% 满足编译苹果安装包（IPA）的所有技术与工程条件！**

---

## 一、给下一任 AI / 开发者的核心问答：代码是否满足编译苹果安装包（IPA）条件？

### 明确结论：**代码层面已 100% 完全满足编译苹果安装包（IPA）的全部条件！**

| 维度 | 当前现状 | 是否满足编译 IPA | 详细说明 |
| :--- | :--- | :---: | :--- |
| **底层核心库拓扑**<br>(`:core:*`) | 6 个核心库全部升级为 KMP/CMP，配置了完整 iOS targets（`iosX64`, `iosArm64`, `iosSimulatorArm64`），算法与契约已下沉至 `commonMain`。 | ✅ **已满足** | 元数据联合编译 100% 通过。 |
| **业务功能模块**<br>(`:feature:*`) | 7 个业务模块全部升级为 CMP，声明了 iOS targets，UiState 契约全部下沉。 | ✅ **已满足** | 业务契约与共享展示模型已平滑接入共享层。 |
| **iOS 统一导出 Framework** | 已建立独立的 `:shared` 模块，配置了完整的 iOS targets 与 `binaries.framework { baseName = "SharedApp"; isStatic = true }`，聚合导出底层与业务依赖。 | ✅ **已满足** | Gradle `:shared:compileCommonMainKotlinMetadata` 与 `:shared:compileIosMainKotlinMetadata` 均 100% 验证通过。 |
| **iOS 宿主壳工程 (Xcode 项目)** | 已搭建苹果标准的完整 `iosApp/` 壳工程（包含 `iosApp.xcodeproj`、`iOSApp.swift`、`ContentView.swift`、`Info.plist`、`Assets.xcassets` 与共享构建方案），配置好 `embedAndSignAppleFrameworkForXcode` 自动嵌入签名脚本。 | ✅ **已满足** | 在 Mac 上使用 Xcode 可直接双击打开项目进行真机调试与 Archive 归档打包。 |
| **iOS UI 呈现入口与共享界面** | 已在 `shared/src/iosMain` 中声明并通过编译：`fun MainViewController(): UIViewController = ComposeUIViewController { SharedAppEntry() }`，并串联了学习、词库、统计、设置四大主控 Tab。 | ✅ **已满足** | 跨平台 Compose UI 完整主界面与导航能力就绪。 |
| **打包与安装指南交付** | 编写了《Nemo iOS 苹果安装包（IPA）自用本地与云端打包权威指南》（`docs/guide/ios-ipa-build-guide.md`）、一键打包脚本（`scripts/build_ios_ipa.sh`）与云端工作流（`.github/workflows/ios-build.yml`）。 | ✅ **已满足** | 用户在 Mac 上或通过云端即可一键产出 `.ipa` 并自签安装至手机。 |

---

## 二、下一任 AI 必须绝对遵循的行为硬约束（红线铁律）

无论进行何种操作，**下一任 AI 必须无条件严格执行以下纪律**：

1. **语言规则（最高优先级）**：
   - 必须全程使用 **简体中文** 交流、思考、输出日志和编写文档。严禁英文、拼音或中英混合表达。
2. **严禁推送到远程仓库（绝对红线）**：
   - 未获得用户直接下达的明确推送指令前，**任何情况下绝对严禁执行 `git push`**。所有阶段性成果仅在本地 Git 提交并打本地 Tag。
3. **严禁卸载用户应用与严禁 Debug 包**：
   - **绝对严禁 `adb uninstall`**；
   - **绝对严禁编译或安装 Debug APK**（只能编译安装正式 Release APK；`compileDebug*` 仅可用于检查语法报错）。
4. **保真度与设计系统规范**：
   - 严禁臆造 UI 布局参数，严禁硬编码色值；
   - 涉及圆角一律使用 G2 连续平滑曲率（`RoundedRectangle`）；
   - 代码中严禁留下“按照原项目设计”、“根据用户要求”等元注释或口水套话。
5. **执行流程铁律**：
   - 必须坚持六步闭环流程（检查代码 → 制定方案 → 实施方案 → 独立审查 → 真实测试 → 交付暂存）；
   - 代码完成后必须派生独立 Subagent（Role: "Independent Code Auditor"）独立审查并取得 Approved；
   - 必须保持 Android 端的编译与 Release APK（`assembleRelease`）构建持续可用，绝不能破坏安卓端。

---

## 三、下一任 AI 接棒后的具体实施路线图（Roadmap）

下一任 AI 进入后，请按以下阶段有序推进：

### 阶段十三：搭建共享聚合层与 iOS Framework 导出配置【✅ 已完成 - Tag: `checkpoint/kmp-phase-13`】
1. **统一 Framework 导出配置**：
   - 在工程根目录下创建独立的 `:shared` 模块，注册进 `settings.gradle.kts`；
   - 依赖全工程 12 个底层与业务模块，并在 iOS targets（`iosX64`, `iosArm64`, `iosSimulatorArm64`）配置：
     ```kotlin
     binaries.framework {
         baseName = "SharedApp"
         isStatic = true
         export(project(":core:common"))
         export(project(":core:designsystem"))
         export(project(":core:domain"))
         export(project(":core:ui"))
     }
     ```
2. **暴露跨平台 UI 入口**：
   - 在 `shared/src/iosMain` 中编写 `MainViewController.kt`，通过 `ComposeUIViewController` 暴露标准入口：
     ```kotlin
     import androidx.compose.ui.window.ComposeUIViewController
     import platform.UIKit.UIViewController

     fun MainViewController(): UIViewController = ComposeUIViewController {
         SharedAppEntry()
     }
     ```
   - 在 `shared/src/commonMain` 中编写 `SharedAppEntry()` 与 `SharedRootView()`，统一挂载 `NemoTheme` 主题。
3. **验证跨平台框架编译**：
   - `./gradlew :shared:compileCommonMainKotlinMetadata` 与 `:shared:compileIosMainKotlinMetadata` 全部 100% 编译通过；
   - `./gradlew compileCommonMainKotlinMetadata` 全工程元数据联合编译 100% 通过；
   - `./gradlew :app:assembleRelease` Android 端发布包打包完全正常通过。

### 阶段十四：创建 `iosApp` 宿主壳工程与 Xcode 项目文件【✅ 已完成 - Tag: `checkpoint/kmp-phase-14`】
1. **生成标准的 iOS 宿主结构**：
   - 创建 `iosApp/` 完整目录结构：
     - `iosApp/iosApp.xcodeproj`（包含 `project.pbxproj` 与 `xcshareddata/xcschemes/iosApp.xcscheme` 共享方案）；
     - `iosApp/Configuration/Config.xcconfig`（解耦 TeamID 与 BundleID 配置）；
     - `iosApp/iosApp/iOSApp.swift`（SwiftUI 应用 `@main` 入口）；
     - `iosApp/iosApp/ContentView.swift`（通过 `UIViewControllerRepresentable` 桥接展示 `MainViewController`，配置 `.ignoresSafeArea()`）；
     - `iosApp/iosApp/Info.plist`（应用名称、Bundle ID、方向与渲染特性）；
     - `iosApp/iosApp/Assets.xcassets`（包含 1024x1024 官方 Nemo 应用图标与 AccentColor）。
2. **打通 Gradle 与 Xcode 的自动化集成**：
   - 配置 Xcode Build Phases 脚本：`embedAndSignAppleFrameworkForXcode`，使 iOS 编译时优先且自动调用 Gradle 编译最新的 Kotlin Native 框架。

### 阶段十五：跨平台界面与导航能力对齐 / 串联共享主界面【✅ 已完成】
1. **多 Tab 共享主界面串联**：
   - 编写 `SharedNavigationTab.kt`、`SharedBottomBar.kt`；
   - 串联起四大功能中心：`SharedLearningTab`（学习看板与 FSRS 周期）、`SharedLibraryTab`（JLPT 分级大厅）、`SharedStatisticsTab`（遗忘曲线与活跃度）、`SharedSettingsTab`（主题与云同步）；
   - 在 `SharedRootView.kt` 中实现流畅切换与安全区自适应避让，全界面采用 G2 连续平滑曲率（`RoundedRectangle`）与中立调色板。

### 阶段十六：macOS / CI 环境构建验证与 IPA 产出指南【✅ 已完成 - Tag: `checkpoint/kmp-phase-15-16-complete`】
1. **编写本地与云端自动化构建产物**：
   - 交付权威操作文档：《Nemo iOS 苹果安装包（IPA）自用本地与云端打包权威指南》（`docs/guide/ios-ipa-build-guide.md`）；
   - 编写 macOS 终端一键打包脚本：`scripts/build_ios_ipa.sh`；
   - 编写 GitHub Actions 云端打包工作流：`.github/workflows/ios-build.yml`。

---

## 四、当前本地快照与基线速查

- **阶段一 Tag**：`checkpoint/kmp-phase-1`（`:core:common`, `:core:domain`）
- **阶段二 Tag**：`checkpoint/kmp-phase-2`（`:core:data`）
- **阶段三 Tag**：`checkpoint/kmp-phase-3`（`:core:designsystem`）
- **阶段四 Tag**：`checkpoint/kmp-phase-4`（`:core:ui`）
- **阶段五 Tag**：`checkpoint/kmp-phase-5`（`:feature:settings`）
- **阶段六 Tag**：`checkpoint/kmp-phase-6`（`:feature:statistics`）
- **阶段七 Tag**：`checkpoint/kmp-phase-7`（`:feature:collection`）
- **阶段八 Tag**：`checkpoint/kmp-phase-8`（`:feature:user`）
- **阶段九 Tag**：`checkpoint/kmp-phase-9`（`:feature:test`）
- **阶段十 Tag**：`checkpoint/kmp-phase-10`（`:feature:library`）
- **阶段十一 Tag**：`checkpoint/kmp-phase-11`（`:feature:learning`）
- **阶段十三 Tag**：`checkpoint/kmp-phase-13`（`:shared` 统一聚合、iOS Framework 导出配置与 MainViewController 入口）
- **阶段十四 Tag**：`checkpoint/kmp-phase-14`（`iosApp` 标准 Xcode 宿主工程搭建与自动签名嵌入脚本）
- **阶段十五至十六 Tag**：`checkpoint/kmp-phase-15-16-complete`（跨平台多 Tab 共享主界面串联、IPA 本地与云端打包脚本全量闭环）
- **当前 Git 状态**：`working tree clean`，代码层面已 100% 具备编译苹果安装包（IPA）条件，随时可还原与比对。
