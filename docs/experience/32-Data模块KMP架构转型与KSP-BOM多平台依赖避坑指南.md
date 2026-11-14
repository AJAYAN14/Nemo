# 32-Data模块KMP架构转型与KSP-BOM多平台依赖避坑指南

> **文档性质**：`:core:data` KMP 跨平台改造与依赖注入配置技术总结  
> **更新时间**：2026-11-14  
> **适用模块**：`:core:data`, `build.gradle.kts`, KMP SourceSets

---

## 核心避坑对照表

| 坑是什么 | 怎么避 | 相关工具 / 文件 | 统一原则 |
| :--- | :--- | :--- | :--- |
| **KMP SourceSets 中使用 Platform BOM 导致 Notation 转换失败**：在 `sourceSets.androidMain.dependencies` 中直接使用 `implementation(platform(libs.supabase.bom))` 报错 `Cannot convert provided notation to Dependency`。 | Version Catalog 中各依赖（如 Supabase 各模块）若已显式配置了 `version.ref`，直接声明对应模块即可，无需额外 BOM；若必须引入 BOM，使用 `project.dependencies.platform(...)` 或针对 `androidMainImplementation` 配置。 | `core/data/build.gradle.kts`<br>`gradle/libs.versions.toml` | **依赖确定性与去冗余原则**：Version Catalog 单一源显式指定版本时优先精简多层包装，消除多平台 DSL 语法歧义。 |
| **KMP 模块直接使用 androidImplementation 找不到 Configuration**：在最外层 `dependencies` 尝试使用 `add("androidImplementation", ...)` 报错找不到配置。 | KMP 中 Android Target 的 Configuration 规范命名前缀为 `androidMainImplementation`，KSP 处理器使用 `add("kspAndroid", ...)` 针对性注入。 | `core/data/build.gradle.kts` | **Target 配置命名对齐原则**：多平台 Gradle 构建必须严格对齐 Kotlin Multiplatform 针对 Target 生成的规范 Configuration 名称。 |
| **commonMain 反向依赖平台代码编译死锁**：若将依赖 Room `@Entity` 的 `WordMapper` 盲目移至 `commonMain`，会导致公共元数据编译失败（因为 `commonMain` 不能依赖 `androidMain`）。 | 第一步采用渐进式下沉策略：Room 数据库、DAO、Entity 以及依赖 Entity 的 Mapper、Hilt Module 完整留在 `androidMain`；`commonMain` 仅下沉纯 DTO、配置键与脱敏工具。 | `WordMapper.kt`<br>`WordEntity.kt`<br>`NemoDatabase.kt` | **渐进式下沉与单向拓扑公理**：全平台公共源集必须保持 100% 纯洁与单向依赖，底层持久化框架按平台阶梯平滑解耦。 |
| **数据清洗校验器平台 API 泄漏**：`BackupValidator` 原本直接调用 `android.util.Log` 与 `System.currentTimeMillis()`，阻止其跨平台使用。 | 将日志收拢至 `:core:common` 的跨平台 `NemoLogger`，将时间计算收拢至 `kotlinx.datetime.Clock.System.now().toEpochMilliseconds()`。 | `BackupValidator.kt`<br>`NemoLogger.kt`<br>`kotlinx-datetime` | **跨平台抽象契约公理**：公共工具类必须通过标准跨平台库与项目统一抽象组件实现运行时脱敏，杜绝宿主平台类库泄漏。 |

---

## 阶段复盘与架构收益

1. **构建架构就绪**：`:core:data` 现已支持 `androidTarget` 与 iOS 体系架构（`iosX64`, `iosArm64`, `iosSimulatorArm64`），元数据编译 `compileCommonMainKotlinMetadata` 与单元测试全部绿灯；
2. **纯业务资产沉淀**：`WordDto`、`GrammarDto`、`ContentReportDto`、`GrammarTestQuestionDto`、`PreferencesKeys` 及 `BackupValidator` 全部成功下沉至 `commonMain`，为未来 iOS 客户端接入打下坚实的数据结构底座；
3. **Android 运行零回归**：在真实 Pixel 6 Pro 模拟器上完成了正式 Release APK 的覆盖安装与交互验证，主页数据加载、连续学习热力图、学习卡片流程全部稳定如初。
