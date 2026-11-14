#!/bin/bash
# ==============================================================================
# Nemo iOS 跨平台应用 IPA 一键编译构建脚本
# 适用环境：macOS (配备 Xcode 15+ 与 JDK 17)
# 用途：自用免上架打包导出 Development / Ad-hoc IPA 安装包
# ==============================================================================

set -e

echo "=========================================================="
echo "🚀 开始执行 Nemo iOS (KMP + Compose) 自动化编译流程"
echo "=========================================================="

PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$PROJECT_DIR"

echo "📂 项目工作根目录: $PROJECT_DIR"

# 1. 验证编译前置环境
if ! command -v xcodebuild &> /dev/null; then
    echo "❌ 错误: 未检测到 xcodebuild 命令，请确保在 macOS 上并已安装完整 Xcode。"
    exit 1
fi

# 2. 编译共享多平台 Framework
echo "📦 步骤 1/4: 执行 Gradle 编译 SharedApp.framework..."
./gradlew :shared:compileKotlinIosArm64

# 3. 准备构建输出目录
OUTPUT_DIR="$PROJECT_DIR/build/ios_output"
ARCHIVE_PATH="$OUTPUT_DIR/Nemo.xcarchive"
IPA_PATH="$OUTPUT_DIR/ipa"

mkdir -p "$OUTPUT_DIR"
rm -rf "$ARCHIVE_PATH"
rm -rf "$IPA_PATH"

# 4. 执行 Xcode 归档 (Archive)
echo "🔨 步骤 2/4: 执行 xcodebuild archive 归档项目..."
xcodebuild archive \
    -project "iosApp/iosApp.xcodeproj" \
    -scheme "iosApp" \
    -configuration "Release" \
    -destination "generic/platform=iOS" \
    -archivePath "$ARCHIVE_PATH" \
    CODE_SIGN_STYLE="Automatic" \
    ENABLE_USER_SCRIPT_SANDBOXING="NO"

# 5. 生成导出配置文件
EXPORT_PLIST="$OUTPUT_DIR/ExportOptions.plist"
echo "⚙️ 步骤 3/4: 生成自签导出配置 (Development/Ad-hoc)..."
cat <<EOF > "$EXPORT_PLIST"
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
    <key>method</key>
    <string>development</string>
    <key>compileBitcode</key>
    <false/>
    <key>signingStyle</key>
    <string>automatic</string>
    <key>stripSwiftSymbols</key>
    <true/>
</dict>
</plist>
EOF

# 6. 导出 IPA 安装包
echo "📲 步骤 4/4: 执行 xcodebuild -exportArchive 导出 IPA..."
xcodebuild -exportArchive \
    -archivePath "$ARCHIVE_PATH" \
    -exportPath "$IPA_PATH" \
    -exportOptionsPlist "$EXPORT_PLIST"

echo "=========================================================="
echo "🎉 恭喜！Nemo iOS 安装包 (IPA) 编译成功！"
echo "📁 IPA 输出目录: $IPA_PATH"
echo "📲 您可以使用 AltStore / Sideloadly / 爱思助手直接将 .ipa 安装至 iPhone 设备！"
echo "=========================================================="
