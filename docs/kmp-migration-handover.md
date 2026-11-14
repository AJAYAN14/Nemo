# Nemo KMP / CMP 跨平台改造工程交接文档（阶段十完结 → 阶段十一接力）

> **文档性质**：跨会话 / 跨 Agent 自动化接力权威交接文档  
> **更新时间**：2026-11-14  
> **当前工程状态**：阶段十（`:feature:library` 业务模块 CMP 改造与词库状态模型下沉）已完全验收闭环，并打上本地安全存档点 `checkpoint/kmp-phase-10`。  
> **接棒目标**：**正式启动【阶段十一：`:feature:learning` 业务模块 CMP 改造与下沉】**。

---

## 一、战略目标与硬约束（下一任 Agent 必读红线）

接棒 Agent 进入后，**必须严格无条件遵守以下行为红线与工程铁律**：

1. **语言规则（最高优先级）**：
   - 必须全程使用 **简体中文** 交互、思考、输出日志和编写文档。严禁英文或中英混合表达。
2. **目标平台与技术路线**：
   - **目标平台**：仅限 **安卓手机（Android Phone）** 与 **苹果手机（iPhone / iOS）**；明确排除平板（Android Pad / iPad）、桌面端（Desktop）与网页端（Web）。
   - **技术路线**：**方案 A（Compose Multiplatform / CMP 纯 Kotlin 全栈共享）**；严禁在 iOS 端使用 SwiftUI 另起炉灶重写 UI。
3. **安卓编译持续可用原则（核心红线）**：
   - 跨平台改造过程中的任何一步，都**绝对不得破坏安卓端的本地开发与 Release 打包编译（`assembleRelease`）**。
4. **命令与操作安全铁律**：
   - 严禁擅自执行卸载应用操作（**绝对严禁 `adb uninstall`**）；
   - 严禁编译或安装 Debug APK 到真实设备/模拟器（**只能编译和安装正式 Release APK**；`compileDebug*` 仅可用于检查语法报错）；
   - 严禁擅自推送代码到远程仓库（**未得用户明确指令前，绝对严禁 `git push`**）；
   - 严禁使用黑盒临时脚本批处理修改源码（杜绝大括号错位等不可逆破坏）；
   - 严禁在源码中留下口水套话或元说明注释（如“按照原项目设计”、“根据用户要求”等）。
5. **独立审查与真实测试铁律**：
   - 每个模块开发完成后，必须调用独立 Subagent（Role: "Independent Code Auditor"）独立审查代码，取得 Approved 裁决；
   - 必须在 Pixel 6 Pro 模拟器（`emulator-5554`）上安装正式 Release APK，启动并多视角截图留存至 `docs/`。

---

## 二、当前工程基线与前序成果（阶段 0 至阶段十总结）

下一任 Agent 可基于如下已验证的坚固基线稳步前进：

| 模块 / 阶段 | 改造状态 | 核心成果与架构方案 | 验证指标 |
| :--- | :--- | :--- | :--- |
| **阶段 0：`:core:backdrop`** | ✅ 已验收闭环 | 将 30 个液态玻璃与高光文件独立剥离为 CMP 模块（`commonMain` + `androidMain` + `skikoMain`），保留 G2 平滑曲率物理演算。 | 单测 100% 通过；Release APK 真机验证高光、折射与动效零退化。 |
| **阶段一：`:core:common`** | ✅ 已验收闭环 | 升级为 KMP 模块。在 `commonMain` 建立 DI 注解抽象（`Inject`、`Singleton`、`Qualifier`）；`androidMain` 桥接 Hilt；引入 `kotlinx.datetime` 并实现 `DateTimeUtils` expect/actual。 | 元数据编译 100% 成功；单元测试全部通过。 |
| **阶段一：`:core:domain`** | ✅ 已验收闭环 | 升级为 KMP 模块。全部 65 个 UseCase、领域模型、算法与 Repo 接口下沉至 `commonMain`。用纯数学算法彻底脱敏平台专有 API。 | 独立审查 Approved；Pixel 6 Pro 真实运行安装、年度热力图、FSRS 卡片复习结算闭环验证。 |
| **阶段二：`:core:data`** | ✅ 已验收闭环 | 升级为 KMP 模块。`WordDto`、`GrammarDto`、`ContentReportDto`、`PreferencesKeys` 及脱敏后的 `BackupValidator` 下沉至 `commonMain`；Room、Hilt 与平台 Repo 稳妥隔离于 `androidMain`。 | 多模块公共元数据编译 100% 成功；无缓存单测全绿；assembleRelease 正式 APK 验证通过。 |
| **阶段三：`:core:designsystem`** | ✅ 已验收闭环 | 升级为 CMP 模块。下沉 11 个 G2 连续平滑曲率形状算法（`shape/*`）与核心调色板（`Color.kt`, `Theme.kt`）至 `commonMain`；`Color.toHex()` 脱敏；`NemoTypography` 采用 `expect/actual` 解耦。 | 核心模块联合元数据编译 100% 通过；单测全绿；Pixel 6 Pro 运行验证 G2 卡片排版正常。 |
| **阶段四：`:core:ui`** | ✅ 已验收闭环 | 升级为 CMP 模块。`commonMain` 引入 `compose.*` 基础图元；首批 10 个纯 Compose 视觉与导航资产成功下沉；`androidMain` 显式保留 M3 Expressive API 支持；动画 CompositionLocal 单向提供给共享元素转场复用。 | 联合元数据编译成功；单测 61 个任务全绿；全工程 `assembleRelease` 构建成功；Pixel 6 Pro 覆盖安装验证零退化。 |
| **阶段五：`:feature:settings`** | ✅ 已验收闭环 | 升级为 CMP 模块。首个业务模块引入多平台配置，Hilt 编译器通过 `add("kspAndroid", libs.hilt.compiler)` 作用域限定；下沉 `ArtisticNoise` 艺术点阵纯数学算法与 `AboutLogoCacheManager` 泛型协程内存缓存核心；解耦平台内存裁剪事件；`AboutScreen.kt` 与 `AboutLogoCache.kt` 零破坏复用。 | 跨平台元数据编译通过；单测 90 个任务全绿；`assembleRelease` 构建成功；Pixel 6 Pro 安装验证设置列表与关于界面渲染正常。 |
| **阶段六：`:feature:statistics`** | ✅ 已验收闭环 | 升级为 CMP 模块。Vico 第三方图表库严格隔离在 `androidMain`；展示模型 `StatisticDisplayItem` 与 `StatisticSource` 恒定下沉至 `commonMain`；Hilt 编译器 `kspAndroid` 限定。 | `:feature:statistics:compileCommonMainKotlinMetadata` 与联合编译成功；单测重跑通过；`assembleRelease` 构建通过；Pixel 6 Pro 安装验证统计看板与年度热力图正常。 |
| **阶段七：`:feature:collection`** | ✅ 已验收闭环 | 升级为 CMP 模块。标准化源集目录，补齐最简清单；下沉收藏夹 UI 状态契约（`FavoritesUiState`）与错题本 UI 状态契约（`MistakesUiState`）至 `commonMain`；Android 侧 ViewModel 与 Screen 零感复用。 | `:feature:collection:compileCommonMainKotlinMetadata` 与全工程 7 模块联合元数据编译通过；单测 87 任务全绿；`assembleRelease` 构建通过（612 任务全绿）；Pixel 6 Pro 安装验证生词收藏与错题本流畅运行。 |
| **阶段八：`:feature:user`** | ✅ 已验收闭环 | 升级为 CMP 模块。Google Play Auth、AndroidX Credentials、Supabase Compose Auth 等特定生态隔离于 `androidMain`；下沉 `AuthUiState` 与 `UserDialogType` 至 `commonMain`。 | `:feature:user:compileCommonMainKotlinMetadata` 与 8 模块联合元数据编译通过；单测 88 任务全绿；`assembleRelease` 构建通过（613 任务全绿）；Pixel 6 Pro 安装验证个人中心与账户管理流畅运行。 |
| **阶段九：`:feature:test`** | ✅ 已验收闭环 | 升级为 CMP 模块。Konfetti 烟花与 Lottie 动画隔离于 `androidMain`；下沉 `TestConfig`、`QuestionSource`、`TestContentType` 与 `OptionStatus` 至 `commonMain`。 | `:feature:test:compileCommonMainKotlinMetadata` 与 9 模块联合元数据编译通过；单测 87 任务全绿；`assembleRelease` 构建通过（614 任务全绿）；Pixel 6 Pro 安装验证测试大厅卡片与交互入口流畅运行。 |
| **阶段十：`:feature:library`** | ✅ 已验收闭环 | 升级为 CMP 模块。标准化清单文件；下沉 `WordListUiState`、`GrammarListUiState` 与 `StudyFilter` 至 `commonMain`；Android 侧 ViewModel 零感复用。 | `:feature:library:compileCommonMainKotlinMetadata` 与 10 模块联合元数据编译通过；单测 91 任务全绿；`assembleRelease` 构建通过（615 任务全绿）；Pixel 6 Pro 安装验证词库列表与分类大厅流畅运行。 |
| **本地存档点** | 🔒 已建立快照 | **Commit ID**：`checkpoint/kmp-phase-10` 对应提交<br>**Local Tag**：`checkpoint/kmp-phase-10`<br>**工作区**：`working tree clean`，未推送到云端。 | 可随时一键还原：`git checkout checkpoint/kmp-phase-10`。 |

---

## 三、接棒任务：【阶段十一：`:feature:learning` 业务模块 CMP 改造】实施指南

阶段十一的目标是改造卡片学习、答题复习与 FSRS 记忆流转业务模块 `:feature:learning`：
1. **模块职责**：学习卡片、翻转动效、答题模式、结算会话、AI 练习坊及阅读理解。
2. **实施步骤**：
   - 检查代码：扫描 `feature/learning` 源码结构与现有实现（ViewModel、UiState、Navigation、Components）；
   - 制定方案：创建 `phase11_cmp_feature_learning_plan.md`，明确纯数据模型与 UI 状态契约下沉范围；
   - 目录标准化：平移原有代码至 `androidMain` 与 `androidUnitTest`，创建 `commonMain` 与 `iosMain`；配置 `consumer-rules.pro` 与 `proguard-rules.pro`；
   - 升级 `feature/learning/build.gradle.kts` 为 CMP 模块，配置 `androidTarget` 与 `ios*` 目标，配置 `kspAndroid` 与 `debugImplementation`；
   - 审查下沉纯展示数据模型或 UI 状态模型；
   - 执行跨平台元数据编译、无缓存单测、`assembleRelease`；
   - 派生独立审查 Subagent 审查并获取 Approved；
   - Pixel 6 Pro 模拟器（`emulator-5554`）覆盖安装正式 Release APK，冷启动验证并截图存档；
   - 编写第 41 条避坑指南、交付报告 Artifact、更新 walkthrough，提交本地 Git 并打 Tag：`checkpoint/kmp-phase-11`。

---

## 四、关键命令速查手册

```bash
# 1. 验证所有跨平台模块公共元数据联合编译
.\gradlew.bat :core:backdrop:compileCommonMainKotlinMetadata :core:designsystem:compileCommonMainKotlinMetadata :core:ui:compileCommonMainKotlinMetadata :feature:settings:compileCommonMainKotlinMetadata :feature:statistics:compileCommonMainKotlinMetadata :feature:collection:compileCommonMainKotlinMetadata :feature:user:compileCommonMainKotlinMetadata :feature:test:compileCommonMainKotlinMetadata :feature:library:compileCommonMainKotlinMetadata

# 2. 编译正式 Release APK
.\gradlew.bat assembleRelease

# 3. 安装正式 Release APK 到模拟器（严禁卸载）
adb -s emulator-5554 install -r app\build\outputs\apk\release\app-release.apk

# 4. 启动应用并截屏核验
adb -s emulator-5554 shell am start -n com.jian.nemo/.MainActivity
adb -s emulator-5554 exec-out screencap -p > docs/screen_phase11_learning.png
```
