# Nemo KMP / CMP 跨平台改造工程交接文档（阶段一完结 → 阶段二接力）

> **文档性质**：跨会话 / 跨 Agent 自动化接力权威交接文档  
> **更新时间**：2026-11-14  
> **当前工程状态**：阶段一（`:core:common` 与 `:core:domain`）已完全验收闭环，并打上本地安全存档点 `checkpoint/kmp-phase-1`（Commit: `2a3dafc5`）。  
> **接棒目标**：**正式启动【阶段二：`:core:data` KMP 改造】**。

---

## 一、战略目标与硬约束（下一任 Agent 必读红线）

接棒 Agent 进入后，**必须严格无条件遵守以下行为红线与工程铁律**：

1. **语言规则（最高优先级）**：
   - 必须全程使用 **简体中文** 交互、思考、输出日志和编写文档。严禁英文或中英混合汇报。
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
5. **执行前确认规则（执行前必须停步请示）**：
   - 在对项目文件执行任何实质性改动前，必须向用户汇报：将要执行的操作、将被修改的文件列表、明确说明不会改动的内容，并等待用户明确回复（如“开始”、“确认”、“666”）后方可行动。

---

## 二、当前工程基线与前序成果（阶段 0 与阶段一总结）

下一任 Agent 可基于如下已验证的基准稳步前进：

| 模块 / 阶段 | 改造状态 | 核心成果与架构方案 | 验证指标 |
| :--- | :--- | :--- | :--- |
| **阶段 0：`:core:backdrop`** | ✅ 已验收闭环 | 将 30 个液态玻璃与高光文件独立剥离为 CMP 模块（`commonMain` + `androidMain` + `skikoMain`），保留 G2 平滑曲率物理演算。 | 单测 100% 通过；Release APK 真机验证高光、折射与动效零退化。 |
| **阶段一：`:core:common`** | ✅ 已验收闭环 | 升级为 KMP 模块。在 `commonMain` 建立 DI 注解抽象（`Inject`、`Singleton`、`Qualifier`）；`androidMain` 通过 `actual typealias Inject = javax.inject.Inject` 桥接 Hilt；引入 `kotlinx.datetime` 并实现 `DateTimeUtils` expect/actual。 | 元数据编译 100% 成功；单元测试全部通过。 |
| **阶段一：`:core:domain`** | ✅ 已验收闭环 | 升级为 KMP 模块。全部 65 个 UseCase、领域模型、算法与 Repo 接口下沉至 `commonMain`。用纯数学算法彻底脱敏 `LocalDate`、`WeekFields`、`java.util.Random`、`UUID`、`System.currentTimeMillis()` 与 `java.util.logging`；`UpdateUserProfileUseCase` 精简为普通类 + Android 扩展函数。 | 独立审查复审 Approved；Pixel 6 Pro 真实环境安装启动、主页数据、年度热力图、FSRS 卡片复习结算与打卡自增闭环验证。 |
| **阶段二：`:core:data` (第一步)** | ✅ 已验收闭环 | 升级为 KMP 模块。支持 `androidTarget` + `ios` 架构，KSP 处理器精确注入 Android 目标；`WordDto`、`GrammarDto`、`ContentReportDto`、`GrammarTestQuestionDto`、`PreferencesKeys` 及脱敏后的 `BackupValidator` 成功下沉至 `commonMain`；Room、Hilt 与平台 Repo 稳妥隔离于 `androidMain`。 | 多模块公共元数据编译（`compileCommonMainKotlinMetadata`）100% 成功；无缓存单元测试 100% 全绿；assembleRelease 正式 APK 编译打包成功；Pixel 6 Pro 真实运行安装、主页数据加载、进度热力图与卡片学习交互零退化。 |
| **阶段三：`:core:designsystem`** | ✅ 已验收闭环 | 升级为 CMP 模块。支持 `androidTarget` + `ios` 体系，下沉全套 11 个 G2 连续平滑曲率形状算法（`shape/*`）与核心调色板（`Color.kt`, `ColorExtensions.kt`, `Shape.kt`, `Theme.kt`）至 `commonMain`；`Color.toHex()` 脱敏为纯 Kotlin 标准算法；`NemoTypography` 采用 `expect/actual` 机制跨平台解耦；`component/*` 妥善隔离于 `androidMain`。 | 五大核心模块联合元数据编译（`compileCommonMainKotlinMetadata`）100% 通过；无缓存单元测试全绿；assembleRelease 正式 APK 编译成功；Pixel 6 Pro 真实环境运行验证设置页 G2 卡片与学习卡片胶囊无缝渲染。 |
| **本地存档点** | 🔒 已建立快照 | **Commit ID**：`2a3dafc5`<br>**Local Tag**：`checkpoint/kmp-phase-1`<br>**工作区**：`working tree clean`，未推送到云端。 | 可随时一键还原：`git checkout checkpoint/kmp-phase-1`。 |

---

## 三、接棒任务：【阶段二：`:core:data` KMP 改造】实施指南

阶段二的目标是将数据持久化、本地缓存、网络同步与 Repository 实现层全面改造为 KMP 架构，为后续 Feature 业务下沉和 iOS 接入打下坚固的数据底座。

### 1. `:core:data` 模块现状与资产盘点
- **文件规模**：约 60 个 Kotlin 源文件，涵盖：
  - **DAO 层（17 个）**：`WordDao`, `GrammarDao`, `StudyRecordDao`, `ReviewLogDao`, `SettingsDao` 等；
  - **Entity 层**：Room 实体定义及关联类；
  - **Repository 实现层（18 个）**：`WordRepositoryImpl`, `GrammarRepositoryImpl`, `SettingsRepositoryImpl`, `AuthRepositoryImpl` 等；
  - **Mapper 层**：纯 Kotlin 的 Entity ↔ 领域模型双向转换器（`WordMapper`, `GrammarMapper` 等）；
  - **缓存与管理器**：`DefaultLibraryPreloadCache`, `DictionarySyncManager`, `CloudBackupManager` 等；
  - **云服务与网络**：基于 Supabase Kotlin SDK 及 Ktor Client；
  - **音频与系统服务**：`TtsManager.kt`, `SoundEffectManager.kt`（强依赖 Android TTS 与 SoundPool）；
  - **依赖注入**：现存基于 Dagger Hilt 的 `DatabaseModule`, `RepositoryModule`, `DataStoreModule`。

### 2. 阶段二改造技术路线与推荐方案（渐进式两步下沉法）

为了防止“步子迈得太大”导致 Android Release 打包被阻断，强烈建议采取**分步下沉、小步快跑**策略：

```mermaid
flowchart TD
    subgraph Step1 ["第一步：构建转型与纯逻辑下沉 (安全基石)"]
        G["core/data/build.gradle.kts 转为 KMP"]
        Mappers["mapper/ 转换层 + 纯 DTO 下沉至 commonMain"]
        Cache["纯数据缓存与无上下文工具类下沉至 commonMain"]
        AndroidMainKeep["Room 数据库、DAO、Hilt 模块、TTS 音频暂置于 androidMain"]
    end

    subgraph Step2 ["第二步：核心存储跨平台升级与 Repo 抽象下沉"]
        DataStore["DataStore Preferences 接入官方 KMP 依赖"]
        Supabase["Supabase 客户端适配多平台 Ktor 引擎 (Android + Darwin)"]
        RoomKmp["Room 升级至 2.7+ (KMP 支持) 或设计 Expect/Actual 数据源驱动"]
        RepoSink["Repository 实现类核心逻辑下沉至 commonMain"]
    end

    Step1 --> Step2
```

#### 关键技术点与避坑策略：
1. **Gradle 构建转换**：
   - 插件由 `id("com.android.library")` + `kotlin("android")` 升级为 `kotlin("multiplatform")` + `id("com.android.library")`；
   - 目标架构统一配置：`androidTarget { compilations.all { kotlinOptions { jvmTarget = "17" } } }` 以及 `iosX64()`, `iosArm64()`, `iosSimulatorArm64()`。
2. **Mapper 与数据传输对象（DTO）首批下沉**：
   - `core/data/src/main/java/.../mapper/*`（如 `WordMapper.kt`, `GrammarMapper.kt`）目前是纯 Kotlin 映射逻辑，可安全迁入 `core/data/src/commonMain/kotlin`；
   - 确保其使用的依赖注解是 `:core:common` 的抽象注解，而非 `javax.inject`。
3. **Room 数据库的跨平台演进（重点考量）**：
   - AndroidX Room 2.7.0+ 已原生支持 KMP（基于 SQLiteDriver）；
   - 在阶段二第一步中，可先将 Room 保持在 `androidMain`，保障 Android 端稳定可用；在第二步中引入 KMP Room 驱动，或者在 `commonMain` 定义底层 Storage Driver 接口。
4. **音频管理器（TTS / SoundEffect）的平台隔离**：
   - `TtsManager` 和 `SoundEffectManager` 依赖 Android `TextToSpeech` 和 `SoundPool`，必须规范留在 `androidMain`；
   - 在 `commonMain` 中提供抽象接口或 Expect 声明，未来 iOS 端使用 `AVSpeechSynthesizer` 与 `AVAudioPlayer` 在 `iosMain` 实现。
5. **DataStore 多平台化**：
   - 引入 `androidx.datastore:datastore-preferences-core`，通过平台工厂函数在 Android 上注入 Context 路径，在 iOS 上注入 `NSDocumentDirectory` 路径。

---

## 四、接棒 Agent 执行流程规范（六步铁律）

接棒 Agent 必须严格按照用户要求的通用六步闭环流程推进阶段二：

```
[1. 检查代码] ──> [2. 制定方案] ──> [3. 实施编码] ──> [4. 独立审查] ──> [5. 真实测试] ──> [6. 最终交付]
                         │                                 ▲               │
                         │                                 │ (发现问题)    │
                         └───────────────── 审查驳回 ──────┴───────────────┘
```

1. **检查代码**：全面摸排 `:core:data` 的依赖关系，梳理出纯 Kotlin 文件与 Android 强依赖文件清单。
2. **制定方案**：在脑图目录撰写《阶段二 `:core:data` 实施方案》，明确各文件的归宿（`commonMain` vs `androidMain` vs `iosMain`），列出风险与回滚方案，**向用户汇报并取得确认**。
3. **实施方案**：按照制定的方案受控编码，严禁编写黑盒外部脚本篡改源码，杜绝口水注释。
4. **独立审查（必做）**：
   - 开发完成后，**必须使用 `invoke_subagent` 调用独立审查 Agent（Code Auditor）**，不得自我验收；
   - 审查 Agent 必须运行 KMP 元数据编译检查：
     ```bash
     .\gradlew.bat :core:data:compileCommonMainKotlinMetadata
     ```
   - 若发现问题，必须严格执行「审查 → 修复 → 复审」，直到审查裁决为 **Approved**。
5. **真实测试（必做）**：
   - 执行单元测试无缓存验证：
     ```bash
     .\gradlew.bat :core:data:testDebugUnitTest --rerun-tasks
     ```
   - 执行全工程 Release 编译：
     ```bash
     .\gradlew.bat assembleRelease
     ```
   - **在真实 Android 运行环境（Pixel 6 Pro 模拟器或真实设备）安装 `app-release.apk`**；
   - 验证主页加载、数据查询、词库同步与卡片复习是否出现退化，截屏留存凭据。
6. **最终交付**：整理独立审查报告与真实测试报告，产出阶段二交付 Artifact，并向用户交付成果。

---

## 五、关键命令速查手册

```bash
# 1. 检查全工程 Git 状态
git status

# 2. 验证 KMP 公共元数据编译（跨平台编译核心检验指令，绝不能忽略）
.\gradlew.bat :core:common:compileCommonMainKotlinMetadata :core:domain:compileCommonMainKotlinMetadata :core:data:compileCommonMainKotlinMetadata

# 3. 运行核心模块无缓存单元测试
.\gradlew.bat :core:common:testDebugUnitTest :core:domain:testDebugUnitTest :core:data:testDebugUnitTest --rerun-tasks

# 4. 验证 Android 端正式 Release APK 打包（基线保障）
.\gradlew.bat assembleRelease

# 5. 安装正式 Release APK 到测试设备（严禁 -d 或 debug 包，严禁卸载）
adb install -r app\build\outputs\apk\release\app-release.apk

# 6. 启动应用并截屏核验
adb shell am start -n com.jian.nemo/.MainActivityDefault
adb shell screencap -p /sdcard/screen_verify.png
adb pull /sdcard/screen_verify.png docs/screen_verify.png
```

---

> **致接棒 Agent**：阶段一的基础非常扎实，DI 桥接机制与算法脱敏已完全成熟，当前本地代码处于绝对稳定的 Clean 状态。请保持敬畏之心，严格依规执行，祝阶段二旗开得胜！
