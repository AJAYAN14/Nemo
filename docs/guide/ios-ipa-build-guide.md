# Nemo iOS 苹果安装包（IPA）自用本地与云端打包权威指南

> **适用场景**：个人日常自用测试、免上架 App Store 安装至个人 iPhone / iPad 设备。  
> **工程现状**：全工程 12 个底层与业务模块 + 1 个 `:shared` 统一聚合模块已 100% 改造就绪，标准的 `iosApp/` Xcode 宿主工程已完整创建，代码已完全满足编译导出 IPA 的全部条件。

---

## 方式一：Mac 本地 Xcode 可视化打包（推荐，最直观）

如果您手边有 Mac 电脑（配备 Xcode 15 或更高版本）：

### 1. 打开项目
在 Mac 上打开项目根目录，双击打开：
`iosApp/iosApp.xcodeproj`

### 2. 绑定个人免费 Apple ID 证书
1. 在 Xcode 左侧导航栏点击顶部的 `iosApp` 蓝圈工程节点；
2. 选择 Targets 中的 **`iosApp`**；
3. 点击顶部标签栏中的 **`Signing & Capabilities`**；
4. 勾选 **`Automatically manage signing`**；
5. 在 **`Team`** 下拉框中，选择您自己的个人 Apple ID（若尚未登录，点击“Add an Account...”输入任意普通 Apple ID 登录即可，无需付费开发者账号）。

### 3. 执行归档打包（Archive）
1. 在 Xcode 顶部正中间的设备选择器中，将目标设备从具体的模拟器切换为 **`Any iOS Device (arm64)`**；
2. 在顶部菜单栏中点击 **`Product` -> `Archive`**；
3. Xcode 会先自动触发运行脚本调用 Gradle 编译生成 `SharedApp.framework`，随后完成 Swift 代码链接与资源打包；
4. 编译完成后，Xcode 会自动弹出 **Organizer（组织者）** 窗口并高亮显示刚生成的 Archive 归档项。

### 4. 导出 IPA 文件
1. 在 Organizer 窗口右侧点击蓝色按钮 **`Distribute App`**；
2. 分发方式选择 **`Custom`**（或直接选择 **`Development`**）；
3. 方式选择 **`Development`**（自用开发测试）并点击 Next；
4. 证书与描述文件选择系统默认自动配置，持续点击 Next；
5. 点击 **`Export`**，选择保存目录（例如桌面）。
6. 您将在指定目录中获得打包完成的 **`Nemo.ipa`**！

---

## 方式二：Mac 终端一键脚本打包（适合极客命令行）

在 Mac 终端中进入 Nemo 项目根目录，直接运行预置的自动化打包脚本：

```bash
chmod +x scripts/build_ios_ipa.sh
./scripts/build_ios_ipa.sh
```

脚本将自动执行：
1. 编译 KMP 框架：`./gradlew :shared:compileKotlinIosArm64`
2. 归档 Xcode 项目：`xcodebuild archive`
3. 导出 Development IPA：`xcodebuild -exportArchive`
4. 编译产物将自动存放在：`build/ios_output/ipa/Nemo.ipa`。

---

## 方式三：GitHub Actions 云端自动构建打包（免 Mac 本地环境）

若您暂无本地 Mac 环境，可通过 GitHub Actions 云端打包：
1. 仓库已预置工作流配置文件：`.github/workflows/ios-build.yml`；
2. 在 GitHub 仓库页面进入 **Actions** 标签；
3. 在左侧选择 **Build iOS IPA (Compose Multiplatform)**；
4. 点击右侧 **Run workflow** -> **Run workflow** 按钮启动云端构建；
5. 构建完成后，在工作流详情页底部的 **Artifacts** 中直接点击下载 **`Nemo-iOS-App`** 压缩包，解压后即为未签名的 `Nemo-unsigned.ipa`。

---

## 三、如何将 IPA 文件安装到 iPhone 设备（自签侧载工具）

导出的 `.ipa` 文件可通过以下任一成熟工具直接安装到您的 iPhone / iPad：

| 工具名称 | 适用操作系统 | 特点与使用方式 |
| :--- | :--- | :--- |
| **爱思助手 (i4Tools)** | Windows / macOS | 极简直装。连接手机，在工具箱中找到“IPA 签名”，输入个人 Apple ID 签名后一键“安装到设备”。 |
| **Sideloadly** | Windows / macOS | 纯净推荐。拖入 `Nemo.ipa`，输入 Apple ID，点击 Start 即可无线/有线部署到手机。 |
| **AltStore** | Windows / macOS + iOS | 支持在手机端通过 WiFi 自动每周静默续签，免重复插线。 |

> [!TIP]
> **首次在 iPhone 打开自签应用提示“不受信任的开发者”解决方法**：  
> 打开 iPhone **设置** -> **通用** -> **VPN 与设备管理** -> 找到您的 Apple ID -> 点击“信任该证书”即可正常打开应用！
