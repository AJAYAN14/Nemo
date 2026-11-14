# 38. 用户与鉴权业务模块CMP改造与认证状态模型下沉避坑指南

> 本文档记录 `:feature:user` 业务模块升级为 Compose Multiplatform (CMP) 架构过程中的平台生态鉴权隔离、认证状态契约模型下沉及跨平台元数据编译的实战避坑经验。

---

## 一、背景与问题

在 Nemo 跨平台迁移工程推进至阶段八时，需要将承载用户登录、注册、密码找回、个人资料修改、账户管理以及第三方登录集成的 `:feature:user` 业务模块升级为 Compose Multiplatform (CMP) 架构。本模块面临以下典型挑战：
1. **第三方特定平台凭据生态高度绑定**：模块中深度使用了 Google Play Services Auth（`play-services-auth`）、AndroidX Credentials（`credentials` / `credentials.play.services.auth`）、Google ID 以及 Supabase 针对 Android 的认证桥接。若直接在 `commonMain` 引入会导致跨平台编译崩溃。
2. **认证状态契约模型（UiState）的多平台下沉与向后兼容**：`AuthUiState` 与 `UserDialogType` 作为认证大厅与账户设置的核心数据契约，包含大量表单校验计算属性（`emailError`、`passwordError`、`confirmPasswordError`）与弹窗类型枚举。必须实现 100% 平台中立且对 Android 宿主调用方零破坏。

---

## 二、避坑复盘对照表

| 坑是什么 | 怎么避 | 相关工具 / 文件 | 统一原则 |
| :--- | :--- | :--- | :--- |
| **1. 宿主专有身份验证 SDK 跨平台污染**：将依赖 Android 运行时的 Google Play Auth、AndroidX Credentials 或 Supabase Compose Auth 放入 `commonMain` 导致非 Android 目标元数据编译彻底崩溃。 | 严格将所有第三方身份验证 SDK、Google Client ID 配置与平台注入隔离在 `androidMain` 源集中，`commonMain` 仅依赖 `:core:domain`、`:core:designsystem`、`:core:ui` 与标准 Compose 图元。 | `feature/user/build.gradle.kts` | **鉴权引擎平台解耦公理**：第三方身份生态高度依赖宿主 OS 运行时，底层实现坚决隔离在宿主源集，跨平台层仅保留纯数据契约与中立接口。 |
| **2. 认证状态契约下沉导致命名空间混乱**：抽离 `AuthUiState` 与 `UserDialogType` 时变更包路径，破坏已有视图与 ViewModel 的绑定。 | 保持原有命名空间 `com.jian.nemo.feature.user` 绝对恒定，数据模型所有字段类型、默认初始值与表单验证计算属性 100% 镜像下沉。 | `AuthUiState.kt` / `AuthViewModel.kt` | **契约路径恒定原则**：跨平台状态契约模型下沉过程中，包路径与公开方法签名保持原子恒定，保障上层视图消费方零感迁移。 |
| **3. 多平台工程 Hilt 编译器与调试工具配置混乱**：在 KMP 架构中误用非标准 configuration 引入 Hilt 或 Compose Tooling。 | 严格使用 `add("kspAndroid", libs.hilt.compiler)` 限定 Hilt 仅在 Android 目标运行，使用顶层 `add("debugImplementation", ...)` 隔离调试依赖。 | `feature/user/build.gradle.kts` | **工具链平台边界清晰原则**：Android 专有代码生成与调试扩展必须严格绑定特定平台作用域，严禁侵入多平台公共编译链。 |

---

## 三、架构拓扑与沉淀成果

```mermaid
graph TD
    subgraph "feature:user 跨平台架构模型"
        direction TB
        subgraph commonMain ["commonMain (跨平台业务状态契约)"]
            AuthState["AuthUiState (认证状态、表单属性、校验逻辑)"]
            DialogType["UserDialogType (弹窗类型枚举)"]
            PureCompose["跨平台 Compose 图元与协程基础支持"]
        end

        subgraph androidMain ["androidMain (Android 视图与平台认证)"]
            Screens["业务页面: LoginScreen, ProfileScreen, AccountManagementScreen 等"]
            ViewModels["Hilt ViewModel: AuthViewModel"]
            GoogleAuth["Google Play Services Auth / AndroidX Credentials"]
            SupabaseBridge["Supabase Compose Auth 桥接"]
            Components["UI 扩展组件: LoginComponents, AccountManagementDialogs 等"]
        end

        androidMain -->|"消费纯粹业务契约"| commonMain
    end
```

---

## 四、验证基线

1. **跨平台元数据编译**：`:feature:user:compileCommonMainKotlinMetadata` 与全项目 8 个跨平台模块联合元数据编译全部通过。
2. **单元测试与回归**：`:feature:user:testDebugUnitTest --rerun-tasks`（88 个任务全绿）。
3. **整包 Release 构建**：`assembleRelease` 构建成功（613 个构建任务全绿，生成正式 Release APK）。
4. **真实设备运行验证**：Pixel 6 Pro 模拟器（`emulator-5554`）覆盖安装 Release APK，冷启动稳定，个人中心与账户管理列表正常运行，2 张高清截图留存至 `docs/`。
