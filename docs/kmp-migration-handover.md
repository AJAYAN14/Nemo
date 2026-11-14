# Nemo KMP / CMP 跨平台改造交接文档

> **文档目的**：本交接文档用于在会话与工程演进中无缝交接 Nemo 项目的 KMP 改造工作，帮助下一任开发与审查人员迅速掌握当前进度、架构现状、红线原则及接下来的具体实施任务。

---

## 一、战略目标与硬约束（必读红线）

后续 Agent 进入后必须首先严格查阅并遵循以下两份核心规范：
1. [`.agent/rules/kmp-project-goal.md`](file:///e:/Android/Nemo/.agent/rules/kmp-project-goal.md)：
   - **目标平台（范围明确）**：仅限 **安卓手机（Android Phone）** 与 **苹果手机（iPhone / iOS）**；明确排除平板（Android Pad / iPad）、桌面端（Desktop）与网页端（Web）。
   - **选定技术路线**：**方案 A（Compose Multiplatform / CMP）**，全栈复用 Compose UI 与业务调度逻辑；**严禁采用方案 B（在 iOS 用 SwiftUI 重写）**。
   - **安卓编译持续可用原则（红线）**：任何阶段的改造都不能破坏安卓端的编译、打包（Release APK）与本地开发。
2. [`.agent/rules/nemorules.md`](file:///e:/Android/Nemo/.agent/rules/nemorules.md)：
   - 必须始终使用**简体中文**交互与思考；
   - 严禁私自卸载用户应用（`adb uninstall`）；
   - 严禁安装 Debug APK 到设备（仅允许安装 Release APK；`compileDebug*` 仅可用于语法编译排错）；
   - 严禁擅自执行 `git push`；
   - 严禁在源码中添加口水套话或元说明注释。

---

## 二、当前工作进展与已完成项

### 阶段 0：液态玻璃（Backdrop）CMP 独立模块化【已验收闭环】
- 独立新建 `:core:backdrop` CMP 模块，解耦 30 个图形与高光文件，实现 Android + iOS (Skiko) 共享。
- 全量单元测试与视觉真机实测 100% 验证通过。

### 阶段一：`:core:common` 与 `:core:domain` KMP 改造【已验收闭环 ✅】
- **改造内容**：
  1. **构建脚本全 KMP 化**：
     - `core/common/build.gradle.kts` 与 `core/domain/build.gradle.kts` 转换为 `kotlin("multiplatform")` + `androidTarget` + `iosX64 / iosArm64 / iosSimulatorArm64`。
     - 引入 `kotlinx.datetime:0.6.1`，配置 `api(libs.kotlinx.coroutines.core)` 与公共元数据打包。
  2. **平台抽象与 DI 桥接**：
     - 在 `:core:common` 中设计了 `expect annotation class Inject / Singleton / Qualifier`；
     - 在 `androidMain` 中以 `actual typealias Inject = javax.inject.Inject` 桥接，保持对现存 Android Hilt 注入体系的 100% 透明兼容；在 `iosMain` 中声明为纯 Kotlin 注解；
     - `:core:domain` 内部 60 余个 UseCase、Factory 及算法实现全量接入该抽象，彻底根治跨平台元数据编译报错。
  3. **Java 平台依赖与时间算法完全脱敏**：
     - `DateTimeUtils`：设计为 `expect/actual object`，基于 `kotlinx.datetime` 与纯公历数学；在 Android 端保留原生 Java 日期兼容成员方法；
     - `GetHeatmapDataUseCase`：采用 `(endEpoch - 364)..endEpoch` 纯公历连续区间算法，脱敏 `java.time.LocalDate`，业务保真度 100%；
     - `GetLearningStatsUseCase`：采用 `((epochDay + 3) % 7 + 7) % 7` 纯数学算法精准定位周一自然周起始日；
     - `FsrsAlgorithm` / `SrsCalculatorImpl`：脱敏 `java.util.logging`（接入纯 Kotlin `NemoLogger`）、`AtomicInteger`（重构为 `@Volatile`）、`java.util.Random`（平替为 `kotlin.random.Random`）、去除 `String.format`；
     - 领域模型（`Word`, `Grammar`, `StudyRecord`, `TestRecord`, `FavoriteQuestion`, `AIWorkshopModels`）中的 `System.currentTimeMillis()` 全部重构为 `DateTimeUtils.getCurrentCompensatedMillis()`。
  4. **用例架构精炼**：
     - `UpdateUserProfileUseCase` 纯粹化为 `commonMain` 类，Android 平台特有的 `File` 抽象通过 `androidMain` 扩展函数提供，去除了过度设计的类级 `expect/actual`。
- **独立审查与问题闭环**：
  - 由独立 Agent（Code Auditor）执行初审，敏锐捕获 4 项 Critical 致命缺陷（元数据编译阻断）与 3 项 Improvement 建议；
  - 开发端完成针对性整改后提交复审，独立 Agent 执行 `--rerun-tasks` 无缓存全量重审，裁决 **【审核通过（Approved）】**。
- **真实环境真机/模拟器测试（Pixel_6_Pro）**：
  - 正式 Release APK 安装运行成功；
  - 学习热力图高保真渲染（累计活跃 88 天，共 6607 次，一年网格正常）；
  - 进度页面自然周统计（本周学习 1 天）；
  - 卡片背词与 FSRS 四档预测（重来 1m、困难 26d、良好 1.1mo、简单 2.6mo）交互与结算流转 100% 正常；
  - 打卡天数与学习数自增正确，数据完整闭环。

---

## 三、接棒 Agent 的下一步工作任务：【阶段二：`:core:data` KMP 改造】

接棒 Agent 请直接启动**【阶段二】**改造：

### 1. 目标模块：`:core:data`
- **现状分析**：包含数据库缓存、Repository 实现、网络数据同步及系统服务管理器。
  - 核心痛点：现使用 Android Jetpack Room、Android Context、OkHttp / Retrofit 或特定网络客户端、DataStore。
- **任务关键步骤**：
  1. **构建脚本转为 KMP**：
     - `core/data/build.gradle.kts` 转为 `kotlin("multiplatform")`（配置 `androidTarget` + `iosArm64 / iosSimulatorArm64 / iosX64`）；
     - 依赖管理：引入跨平台存储方案；
  2. **Room 升级与 KMP 支持（或平替方案）**：
     - Room 2.7+ 官方支持 KMP（基于 SQLite 驱动）；
     - 评估并改造 Dao / Database，或者在当前阶段将 Repository 接口留在 `commonMain`，实现类先维持在 `androidMain`，按阶段逐步下沉；
  3. **Repository 实现分层下沉**：
     - 识别并提取纯 Kotlin 数据转换逻辑、缓存策略逻辑至 `commonMain`；
     - Android 专属实现（依赖 Context、ContentResolver、Android 平台组件）保留在 `androidMain`。
  4. **持续保障 Android 编译与真实测试**：
     - 每次变更后执行 `.\gradlew.bat assembleRelease` 确保 Android 端 Release 打包 100% 成功；
     - 严格遵循独立审查与真机/模拟器真实测试流程。

---

## 四、后续阶段展望（供后续 Agent 规划参考）

- **阶段三**：依赖注入体系迁移（42 处 `@HiltViewModel` 平替为 KMP 官方标准的 Koin）；
- **阶段四**：`:core:designsystem` 与 `:core:ui` CMP 改造；
- **阶段五**：`feature:*` 业务层与 iOS 壳工程双端联调上线。
