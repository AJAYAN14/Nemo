# Nemo KMP / CMP 跨平台改造工程交接文档（阶段五完结 → 阶段六接力）

> **文档性质**：跨会话 / 跨 Agent 自动化接力权威交接文档  
> **更新时间**：2026-11-14  
> **当前工程状态**：阶段五（首个业务模块 `:feature:settings` CMP 改造与核心算法/缓存下沉）已完全验收闭环，并打上本地安全存档点 `checkpoint/kmp-phase-5`。  
> **接棒目标**：**正式启动【阶段六：`:feature:statistics` / `:feature:collection` 等业务模块 CMP 改造与下沉】**。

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

## 二、当前工程基线与前序成果（阶段 0 至阶段五总结）

下一任 Agent 可基于如下已验证的坚固基线稳步前进：

| 模块 / 阶段 | 改造状态 | 核心成果与架构方案 | 验证指标 |
| :--- | :--- | :--- | :--- |
| **阶段 0：`:core:backdrop`** | ✅ 已验收闭环 | 将 30 个液态玻璃与高光文件独立剥离为 CMP 模块（`commonMain` + `androidMain` + `skikoMain`），保留 G2 平滑曲率物理演算。 | 单测 100% 通过；Release APK 真机验证高光、折射与动效零退化。 |
| **阶段一：`:core:common`** | ✅ 已验收闭环 | 升级为 KMP 模块。在 `commonMain` 建立 DI 注解抽象（`Inject`、`Singleton`、`Qualifier`）；`androidMain` 通过 `actual typealias Inject = javax.inject.Inject` 桥接 Hilt；引入 `kotlinx.datetime` 并实现 `DateTimeUtils` expect/actual。 | 元数据编译 100% 成功；单元测试全部通过。 |
| **阶段一：`:core:domain`** | ✅ 已验收闭环 | 升级为 KMP 模块。全部 65 个 UseCase、领域模型、算法与 Repo 接口下沉至 `commonMain`。用纯数学算法彻底脱敏平台专有 API。 | 独立审查 Approved；Pixel 6 Pro 真实运行安装、年度热力图、FSRS 卡片复习结算闭环验证。 |
| **阶段二：`:core:data`** | ✅ 已验收闭环 | 升级为 KMP 模块。`WordDto`、`GrammarDto`、`ContentReportDto`、`PreferencesKeys` 及脱敏后的 `BackupValidator` 下沉至 `commonMain`；Room、Hilt 与平台 Repo 稳妥隔离于 `androidMain`。 | 多模块公共元数据编译 100% 成功；无缓存单测全绿；assembleRelease 正式 APK 验证通过。 |
| **阶段三：`:core:designsystem`** | ✅ 已验收闭环 | 升级为 CMP 模块。下沉 11 个 G2 连续平滑曲率形状算法（`shape/*`）与核心调色板（`Color.kt`, `Theme.kt`）至 `commonMain`；`Color.toHex()` 脱敏；`NemoTypography` 采用 `expect/actual` 解耦。 | 核心模块联合元数据编译 100% 通过；单测全绿；Pixel 6 Pro 运行验证 G2 卡片排版正常。 |
| **阶段四：`:core:ui`** | ✅ 已验收闭环 | 升级为 CMP 模块。`commonMain` 引入 `compose.*` 基础图元；首批 10 个纯 Compose 视觉与导航资产成功下沉；`androidMain` 显式保留 M3 Expressive API 支持；动画 CompositionLocal 单向提供给共享元素转场复用。 | 联合元数据编译成功；单测 61 个任务全绿；全工程 `assembleRelease` 构建成功；Pixel 6 Pro 覆盖安装验证零退化。 |
| **阶段五：`:feature:settings`** | ✅ 已验收闭环 | 升级为 CMP 模块。首个业务模块引入多平台配置，Hilt 编译器通过 `add("kspAndroid", libs.hilt.compiler)` 作用域限定；下沉 `ArtisticNoise` 艺术点阵纯数学算法与 `AboutLogoCacheManager` 泛型协程内存缓存核心；解耦平台内存裁剪事件；`AboutScreen.kt` 与 `AboutLogoCache.kt` 零破坏复用。 | `:feature:settings:compileCommonMainKotlinMetadata` 与联合元数据编译 100% 通过；单测 90 个任务全绿；`assembleRelease` 构建成功；Pixel 6 Pro 安装验证主页、设置列表与关于界面渲染正常。 |
| **本地存档点** | 🔒 已建立快照 | **Commit ID**：`checkpoint/kmp-phase-5` 对应提交<br>**Local Tag**：`checkpoint/kmp-phase-5`<br>**工作区**：`working tree clean`，未推送到云端。 | 可随时一键还原：`git checkout checkpoint/kmp-phase-5`。 |

---

## 三、接棒任务：【阶段六：`:feature:statistics` / `:feature:collection` 业务模块 CMP 改造】实施指南

阶段六的目标是继续横向扩展业务层的 CMP 改造：
1. **优先模块选择**：
   - `:feature:statistics`：统计图表、热力图算法与 UiState 纯净度高，依赖底层 `:core:domain` 与 `:core:designsystem`，下沉可行性极高；
   - `:feature:collection`：生词本与收藏夹逻辑，依赖 `:core:domain` 模型。
2. **实施要领**：
   - 采用标准 CMP 插件体系（`kotlin.multiplatform` + `android.library` + `jetbrains.compose`）；
   - 使用 `kspAndroid` 限定 Hilt 编译器范围；
   - 纯算法、纯展示卡片与状态模型率先迁入 `commonMain`。

---

## 四、接棒 Agent 执行流程规范（六步铁律）

```
[1. 检查代码] ──> [2. 制定方案] ──> [3. 实施编码] ──> [4. 独立审查] ──> [5. 真实测试] ──> [6. 最终交付]
                         │                                 ▲               │
                         │                                 │ (发现问题)    │
                         └───────────────── 审查驳回 ──────┴───────────────┘
```

1. **检查代码**：全面摸排目标 Feature 模块的代码依赖，筛查纯 Compose 与平台粘性代码；
2. **制定方案**：撰写实施方案 Artifact，向用户汇报并取得确认；
3. **实施方案**：受控编码，严格遵守 nemorules 规则；
4. **独立审查**：调用 `invoke_subagent` 独立审查，获取 Approved 裁决；
5. **真实测试**：执行元数据编译、单测、`assembleRelease`，并在 Pixel 6 Pro 模拟器上安装 Release APK 验证功能零退化；
6. **最终交付**：撰写交付 Artifact，总结避坑经验，打上本地快照 Tag。

---

## 五、关键命令速查手册

```bash
# 1. 验证所有跨平台模块公共元数据编译
.\gradlew.bat :core:backdrop:compileCommonMainKotlinMetadata :core:designsystem:compileCommonMainKotlinMetadata :core:ui:compileCommonMainKotlinMetadata :feature:settings:compileCommonMainKotlinMetadata

# 2. 运行单测
.\gradlew.bat :feature:settings:testDebugUnitTest --rerun-tasks

# 3. 编译正式 Release APK（严禁 debug 包）
.\gradlew.bat assembleRelease

# 4. 安装正式 Release APK（严禁卸载）
adb install -r app\build\outputs\apk\release\app-release.apk

# 5. 启动应用并截屏核验
adb shell am start -n com.jian.nemo/.MainActivity
adb shell screencap -p /sdcard/screen_verify.png
adb pull /sdcard/screen_verify.png docs/screen_verify.png
```
