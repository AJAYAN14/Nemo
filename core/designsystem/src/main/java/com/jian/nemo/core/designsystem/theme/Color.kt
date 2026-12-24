package com.jian.nemo.core.designsystem.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// Nemo 品牌语义色彩 (Semantic Colors)
// ============================================================================

val NemoPrimary = Color(0xFF007AFF)          // 主题经典蓝 (浅色规范交互色)
val NemoPrimaryDark = Color(0xFF0A84FF)      // 主题自发光蓝 (深色明度补偿发光色)
val NemoSecondary = Color(0xFF34C759)        // 辅助绿色 (规范绿)
val NemoSecondaryDark = Color(0xFF30D158)    // 辅助绿色 (深色高荧光绿)
val NemoText = Color(0xFF000000)             // 主文本颜色 (规范 Level 1: 100% 对比度)
val NemoTextLight = Color(0xFF8A8A8E)        // 浅文本颜色 (规范 Level 2: 60% 对比度)
val NemoDanger = Color(0xFFFF3B30)           // 危险/错误色 (规范红)
val NemoDangerDark = Color(0xFFFF453A)       // 危险/错误色 (深色自发光红)
val NemoWarning = Color(0xFFFF9500)          // 警告/提示橙 (规范橙)
val NemoWarningDark = Color(0xFFFF9F0A)      // 警告/提示橙 (深色琥珀橙)
val NemoGold = Color(0xFFFFD700)             // 金色/高亮色
val NemoYellow = Color(0xFFFFCC00)           // 系统黄色
val NemoPink = Color(0xFFFF2D55)             // 规范粉红
val NemoNeutralGray = Color(0xFF8E8E93)      // 中性灰基准 (Dynamic Color Spec 规范)
val NemoInputFillLight = Color(0x1F787880)   // 输入框微填充 (tertiarySystemFill: 12% 动态灰)
val NemoInputFillDark = Color(0x3D787880)    // 输入框微填充 (tertiarySystemFill: 24% 动态灰)

// ColorScheme 容器与对应前景配色 (Light)
val NemoPrimaryContainerLight = Color(0xFFE5F1FF)
val NemoOnPrimaryContainerLight = Color(0xFF004CB3)
val NemoSecondaryContainerLight = Color(0xFFDDF5E3)
val NemoOnSecondaryContainerLight = Color(0xFF0F5A24)
val NemoOnTertiaryContainerLight = Color(0xFF3C3C43)
val NemoErrorContainerLight = Color(0xFFFFE5E5)
val NemoOnErrorContainerLight = Color(0xFF991B1B)
val NemoSurfaceContainerLowLight = Color(0xFFF7F7FA)

// ColorScheme 容器与对应前景配色 (Dark)
val NemoPrimaryContainerDark = Color(0xFF00408A)
val NemoOnPrimaryContainerDark = Color(0xFFB3D9FF)
val NemoOnSecondaryDark = Color(0xFF003912)
val NemoSecondaryContainerDark = Color(0xFF135324)
val NemoOnSecondaryContainerDark = Color(0xFF82F79E)
val NemoOnTertiaryContainerDark = Color(0xFFEBEBF5)
val NemoOnErrorDark = Color(0xFF4A0002)
val NemoErrorContainerDark = Color(0xFF801015)
val NemoOnErrorContainerDark = Color(0xFFFFD4D4)
val NemoSurfaceContainerLowDark = Color(0xFF141416)
val NemoBottomBarContainerDark = Color(0xFF121212)
val NemoBottomBarContainerLight = Color(0xFFFAFAFA)
val NemoBottomBarInactiveLight = Color(0xFF49454F)
val NemoBottomBarInactiveDark = Color(0xFFC4C7C5)

// 学习稳定性与热力图分桶配色 (统一收纳)
const val StabilityEarlyHex = "#EF4444"
const val StabilityDevelopingHex = "#3B82F6"
const val StabilityMatureHex = "#22C55E"
const val StabilityExpertHex = "#8B5CF6"
val StabilityEarly = Color(0xFFEF4444)
val StabilityDeveloping = Color(0xFF3B82F6)
val StabilityMature = Color(0xFF22C55E)
val StabilityExpert = Color(0xFF8B5CF6)
val HeatmapSubtleTextDark = Color(0xFF8B949E)
val HeatmapSubtleTextLight = Color(0xFF64748B)

// 粒子特效调色板 (Konfetti 统一管理)
val NemoKonfettiColors = listOf(
    0xFFF59E0B.toInt(), // 暖金
    0xFF8B5CF6.toInt(), // 浅紫
    0xFFF43F5E.toInt(), // 蔷薇红
    0xFFEC4899.toInt(), // 浅粉
    0xFF3B82F6.toInt(), // 蔚蓝
    0xFFF97316.toInt(), // 橙金
    0xFF10B981.toInt()  // 翡翠青
)

/**
 * 将 Compose Color 转换为十六进制颜色字符串 (#RRGGBB)
 */
fun Color.toHex(): String {
    val r = (red * 255).toInt().coerceIn(0, 255)
    val g = (green * 255).toInt().coerceIn(0, 255)
    val b = (blue * 255).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}


// 测试结算页配色规范
object TestResultPalette {
    val CorrectCardBgDark = NemoSecondaryContainerDark
    val CorrectCardBgLight = NemoSecondaryContainerLight
    val CorrectCardContentDark = NemoOnSecondaryContainerDark
    val CorrectCardContentLight = NemoOnSecondaryContainerLight

    val WrongCardBgDark = NemoErrorContainerDark
    val WrongCardBgLight = NemoErrorContainerLight
    val WrongCardContentDark = NemoOnErrorContainerDark
    val WrongCardContentLight = NemoOnErrorContainerLight

    val TimeCardBgDark = Color(0xFF3E1E00)
    val TimeCardBgLight = Color(0xFFFFF0D6)
    val TimeCardContentDark = NemoWarningDark
    val TimeCardContentLight = Color(0xFF8A4600)

    val DistributionCardBgDark = Color(0xFF1C1C1E)
    val DistributionCardBgLight = Color(0xFFFFFFFF)
    val DistributionTitleDark = Color(0xFFFFFFFF)
    val DistributionTitleLight = Color(0xFF000000)

    val WordAccentDark = Color(0xFF0A84FF)
    val WordAccentLight = Color(0xFF007AFF)
    val GrammarAccentDark = Color(0xFFBF5AF2)
    val GrammarAccentLight = Color(0xFFAF52DE)
    val SecondaryTextDark = NemoNeutralGray
    val SecondaryTextLight = NemoTextLight
    val DividerDark = Color(0xFF38383A)
    val DividerLight = Color(0xFFC6C6C8)

    val CardBorderSideLight = Color(0xFFD1D1D6)
    val CardBorderSideDark = Color(0xFF3A3A3C)
    val CardBorderBottomLight = Color(0xFFAEAEB2)
    val CardBorderBottomDark = Color(0xFF636366)
    val BadgeSurfaceLight = Color(0xFFF2F2F7)
    val BadgeSurfaceDark = Color(0xFF1C1C1E)
    val BadgeTextLight = Color(0xFF6C6C70)
    val BadgeTextDark = Color(0xFF98989D)
    val ProgressTrackLight = Color(0xFFE5E5EA)
    val ProgressTrackDark = Color(0xFF2C2C2E)
    val ContentWordTrackLight = NemoPrimary
    val ContentWordTrackDark = NemoPrimaryDark
    val ContentGrammarTrackLight = Color(0xFFB8DAFF)
    val ContentGrammarTrackDark = Color(0xFF1F4D85)
}

// ==============================================
// 主题接口定义
// ==============================================
interface NemoTheme {
    val Background: Color
    val CardBg: Color
    val TitleText: Color
    val DescText: Color
    val IconBg: Color
    val Primary: Color
    val Secondary: Color
    val Tertiary: Color
    val Accent: Color
}

// ==============================================
// 主题 1：陶土棕 (Clay Earth) - 温暖质感
// ==============================================

object ClayTheme : NemoTheme {
    override val Background = Color(0xFFFFF7ED)  // 整体大背景 (淡奶油色) (注意：极浅，仅作背景用)
    override val CardBg = Color(0xFFFFFFFF)      // 卡片背景 (纯白)
    override val TitleText = Color(0xFF44403C)   // 标题文字 (深灰褐)
    override val DescText = Color(0xFF78716C)    // 副标题/描述文字 (中灰褐)
    override val IconBg = Color(0xFFFFEDD5)      // 图标背景圆圈 (淡橙色)
    
    override val Primary = Color(0xFFEA580C)     // 主色调 (深焦糖色)
    override val Secondary = Color(0xFFD97706)   // 辅助色 (琥珀金)
    override val Tertiary = Color(0xFFEF4444)    // 点缀色 (柔红)
    
    override val Accent = Color(0xFFF97316)      // 选中状态边框/指示器 (活力橙)
}

// ==============================================
// 主题 2：蔷薇粉 (Rose Quartz) - 温婉优雅
// ==============================================

object RoseTheme : NemoTheme {
    override val Background = Color(0xFFFFF1F2)  // 整体大背景 (极淡粉白) (注意：极浅，仅作背景用)
    override val CardBg = Color(0xFFFFFFFF)      // 卡片背景 (纯白)
    override val TitleText = Color(0xFF1E293B)   // 标题文字 (深蓝灰)
    override val DescText = Color(0xFF64748B)    // 副标题/描述文字 (中蓝灰)
    override val IconBg = Color(0xFFFFE4E6)      // 图标背景圆圈 (淡玫瑰色)
    
    override val Primary = Color(0xFFF43F5E)     // 主色调 (玫瑰红)
    override val Secondary = Color(0xFFEC4899)   // 辅助色 (亮粉色)
    override val Tertiary = Color(0xFFF87171)    // 点缀色 (珊瑚红)
    
    override val Accent = Color(0xFFFB7185)      // 选中状态边框/指示器 (柔粉色)
}

// ==============================================
// 主题 3：海洋蓝 (Ocean Blue) - 沉稳智慧
// ==============================================
object OceanTheme : NemoTheme {
    override val Background = Color(0xFFF0F9FF)  // 整体大背景 (天青白)
    override val CardBg = Color(0xFFFFFFFF)      // 卡片背景 (纯白)
    override val TitleText = Color(0xFF0C4A6E)   // 标题文字 (深海蓝)
    override val DescText = Color(0xFF0369A1)    // 副标题/描述文字 (中海蓝)
    override val IconBg = Color(0xFFE0F2FE)      // 图标背景圆圈 (浅天蓝)
    
    override val Primary = Color(0xFF0284C7)     // 主色调 (海洋蓝)
    override val Secondary = Color(0xFF38BDF8)   // 辅助色 (天空蓝)
    override val Tertiary = Color(0xFF0EA5E9)    // 点缀色 (亮天蓝)
    
    override val Accent = Color(0xFF0284C7)      // 选中状态边框/指示器 (海洋蓝)
}

// ==============================================
// 主题 4：森林绿 (Forest Green) - 生机勃勃
// ==============================================
object ForestTheme : NemoTheme {
    override val Background = Color(0xFFF0FDF4)  // 整体大背景 (薄荷白)
    override val CardBg = Color(0xFFFFFFFF)      // 卡片背景 (纯白)
    override val TitleText = Color(0xFF14532D)   // 标题文字 (深森林绿)
    override val DescText = Color(0xFF15803D)    // 副标题/描述文字 (中绿)
    override val IconBg = Color(0xFFDCFCE7)      // 图标背景圆圈 (嫩绿)
    
    override val Primary = Color(0xFF16A34A)     // 主色调 (翠绿)
    override val Secondary = Color(0xFF4ADE80)   // 辅助色 (草绿)
    override val Tertiary = Color(0xFF22C55E)    // 点缀色 (亮绿)
    
    override val Accent = Color(0xFF16A34A)      // 选中状态边框/指示器 (翠绿)
}

// ==============================================
// 主题 5：薰衣草紫 (Lavender) - 优雅神秘
// ==============================================
object LavenderTheme : NemoTheme {
    override val Background = Color(0xFFF5F3FF)  // 整体大背景 (淡紫白)
    override val CardBg = Color(0xFFFFFFFF)      // 卡片背景 (纯白)
    override val TitleText = Color(0xFF4C1D95)   // 标题文字 (深紫)
    override val DescText = Color(0xFF6D28D9)    // 副标题/描述文字 (中紫)
    override val IconBg = Color(0xFFEDE9FE)      // 图标背景圆圈 (浅紫)
    
    override val Primary = Color(0xFF7C3AED)     // 主色调 (紫罗兰)
    override val Secondary = Color(0xFFA78BFA)   // 辅助色 (淡紫)
    override val Tertiary = Color(0xFF8B5CF6)    // 点缀色 (亮紫)
    
    override val Accent = Color(0xFF7C3AED)      // 选中状态边框/指示器 (紫罗兰)
}

// 容器与表面语义 (对齐 Dynamic Color System 规范 Level 0 ~ Level 3)
val NemoSurfaceBackground = Color(0xFFF2F2F7)       // 语义化页面背景 (Level 0: 微暖浅灰沉底)
val NemoSurfaceCard = Color(0xFFFFFFFF)             // 语义化卡片容器 (Level 1: 绝对纯白上浮)
val NemoSurfaceSubcard = Color(0xFFE5E5EA)          // 语义化二级表面 (Level 2: 下凹微灰)
val NemoSurfaceElevated = Color(0xFFD1D1D6)         // 语义化三级表面 (Level 3: 激活态/微型部件)
val NemoSurfaceBorder = Color(0xFFC6C6C8)           // 语义化边框/分割线 (规范标准发丝线)

val NemoSurfaceBackgroundDark = Color(0xFF000000)   // 深色页面背景 (Level 0: OLED 纯黑 0% 亮度)
val NemoSurfaceCardDark = Color(0xFF1C1C1E)         // 深色卡片容器 (Level 1: 深石板灰 ~11% 亮度)
val NemoSurfaceSubcardDark = Color(0xFF2C2C2E)      // 深色二级表面 (Level 2: 浮动石板灰 ~17% 亮度)
val NemoSurfaceElevatedDark = Color(0xFF3A3A3C)     // 深色三级表面 (Level 3: 高亮浮层/激活态 ~23% 亮度)
val NemoSurfaceBorderDark = Color(0xFF38383A)       // 深色边框/分割线 (规范微光灰)

// 主题外观预览机身色值
val ThemePreviewDeviceBgLight = Color(0xFFF0F2F7)
val ThemePreviewDeviceBgDark = Color(0xFF1A1A1F)
val ThemePreviewIslandLight = Color(0xFF1F1F24)
val ThemePreviewCardDark = Color(0xFF2E2E38)
val ThemePreviewRowDark = Color(0xFF26262E)

// Rating Guide Screen (HTML restore)
val RatingGuideTitleText = Color(0xFF0F172A)
val RatingGuideCoreText = Color(0xFF475569)
val RatingGuideBodyText = Color(0xFF334155)

val RatingGuideBadgeRoseText = Color(0xFFE11D48)
val RatingGuideBadgeRoseBg = Color(0xFFFFE4E6)
val RatingGuideBadgeRoseTextDark = Color(0xFFFDA4AF)
val RatingGuideBadgeRoseBgDark = Color(0xFF4C0519)
val RatingGuideBadgeOrangeText = Color(0xFFEA580C)
val RatingGuideBadgeOrangeBg = Color(0xFFFFEDD5)
val RatingGuideBadgeOrangeTextDark = Color(0xFFFDBA74)
val RatingGuideBadgeOrangeBgDark = Color(0xFF7C2D12)
val RatingGuideBadgeBlueText = Color(0xFF2563EB)
val RatingGuideBadgeBlueBg = Color(0xFFDBEAFE)
val RatingGuideBadgeBlueTextDark = Color(0xFF93C5FD)
val RatingGuideBadgeBlueBgDark = Color(0xFF1E3A8A)
val RatingGuideBadgeEmeraldText = Color(0xFF059669)
val RatingGuideBadgeEmeraldBg = Color(0xFFD1FAE5)
val RatingGuideBadgeEmeraldTextDark = Color(0xFF6EE7B7)
val RatingGuideBadgeEmeraldBgDark = Color(0xFF064E3B)

val RatingGuideAdviceBg = Color(0xFFEEF2FF)
val RatingGuideAdviceText = Color(0xFF4338CA)

val RatingGuidePrimaryButton = Color(0xFF4F46E5)

// ============================================================================
// 弃用别名 (Legacy Aliases) - 用于维持向后兼容性
// ============================================================================

@Deprecated("Use NemoSurfaceBackground", ReplaceWith("NemoSurfaceBackground"))
val LearningScreenBackground = NemoSurfaceBackground
@Deprecated("Use NemoSurfaceBackground", ReplaceWith("NemoSurfaceBackground"))
val TestScreenBg = NemoSurfaceBackground

@Deprecated("Use NemoSurfaceCard", ReplaceWith("NemoSurfaceCard"))
val LearningCardBackground = NemoSurfaceCard
@Deprecated("Use NemoSurfaceCard", ReplaceWith("NemoSurfaceCard"))
val TestCardBg = NemoSurfaceCard

@Deprecated("Use NemoPrimary", ReplaceWith("NemoPrimary"))
val TestPrimary = NemoPrimary
@Deprecated("Use NemoText", ReplaceWith("NemoText"))
val TestText = NemoText

@Deprecated("Use Color(0xFFE6F0FF)")
val NemoBlueLight = Color(0xFFE6F0FF)
@Deprecated("Use NemoSurfaceBorder", ReplaceWith("NemoSurfaceBorder"))
val NemoBorderColor = NemoSurfaceBorder
@Deprecated("Use NemoPrimary", ReplaceWith("NemoPrimary"))
val NemoBlue = NemoPrimary

// 标准化语义色彩定义
val NemoOrange = SystemColors.Orange
val NemoTeal = SystemColors.Teal
val NemoPurple = SystemColors.Purple
val NemoIndigo = SystemColors.Indigo
val NemoRed = SystemColors.Red
val NemoCyan = SystemColors.Cyan

@Deprecated("Use NemoSurfaceBackgroundDark", ReplaceWith("NemoSurfaceBackgroundDark"))
val LearningScreenBackgroundDark = NemoSurfaceBackgroundDark
@Deprecated("Use NemoSurfaceCardDark", ReplaceWith("NemoSurfaceCardDark"))
val LearningCardBackgroundDark = NemoSurfaceCardDark

@Deprecated("Use NemoSecondary", ReplaceWith("NemoSecondary"))
val NemoGreen = NemoSecondary

// Chart 色彩别名 (重定向至 ChartColors 对象)
@Deprecated("Use ChartColors.FreshRed", ReplaceWith("ChartColors.FreshRed"))
val FreshRed = ChartColors.FreshRed
@Deprecated("Use ChartColors.FreshBlue", ReplaceWith("ChartColors.FreshBlue"))
val FreshBlue = ChartColors.FreshBlue
@Deprecated("Use ChartColors.FreshGreen", ReplaceWith("ChartColors.FreshGreen"))
val FreshGreen = ChartColors.FreshGreen


// ============================================================================
// 辅助色彩 (Utility Colors)
// ============================================================================

// 图表色彩规范
object ChartColors {
    val FreshRed = Color(0xFFEF5350)
    val FreshPink = Color(0xFFEC407A)
    val FreshPurple = Color(0xFFAB47BC)
    val FreshBlue = Color(0xFF42A5F5)
    val FreshTeal = Color(0xFF26A69A)
    val FreshGreen = Color(0xFF66BB6A)
    val FreshLime = Color(0xFF9CCC65)
    val FreshYellow = Color(0xFFFFCA28)
    val FreshOrange = Color(0xFFFFA726)
}

// 系统动态色彩规范
object SystemColors {
    val Red = Color(0xFFFF3B30)
    val Orange = Color(0xFFFF9500)
    val Green = Color(0xFF34C759)
    val Teal = Color(0xFF30B0C7)
    val Blue = Color(0xFF007AFF)
    val Indigo = Color(0xFF5856D6)
    val Purple = Color(0xFFAF52DE)
    val Gray = Color(0xFF8E8E93)
    val Cyan = Color(0xFF32ADE6)
    val Pink = Color(0xFFFF2D55)
    val Yellow = Color(0xFFFFCC00)
    val Mint = Color(0xFF00C7BE)
    val Brown = Color(0xFFA2845E)

    // 深色模式变体
    val RedDark = Color(0xFFFF453A)
    val OrangeDark = Color(0xFFFF9F0A)
    val GreenDark = Color(0xFF30D158)
    val TealDark = Color(0xFF40C8E0)
    val BlueDark = Color(0xFF0A84FF)
    val IndigoDark = Color(0xFF5E5CE6)
    val PurpleDark = Color(0xFFBF5AF2)
    val GrayDark = Color(0xFF98989D)
    val CyanDark = Color(0xFF64D2FF)
    val PinkDark = Color(0xFFFF375F)
    val YellowDark = Color(0xFFFFD60A)
    val MintDark = Color(0xFF66D4CF)
    val BrownDark = Color(0xFFAC8E68)
}

object NemoVibrantThemeColors {
    val ElectricBlue = Color(0xFF1EA5FC)
    val TiffanyCyan = Color(0xFF5BEAD9)
    val AppleGreen = Color(0xFF80E220)
    val NeonLime = Color(0xFFDFF81E)
    val CanaryYellow = Color(0xFFFFDA3A)
    val BrightOrange = Color(0xFFFD820B)
    val PureOrange = Color(0xFFFC4E12)
    val NeonRed = Color(0xFFFB212F)
    val HibiscusMagenta = Color(0xFFFB0049)
    val DragonFruitPink = Color(0xFFF12E6D)
    val ElectricPurple = Color(0xFF8962F8)
}

// ============================================================================
// 专项训练与词性分类调色盘单源映射 (Single Source of Truth)
// 严格对齐 docs/design/color-palette 系统动态色彩与深浅模式规范
// ============================================================================
object NemoCategoryTheme {
    /**
     * 获取分类 ID 对应的单一标准调色盘色彩
     */
    fun getCategoryColor(categoryId: String?, isDark: Boolean = false): Color {
        return when (categoryId?.lowercase()?.trim()) {
            "verb" -> if (isDark) SystemColors.GreenDark else SystemColors.Green
            "noun" -> if (isDark) SystemColors.BlueDark else SystemColors.Blue
            "adj" -> if (isDark) SystemColors.OrangeDark else SystemColors.Orange
            "adv" -> if (isDark) SystemColors.TealDark else SystemColors.Teal
            "rentai" -> if (isDark) SystemColors.IndigoDark else SystemColors.Indigo
            "conj" -> if (isDark) SystemColors.PurpleDark else SystemColors.Purple
            "particle" -> if (isDark) SystemColors.CyanDark else SystemColors.Cyan
            "kata" -> if (isDark) SystemColors.OrangeDark else SystemColors.Orange
            "prefix" -> if (isDark) SystemColors.RedDark else SystemColors.Red
            "suffix" -> if (isDark) SystemColors.MintDark else SystemColors.Mint
            "expression" -> if (isDark) SystemColors.YellowDark else SystemColors.Yellow
            "exclam" -> if (isDark) SystemColors.PinkDark else SystemColors.Pink
            else -> if (isDark) NemoPrimaryDark else NemoPrimary
        }
    }

    /**
     * 获取词性字符串对应的单一标准调色盘色彩 (回退机制)
     */
    fun getPosColor(pos: String?, isDark: Boolean = false): Color {
        if (pos == null) return if (isDark) NemoPrimaryDark else NemoPrimary
        val p = pos.trim()
        return when {
            p.contains("动词") || p.endsWith("动") -> if (isDark) SystemColors.GreenDark else SystemColors.Green
            p.contains("名词") || p == "名" -> if (isDark) SystemColors.BlueDark else SystemColors.Blue
            p.contains("形容词") || p.contains("形动") -> if (isDark) SystemColors.OrangeDark else SystemColors.Orange
            p.contains("副词") || p == "副" -> if (isDark) SystemColors.TealDark else SystemColors.Teal
            p.contains("连体") -> if (isDark) SystemColors.IndigoDark else SystemColors.Indigo
            p.contains("接续") -> if (isDark) SystemColors.PurpleDark else SystemColors.Purple
            p.contains("助词") || p.contains("固定") || p.contains("句") -> if (isDark) SystemColors.CyanDark else SystemColors.Cyan
            p.contains("外来") || p.contains("片假名") -> if (isDark) SystemColors.OrangeDark else SystemColors.Orange
            p.contains("前缀") || p.contains("接头") -> if (isDark) SystemColors.RedDark else SystemColors.Red
            p.contains("后缀") || p.contains("接尾") -> if (isDark) SystemColors.MintDark else SystemColors.Mint
            p.contains("敬语") || p.contains("表达") || p.contains("熟语") || p.contains("惯用") -> if (isDark) SystemColors.YellowDark else SystemColors.Yellow
            p.contains("感叹") || p.contains("叹") || p.contains("声") || p.contains("态") -> if (isDark) SystemColors.PinkDark else SystemColors.Pink
            else -> if (isDark) NemoPrimaryDark else NemoPrimary
        }
    }
}


// ============================================================================
// 词性分类色彩 (Category Colors)
// ============================================================================
object NemoCategoryColors {
    // 浅色模式 (Premium Pastel System)
    val CardVerbBgLight = Color(0xFFF0F7FF)     // Azure Blue (更通透)
    val CardVerbTextLight = Color(0xFF007AFF)    // 高对比活力蓝
    val CardAdjIBgLight = Color(0xFFF2FBF2)      // Emerald Soft
    val CardAdjITextLight = Color(0xFF34C759)     // Vibrant Green
    val CardAdjNaBgLight = Color(0xFFFFF7EB)     // Soft Peach
    val CardAdjNaTextLight = Color(0xFFFF9500)    // 琥珀暖橙
    val CardNounBgLight = Color(0xFFF9F5FF)      // Lavender Mist
    val CardNounTextLight = Color(0xFF5856D6)     // 优雅靛紫
    val CardAdvBgLight = Color(0xFFF0FAF9)       // Mint Water
    val CardAdvTextLight = Color(0xFF00C7BE)      // 清爽薄荷青
    val CardRentaiBgLight = Color(0xFFF0F9FF)    // Sky Blue Mist (更清爽的蓝)
    val CardRentaiTextLight = Color(0xFF0EA5E9)    // Sky Blue 500
    val CardConjBgLight = Color(0xFFFEFBE8)      // Lemon Chiffon
    val CardConjTextLight = Color(0xFFEAB308)     // Modern Gold
    val CardFixBgLight = Color(0xFFEEF2FF)       // Indigo Wash (柔和靛蓝)
    val CardFixTextLight = Color(0xFF6366F1)      // Indigo 500
    val CardKataBgLight = Color(0xFFFFF5F7)      // Rose Quartz
    val CardKataTextLight = Color(0xFFFF2D55)     // Premium Pink
    val CardIdiomBgLight = Color(0xFFFFF2F2)     // Ruby Blush
    val CardIdiomTextLight = Color(0xFFFF3B30)    // System Red
    val CardKeigoBgLight = Color(0xFFFEF7E6)     // Sand Gold
    val CardKeigoTextLight = Color(0xFFD97706)     // Amber 600
    val CardSoundBgLight = Color(0xFFFBFCF0)     // Lime Fizz
    val CardSoundTextLight = Color(0xFF65A30D)     // Lime 600

    // 深色模式 (Subtle Glow System)
    val CardVerbBgDark = Color(0xFF071A2E)
    val CardVerbTextDark = Color(0xFF64B5F6)
    val CardAdjIBgDark = Color(0xFF091E0F)
    val CardAdjITextDark = Color(0xFF81C784)
    val CardAdjNaBgDark = Color(0xFF2E1A05)
    val CardAdjNaTextDark = Color(0xFFFFB74D)
    val CardNounBgDark = Color(0xFF1A0B2E)
    val CardNounTextDark = Color(0xFFBA68C8)
    val CardAdvBgDark = Color(0xFF051B18)
    val CardAdvTextDark = Color(0xFF4DB6AC)
    val CardRentaiBgDark = Color(0xFF082F49)
    val CardRentaiTextDark = Color(0xFF38BDF8)
    val CardConjBgDark = Color(0xFF1E1605)
    val CardConjTextDark = Color(0xFFFFD54F)
    val CardFixBgDark = Color(0xFF1E1B4B)
    val CardFixTextDark = Color(0xFF818CF8)
    val CardKataBgDark = Color(0xFF1E070F)
    val CardKataTextDark = Color(0xFFF48FB1)
    val CardIdiomBgDark = Color(0xFF240606)
    val CardIdiomTextDark = Color(0xFFE57373)
    val CardKeigoBgDark = Color(0xFF1E1405)
    val CardKeigoTextDark = Color(0xFFFFB74D)
    val CardSoundBgDark = Color(0xFF1A1E05)
    val CardSoundTextDark = Color(0xFFDCE775)
}

// ============================================================================
// 中性色板 (Neutral Palette - Tailwind-like)
// ============================================================================
object NemoNeutrals {
    val Gray50 = Color(0xFFF9FAFB)
    val Gray100 = Color(0xFFF3F4F6)
    val Gray200 = Color(0xFFE5E7EB)
    val Gray300 = Color(0xFFD1D5DB)
    val Gray400 = Color(0xFF9CA3AF)
    val Gray500 = Color(0xFF6B7280)
    val Gray600 = Color(0xFF4B5563)
    val Gray700 = Color(0xFF374151)
    val Gray800 = Color(0xFF1F2937)
    val Gray900 = Color(0xFF111827)

    // Dark Mode Specific Texts
    val DarkTextPrimary = Color(0xFFE6E1E5)
    val DarkTextSecondary = Color(0xFFCAC4D0)

    // Accents
    val Blue600 = Color(0xFF2563EB)
}

// ============================================================================
// Bento UI 专供色彩 (HTML 原型)
// ============================================================================
object BentoColors {
    val BgBase = Color(0xFFF1F5F9)         // 极其柔和的灰蓝色背景
    val Surface = Color(0xFFFFFFFF)        // 纯白便当盒卡片

    val Primary = Color(0xFFF97316)        // 元气橙/珊瑚橘 - 充满活力的主色调
    val PrimaryHover = Color(0xFFEA580C)
    val PrimaryLight = Color(0xFFFFEDD5)
    
    val GrammarPrimary = Color(0xFF059669) // 翠绿色，语法模式主题色
    val GrammarPrimaryLight = Color(0xFFD1FAE5)

    val TextMain = Color(0xFF0F172A)       // 深石板黑
    val TextSub = Color(0xFF64748B)
    val TextMuted = Color(0xFF94A3B8)

    // 功能点缀色
    val AccentBlue = Color(0xFF3B82F6)
    val AccentGreen = Color(0xFF10B981)
    val AccentOrange = Color(0xFFF59E0B)
    val AccentPurple = Color(0xFF8B5CF6)
    
    // 图标特定背景色
    val IconBgOrange = Color(0xFFFFF7ED)
    val IconBgGreen = Color(0xFFECFDF5)
    val IconBgBlue = Color(0xFFEFF6FF)
    val IconBgPurple = Color(0xFFF5F3FF)

    // 分段控件深色表面
    val SegmentTrackDark = Color(0xFF121214)
    val SegmentThumbDark = Color(0xFF55555A)
}


// ============================================================================
// Flat UI 经典配色 (用于动效还原)
// ============================================================================
object FlatUiColors {
    val Blue = Color(0xFF3498DB)
    val Green = Color(0xFF2ECC71)
    val Red = Color(0xFFE74C3C)
    val Purple = Color(0xFF9B59B6)
    val Yellow = Color(0xFFF1C40F)
    val Orange = Color(0xFFE67E22)
    val Dark = Color(0xFF34495E)
    val Background = Color(0xFFECF0F1)
}

// ============================================================================
// 卡片配对与测验色板 (Card Matching Palette)
// ============================================================================
object CardMatchingPalette {
    val PairLight = listOf(
        Color(0xFFF97316), // 珊瑚橙
        Color(0xFF10B981), // 翡翠绿
        Color(0xFF3B82F6), // 湛蓝
        Color(0xFFF59E0B), // 琥珀黄
        Color(0xFF8B5CF6), // 亮紫
        Color(0xFF06B6D4), // 青空蓝
        Color(0xFFEC4899), // 玫瑰粉
        Color(0xFF14B8A6)  // 绿松石
    )

    val PairDark = listOf(
        Color(0xFFFB923C), // 珊瑚橙
        Color(0xFF34D399), // 翡翠绿
        Color(0xFF60A5FA), // 湛蓝
        Color(0xFFFBBF24), // 琥珀黄
        Color(0xFFA78BFA), // 亮紫
        Color(0xFF22D3EE), // 青空蓝
        Color(0xFFF472B6), // 玫瑰粉
        Color(0xFF2DD4BF)  // 绿松石
    )
}

// ============================================================================
// 表达与惯用句分类色板 (Expression Category Palette)
// ============================================================================
object ExpressionCategoryPalette {
    val OrangeLight = Color(0xFFFF6B4A)
    val EmeraldLight = Color(0xFF10B981)
    val PinkLight = Color(0xFFEC4899)
    val CyanLight = Color(0xFF06B6D4)
    val AmberLight = Color(0xFFF59E0B)
    val PurpleLight = Color(0xFFA855F7)

    val OrangeDark = Color(0xFFFF8A65)
    val EmeraldDark = Color(0xFF34D399)
    val PinkDark = Color(0xFFF472B6)
    val CyanDark = Color(0xFF22D3EE)
    val AmberDark = Color(0xFFFBBF24)
    val PurpleDark = Color(0xFFC084FC)
}


// ============================================================================
// 排序测验色板 (Sorting Quiz Palette)
// ============================================================================
object SortingPalette {
    val MacaronColors = listOf(
        Color(0xFF818CF8),
        Color(0xFFF472B6),
        Color(0xFFFBBF24),
        Color(0xFF34D399),
        Color(0xFF22D3EE),
        Color(0xFFA78BFA)
    )

    val BackgroundGradientLight = Color(0xFFF5F8FF)
    val ContainerBgLight = Color(0xFFE0E7FF)
    val ContainerBorderLight = Color(0xFFCBD5E1)
    val PlaceholderText = Color(0xFF312E81)
    val OptionsTrayBgLight = Color(0xFFF8FAFF)
}


// ============================================================================
// 统计与活动环色板 (Statistics & Activity Rings Palette)
// 严格对齐 docs/design/color-palette 系统动态色彩与层级背景规范
// ============================================================================
object ActivityRingPalette {
    val MovePink = Color(0xFFFF2D55)          // 系统粉 (System Pink: 浅色 #FF2D55)
    val MovePinkDark = Color(0xFFFF375F)      // 系统粉 (System Pink: 深色 #FF375F)
    val ExerciseGreen = Color(0xFF34C759)     // 系统绿 (System Green: 浅色 #34C759)
    val ExerciseGreenDark = Color(0xFF30D158) // 系统绿 (System Green: 深色 #30D158)
    val StandCyan = Color(0xFF32ADE6)         // 系统青蓝 (System Cyan: 浅色 #32ADE6)
    val StandCyanDark = Color(0xFF64D2FF)     // 系统青蓝 (System Cyan: 深色 #64D2FF)
    val SurfaceWarmLight = Color(0xFFF2F2F7)  // 二级内容背景 (SecondarySystemBackground: #F2F2F7)
    val MetricCardBgLight = Color(0xFFF2F2F7) // 单元格内嵌深层次背景 (TertiarySystemGroupedBackground: #F2F2F7)
    val MetricCardBgDark = Color(0xFF2C2C2E)  // 单元格内嵌深层次背景暗色 (TertiarySystemGroupedBackground: #2C2C2E)
}

object HeatmapPalette {
    val Level0 = Color(0xFFF1F5F9)
    val Level1 = Color(0xFF93C5FD)
    val Level2 = Color(0xFF3B82F6)
    val Level3 = Color(0xFF1D4ED8)
    val Level4 = Color(0xFF172554)

    val Level0Dark = Color(0xFF1E2430)
    val Level1Dark = Color(0xFF1E3A8A)
    val Level2Dark = Color(0xFF2563EB)
    val Level3Dark = Color(0xFF60A5FA)
    val Level4Dark = Color(0xFF93C5FD)

    val DotGlowLight = Color(0xFFFFFFFF)
    val DotGlowDark = Color(0xFFEFF6FF)
}

object StatisticsPalette {
    val AlertGold = Color(0xFFFFD60A)        // 系统黄关注色 (System Yellow: 深色/空间 #FFD60A)
    val CompositeOrange = Color(0xFFFF9500)  // 系统橙 (System Orange: 浅色 #FF9500)
    val EarlyRed = Color(0xFFFF3B30)         // 系统红 (System Red: 浅色 #FF3B30)
    val EarlyRedDark = Color(0xFFFF453A)     // 系统红 (System Red: 深色 #FF453A)
    val CompositeOrangeDark = Color(0xFFFF9F0A) // 系统橙 (System Orange: 深色 #FF9F0A)
    val DevelopingBlue = Color(0xFF007AFF)   // 系统蓝 (System Blue: 浅色 #007AFF)
    val DevelopingBlueDark = Color(0xFF0A84FF) // 系统蓝 (System Blue: 深色 #0A84FF)
    val MatureGreen = Color(0xFF34C759)      // 系统绿 (System Green: 浅色 #34C759)
    val MatureGreenDark = Color(0xFF30D158)  // 系统绿 (System Green: 深色 #30D158)
    val ExpertPurple = Color(0xFFAF52DE)     // 系统紫 (System Purple: 浅色 #AF52DE)
    val GrowthAccentGold = Color(0xFFFFCC00) // 系统黄 (System Yellow: 浅色 #FFCC00)

    val EmeraldTextLight = Color(0xFF059669)
    val EmeraldTextDark = Color(0xFF34D399)
    val EmeraldBgLight = Color(0xFFECFDF5)

    val PosterBgDark = Color(0xFF171827)
    val PosterBgLight = Color(0xFFF4F6FA)
    val PosterCardBgDark = Color(0xFF202136)
    val PosterCardSubtleBgDark = Color(0xFF1A1B2D)
    val PosterCardBorderDark = Color(0xFF2E2F48)
    val PosterFlameOrange = Color(0xFFFF7A00)

    val PosterMiniHeatmapDark = listOf(
        Color(0xFF24253A),
        Color(0xFF1E3A8A),
        Color(0xFF2563EB),
        Color(0xFF60A5FA),
        Color(0xFF93C5FD)
    )

    val PosterMiniHeatmapLight = listOf(
        Color(0xFFE2E8F0),
        Color(0xFF93C5FD),
        Color(0xFF3B82F6),
        Color(0xFF1D4ED8),
        Color(0xFF172554)
    )
}

object BrandPalette {
    val GoogleYellow = Color(0xFFFBBC05)
    val GoogleRed = Color(0xFFEA4335)
    val GoogleGreen = Color(0xFF34A853)
    val GoogleBlue = Color(0xFF4285F4)
}

object CaptchaPalette {
    val DarkColors = listOf(
        Color(0xFF60A5FA),
        Color(0xFF34D399),
        Color(0xFFF472B6),
        Color(0xFFFBBF24),
        Color(0xFFA78BFA),
        Color(0xFF38BDF8),
        Color(0xFF4ADE80)
    )

    val LightColors = listOf(
        Color(0xFF1D4ED8),
        Color(0xFF047857),
        Color(0xFFBE185D),
        Color(0xFFB45309),
        Color(0xFF6D28D9),
        Color(0xFF0369A1),
        Color(0xFF15803D)
    )

    val QuestionMarkDark = Color(0xFFF87171)
    val QuestionMarkLight = Color(0xFFDC2626)
    val EqualSignDark = Color(0xFFFBBF24)
    val EqualSignLight = Color(0xFFD97706)
    val OperatorDark = Color(0xFF38BDF8)
    val OperatorLight = Color(0xFF0284C7)

    val BgDark = Color(0xFF1E1E24)
    val BgLight = Color(0xFFEEF2F6)
    val UnfocusedBorderLight = Color(0xFFE2E8F0)
}

object UserPalette {
    val AuthBgDark = Color(0xFF0D0C11)
    val AuthBgLight = Color(0xFFF7F9FC)
    val ProfileSetupBgDark = Color(0xFF100F14)

    val PrimaryGlassTintDark = Color(0xFF2563EB)
    val PrimaryGlassTintLight = Color(0xFF0E68FF)

    val FieldContainerDark = Color(0xFF16151B)
    val FieldBorderSlate = Color(0xFFE2E8F0)
    val SlatePlaceholder = Color(0xFF94A3B8)

    val TextSlate900 = Color(0xFF0F172A)
    val TextSlate800 = Color(0xFF1E293B)
    val TextSlate700 = Color(0xFF334155)
    val TextSlate500 = Color(0xFF64748B)

    val CapsuleTextDark = Color(0xFF7DD3FC)
    val CapsuleTextLight = Color(0xFF2563EB)

    val DialogBodyDark = Color(0xFF8E8E93)
    val DialogBodyLight = Color(0xFF6E6E73)
    val DialogContainerDark = Color(0xFF1C1C1E)
    val DialogBorderDark = Color(0xFF3A3A3C)
    val DialogBorderLight = Color(0xFFC6C6C8)

    val AvatarBorderDark = Color(0xFF1E1D24)
    val PrimaryBtnBgDark = Color(0xFFF4F4F6)
}

object OnboardingPalette {
    val ScreenBgLight = Color(0xFFFFFFFF)
    val ScreenBgDark = Color(0xFF000000)
    val InkPrimaryLight = Color(0xFF141416)
    val InkPrimaryDark = Color(0xFFFFFFFF)
    val InkSecondaryLight = Color(0xFF636366)
    val InkSecondaryDark = Color(0xFF98989D)
    val InkTertiaryLight = Color(0xFFAEAEB2)
    val InkTertiaryDark = Color(0xFF636366)
    val TrackBgLight = Color(0xFFEFEFF4)
    val TrackBgDark = Color(0xFF2C2C2E)
    val DockBgLight = Color(0xFFF4F4F7)
    val DockBgDark = Color(0xFF1C1C1E)
    val DockThumbLight = Color(0xFFFFFFFF)
    val DockThumbDark = Color(0xFF2C2C2E)
    val BackBtnBgLight = Color(0xFFF2F2F7)
    val BackBtnBgDark = Color(0xFF2C2C2E)
    val PrimaryCtaBgLight = Color(0xFF141416)
    val PrimaryCtaBgDark = Color(0xFFFFFFFF)
    val PrimaryCtaTextLight = Color(0xFFFFFFFF)
    val PrimaryCtaTextDark = Color(0xFF141416)

    val AccentProfile = Color(0xFF007AFF)
    val AccentWord = Color(0xFFFF9500)
    val AccentGrammar = Color(0xFF34C759)
    val AccentTime = Color(0xFF00B8B0)
    val AccentShuffle = Color(0xFF22A6D8)

    val TagProfileBgLight = Color(0xFFEBF4FF)
    val TagProfileBgDark = Color(0xFF0E294A)
    val TagWordBgLight = Color(0xFFFFF4E5)
    val TagWordBgDark = Color(0xFF3D2404)
    val TagGrammarBgLight = Color(0xFFEAF9EE)
    val TagGrammarBgDark = Color(0xFF0F331A)
    val TagGrammarTextLight = Color(0xFF28A745)
    val TagGrammarTextDark = Color(0xFF4ADE80)
    val TagTimeBgLight = Color(0xFFE8F8F8)
    val TagTimeBgDark = Color(0xFF0B3230)
    val TagTimeTextLight = Color(0xFF009992)
    val TagTimeTextDark = Color(0xFF5EEAD4)
    val TagShuffleBgLight = Color(0xFFEAF7FC)
    val TagShuffleBgDark = Color(0xFF0C2E3D)
    val TagShuffleTextLight = Color(0xFF1A8BB8)
    val TagShuffleTextDark = Color(0xFF7DD3FC)

    val StickerWhite = Color(0xFFFFFFFF)
    val StickerShadow = Color(0x24141826)
    val StickerWordLight = Color(0xFFFFB84D)
    val StickerWordCream = Color(0xFFFFF7EB)
    val StickerWordPale = Color(0xFFFFE0B2)
    val StickerWordMid = Color(0xFFFFCC80)
    val StickerWordDeep = Color(0xFFFF6B00)
    val StickerWordFlame = Color(0xFFFF7A00)
    val StickerWordGold = Color(0xFFFFD166)
    val StickerWordSpark = Color(0xFFFFB800)
    val StickerWordEye = Color(0xFF5C2D00)
    val StickerGrammarLight = Color(0xFF5CE07D)
    val StickerGrammarDeep = Color(0xFF24A148)
    val StickerGrammarPale = Color(0xFFE6F9EC)
    val StickerTimeMidnight = Color(0xFF1E293B)
    val StickerTimeLate = Color(0xFF0F766E)
    val StickerTimeDawn = Color(0xFF38BDF8)
    val StickerTimeMoon = Color(0xFFFDE047)
    val StickerTimeMint = Color(0xFF99F6E4)
    val StickerTimeSun = Color(0xFFFEF08A)
    val StickerTimeMist = Color(0xFFCCFBF1)
    val StickerTimeSky = Color(0xFFE0F2FE)
    val StickerTimeFace = Color(0xFF78350F)
    val StickerShuffleLight = Color(0xFFBAE6FD)
    val StickerShuffleMid = Color(0xFF7DD3FC)
    val StickerShuffleDeep = Color(0xFF0284C7)

    val KanaStep1Hex = listOf("#1d4ed8", "#3b82f6", "#93c5fd", "#38bdf8")
    val KanaStep2Hex = listOf("#ea580c", "#ff9500", "#fdba74", "#fde047")
    val KanaStep3Hex = listOf("#15803d", "#34c759", "#86efac", "#34d399")
    val KanaStep4Hex = listOf("#0f766e", "#00b8b0", "#5eead4", "#38bdf8")
    val KanaStep5Hex = listOf("#0369a1", "#22a6d8", "#7dd3fc", "#38bdf8")
    val KanaStep6Hex = listOf("#1d4ed8", "#3b82f6", "#93c5fd", "#38bdf8")
}

object SettingsPalette {
    val AboutPaperBgDark = Color(0xFF131722)
    val AboutPaperBgLight = Color(0xFFFAF6EE)
    val AboutLightBeamDark = Color(0xFF38BDF8)
    val AboutNoiseLight = Color(0xFF6B4527)

    val DialogBgDark = Color(0xFF202020)
    val DialogCardBgDark = Color(0xFF2A2A2A)
    val DialogCardBgLight = Color(0xFFF7F8FA)

    val BackupGlassTint = Color(0xFF0088FF)
    val AlgorithmCardBgDark = Color(0xFF1E2028)
    val CyanMint = Color(0xFF00C4B5)
    val CoralRose = Color(0xFFF43F5E)

    val LiquidOrange = Color(0xFFFF8D28)
    val LiquidCyanGradStart = Color(0xFF00C6FF)
    val LiquidBlueGradEnd = Color(0xFF0072FF)
    val LiquidPinkGradStart = Color(0xFFFF2A85)
    val LiquidPurpleGradEnd = Color(0xFF8A2387)
    val LiquidAmberGradStart = Color(0xFFFF8008)
    val LiquidGoldGradEnd = Color(0xFFFFC837)
    val LiquidGreen = Color(0xFF2ECC71)

    val ThemeElectricCyan = Color(0xFF00E5FF)
    val ThemeBrightTeal = Color(0xFF1DE9B6)
    val ThemeBrightOrangeRed = Color(0xFFFF3D00)
    val ThemeAppleGreen = Color(0xFF4CD964)

    val StudioCardBgDark = Color(0xFF13171F)
    val StudioBorderDark = Color(0x2294A3B8)
    val StudioBorderLight = Color(0x140F172A)
}

object AIPalette {
    val DeepSeek = Color(0xFF0E68FF)
    val DeepSeekAlt = Color(0xFF1E88E5)
    val Doubao = Color(0xFF00B4D8)
    val Glm = Color(0xFF3762FF)
    val Kimi = Color(0xFF007AFF)
    val Mimo = Color(0xFFFF6A00)
    val MimoAlt = Color(0xFFFF6700)
    val Qwen = Color(0xFF615CED)
    val ClaudeAmber = Color(0xFFD97706)
    val ClaudeRust = Color(0xFFE05C2B)
    val OpenAI = Color(0xFF10A37F)
    val Gemini = Color(0xFFAF52DE)
    val GeminiAlt = Color(0xFF6E56CF)
    val CustomPurple = Color(0xFF8B5CF6)

    val StudioCardBgDark = Color(0xFF13171F)
    val StudioCardBgLight = Color(0xFFFFFFFF)
    val StudioPillBgDark = Color(0xFF1C222C)
    val StudioPillBgLight = Color(0xFFF1F5F9)
    val StudioInputContainerDark = Color(0xFF141720)
    val StudioInputContainerLight = Color(0xFFF8FAFC)
}

object UiPalette {
    val ShadowLight = Color(0x0D000000)
    val ShadowDark = Color(0x26000000)
    val PureBlack = Color(0xFF000000)
    val PureWhite = Color(0xFFFFFFFF)

    val DialogDarkBg = Color(0xFF1C1C1E)
    val DialogAltDarkBg = Color(0xFF1E1E1E)
    val DialogControlBgDark = Color(0xFF2B2B2E)
    val DialogControlBgLight = Color(0xFFF1F5F9)
    val DialogDarkBorder = Color(0xFF383838)
    val DialogLightBorder = Color(0xFFE2E8F0)
    val DialogSlateTextDark = Color(0xFF94A3B8)
    val DialogSlateTextLight = Color(0xFF64748B)
    val DialogDarkActiveBg = Color(0xFF262626)
    val DialogBlackText = Color(0xFF18181B)
    val DialogBlueTintBgDark = Color(0xFF1E293B)
    val DialogBlueTintBgLight = Color(0xFFEFF6FF)
    val DialogCloseBgLight = NemoSurfaceSubcard
    val DialogCloseBgDark = NemoSurfaceSubcardDark
    val DialogCloseTextLight = Color(0xFF6C6C70)
    val DialogCloseTextDark = Color(0xFFAEAEB2)
    val DialogConfirmGreenLight = SystemColors.Green
    val DialogConfirmGreenDark = SystemColors.GreenDark

    val BonusOrange = Color(0xFFFF5500)
    val BonusWarmBgDark = Color(0xFF332014)
    val BonusWarmBgLight = Color(0xFFFFF1E6)
    val BonusCardBgDark = Color(0xFF202024)
    val BonusAccentCardDark = Color(0xFF2D2520)
    val BonusTrackBgDark = PureBlack
    val BonusTrackBgLight = NemoSurfaceSubcard

    val AvatarInnerBorderDark = Color(0xFF2C2C2E)
    val AvatarSystemBlueLight = Color(0xFF007AFF)
    val AvatarSystemBlueDark = Color(0xFF0A84FF)
    val AvatarSystemGreenLight = Color(0xFF34C759)
    val AvatarSystemGreenDark = Color(0xFF30D158)
    val AvatarSystemPurpleLight = Color(0xFFAF52DE)
    val AvatarSystemPurpleDark = Color(0xFFBF5AF2)
    val AvatarSystemRedLight = Color(0xFFFF3B30)
    val AvatarSystemRedDark = Color(0xFFFF453A)

    val NotifyInfoGradStartDark = Color(0xFF007AFF)
    val NotifyInfoGradEndDark = Color(0xFF2B95FF)
    val NotifyInfoGradStartLight = Color(0xFF0E68FF)
    val NotifyInfoGradEndLight = Color(0xFF4A90D9)

    val NotifySuccessGradStartDark = Color(0xFF27B44E)
    val NotifySuccessGradEndDark = Color(0xFF29CC7A)
    val NotifySuccessGradStartLight = Color(0xFF34C759)
    val NotifySuccessGradEndLight = Color(0xFF28A745)

    val NotifyWarnGradStartDark = Color(0xFFFF8000)
    val NotifyWarnGradEndDark = Color(0xFFFFA21A)
    val NotifyWarnGradStartLight = Color(0xFFFF9500)
    val NotifyWarnGradEndLight = Color(0xFFE68A00)

    val NotifyErrorGradStartDark = Color(0xFFEF3B32)
    val NotifyErrorGradEndDark = Color(0xFFFF5A52)
    val NotifyErrorGradStartLight = Color(0xFFFF3B30)
    val NotifyErrorGradEndLight = Color(0xFFE53935)

    val LiquidBrandBlue = Color(0xFF0088FF)
    val LiquidLightAccent = Color(0xFF0091FF)
    val LiquidPurple = Color(0xFF8B5CF6)
    val LiquidCyanMint = Color(0xFF00C4B5)
    val LiquidTabsBgLight = Color(0xFFFAFAFA)
    val LiquidTabsBgDark = Color(0xFF121212)
    val LiquidTrackLight = Color(0xFF787878)
    val LiquidTrackDark = Color(0xFF787880)

    val SplashGlowSky = Color(0xFF0EA5E9)
    val SplashGlowTeal = Color(0xFF2DD4BF)
    val SplashGlowLightBlue = Color(0xFF38BDF8)
    val SplashGlowOrange = Color(0xFFFB923C)
    val SplashShapeRose = Color(0xFFFB7185)
    val SplashShapeViolet = Color(0xFFA78BFA)
    val SplashShapeBlue = Color(0xFF60A5FA)
    val SplashFgDark = Color(0xFFF5F5F7)
    val SplashFgLight = Color(0xFF0A0A0A)

    val DefaultAvatarPalette = listOf(
        Color(0xFFE57373), Color(0xFFF06292), Color(0xFFBA68C8), Color(0xFF9575CD),
        Color(0xFF7986CB), Color(0xFF5C6BC0), Color(0xFF42A5F5), Color(0xFF29B6F6),
        Color(0xFF26C6DA), Color(0xFF26A69A), Color(0xFF66BB6A), Color(0xFF8BC34A),
        Color(0xFFDCE775), Color(0xFFFFEE58), Color(0xFFFFCA28), Color(0xFFFFB74D),
        Color(0xFFFF8A65), Color(0xFFA1887F), Color(0xFF90A4AE), Color(0xFF78909C)
    )

    // 8 色色环连续闭环光晕（相邻步距 ≤ 50°，明度平滑无灰区）
    val AvatarGlowGradient = listOf(
        Color(0xFF5856D6), Color(0xFFAF52DE), Color(0xFFFF2D55),
        Color(0xFFFF9500), Color(0xFFFFCC00), Color(0xFF34C759),
        Color(0xFF32ADE6), Color(0xFF007AFF), Color(0xFF5856D6)
    )

    object Presets {
        val Sunset = listOf(Color(0xFFFF6B6B), Color(0xFFFFAA00), Color(0xFFFFD93D))
        val Ocean = listOf(Color(0xFF0B4F6C), Color(0xFF06BEE1), Color(0xFF01BAEF))
        val Forest = listOf(Color(0xFF06D6A0), Color(0xFF118AB2), Color(0xFF073B4C))
        val Lavender = listOf(Color(0xFF7209B7), Color(0xFF9D4EDD), Color(0xFFC77DFF))
        val Mint = listOf(Color(0xFF06FFA5), Color(0xFF00D9FF), Color(0xFF00B4D8))
        val Coral = listOf(Color(0xFFC9184A), Color(0xFFFF6B9D), Color(0xFFFF8FA3))
        val Golden = listOf(Color(0xFFFFBE0B), Color(0xFFFB5607), Color(0xFFFF006E))
        val Aurora = listOf(Color(0xFF7209B7), Color(0xFF3A0CA3), Color(0xFF4361EE))
        val Peach = listOf(Color(0xFFFFB5A7), Color(0xFFFCD5CE), Color(0xFFF8EDEB))
        val Autumn = listOf(Color(0xFFD00000), Color(0xFFDC2F02), Color(0xFFE85D04))
        val Sky = listOf(Color(0xFF00B4D8), Color(0xFF48CAE4), Color(0xFF90E0EF))
        val Lemon = listOf(Color(0xFFFFFF3F), Color(0xFFFFEE32), Color(0xFFFDD835))
        val Midnight = listOf(Color(0xFF03045E), Color(0xFF023E8A), Color(0xFF0077B6))
        val Galaxy = listOf(Color(0xFF240046), Color(0xFF3C096C), Color(0xFF5A189A))
        val Tropical = listOf(Color(0xFFFF006E), Color(0xFFFB5607), Color(0xFFFFBE0B))
        val Cherry = listOf(Color(0xFFFF8FAB), Color(0xFFFFB3C6), Color(0xFFFFC2D1))
    }

    // iOS 27 液态玻璃按钮设计色盘
    val NemoGlassSurfaceLight = Color(0x87F8F8F8)
    val NemoGlassSurfaceDark = Color(0x1FFFFFFF)
    val NemoGlassFaceLiftLight = Color(0x33FFFFFF)
    val NemoGlassBodyShadeDark = Color(0x66101012)
    val NemoGlassRimLight = PureWhite
    val NemoGlassRimShade = PureBlack
    val NemoGlassShadowLight = Color(0x0A000000)
    val NemoGlassPressLift = PureWhite
    val NemoGlassFallbackBgLight = Color(0xD9F8F8F8)
    val NemoGlassFallbackBgDark = Color(0x99262629)
}

object DesignSystemPalette {
    val StepperOrange = Color(0xFFFF5500)
    val StepperSlateText = Color(0xFF1E293B)
    val StepperBtnDark = Color(0xFF262626)
    val StepperBtnLight = Color(0xFFF1F5F9)
    val StepperBorderDark = Color(0xFF383838)
    val StepperBorderLight = Color(0xFFE2E8F0)

    val PickerIndicatorDark = Color(0xFF94A3B8)
    val PickerIndicatorLight = Color(0xFF64748B)
    val PickerTickDark = Color(0xFF334155)
    val PickerTickLight = Color(0xFFCBD5E1)
    val PickerSubTickDark = Color(0xFF1E293B)
    val PickerSubTickLight = Color(0xFFE2E8F0)
}

object LearningPalette {
    val AuroraClassic1 = Color(0xFF5227FF)
    val AuroraClassic2 = Color(0xFF7CFF67)
    val AuroraNordic1 = Color(0xFF6D28D9)
    val AuroraNordic2 = Color(0xFFEC4899)
    val AuroraNordic3 = Color(0xFF06B6D4)
    val AuroraPolar1 = Color(0xFF3A29FF)
    val AuroraPolar2 = Color(0xFFFF94B4)
    val AuroraPolar3 = Color(0xFFFF3232)
    val AuroraGlacier1 = Color(0xFF0EA5E9)
    val AuroraGlacier2 = Color(0xFF10B981)
    val AuroraGlacier3 = Color(0xFF6366F1)
    val AuroraDusk1 = Color(0xFFF43F5E)
    val AuroraDusk2 = Color(0xFFA855F7)
    val AuroraDusk3 = Color(0xFF3B82F6)

    val DrawerBgDark = Color(0xFF06060E)
    val DrawerBorderLight = Color(0x18000000)
    val SkyLight = Color(0xFF7DD3FC)
    val AccentRed = Color(0xFFEF4444)

    val SuccessGreen = Color(0xFF4CAF50)
    val CategoryDarkBg1 = Color(0xFF121212)
    val CategoryDarkBg2 = Color(0xFF1E1E1E)

    val SrsRoseTextDark = Color(0xFFFDA4AF)
    val SrsRoseTextLight = Color(0xFFBE123C)
    val SrsRoseBgDark = Color(0xFF4C0519)
    val SrsRoseBgLight = Color(0xFFFFD6DB)

    val SrsOrangeTextDark = Color(0xFFFDBA74)
    val SrsOrangeTextLight = Color(0xFFEA580C)
    val SrsOrangeBgDark = Color(0xFF7C2D12)
    val SrsOrangeBgLight = Color(0xFFFFE4C4)

    val SrsBlueTextDark = Color(0xFF93C5FD)
    val SrsBlueTextLight = Color(0xFF2563EB)
    val SrsBlueBgDark = Color(0xFF1E3A8A)
    val SrsBlueBgLight = Color(0xFFD9E9FF)

    val SrsEmeraldTextDark = Color(0xFF6EE7B7)
    val SrsEmeraldTextLight = Color(0xFF059669)
    val SrsEmeraldBgDark = Color(0xFF064E3B)
    val SrsEmeraldBgLight = Color(0xFFD1FAE5)

    val StarAmber = Color(0xFFFACC15)
    val ActionDarkBg = Color(0xFF111827)
    val ActionMutedText = Color(0xFF6B7280)

    val AlertRedBg = Color(0xFFFFEBEE)

    val BannerOrangeBgDark = Color(0xFF2E1F14)
    val BannerOrangeBgLight = Color(0xFFFFF7ED)
    val BannerOrangeBorderDark = Color(0xFF6B3A1E)
    val BannerOrangeBorderLight = Color(0xFFFFEDD5)
    val BannerOrangeTextDark = Color(0xFFFF8A50)
    val BannerOrangeTextLight = Color(0xFFEA580C)

    val IndigoBgDark = Color(0xFF1E1B4B)
    val IndigoBgLight = Color(0xFFEEF2FF)
    val IndigoBorderDark = Color(0xFF3730A3)
    val IndigoBorderLight = Color(0xFFE0E7FF)
    val IndigoTextDark = Color(0xFFA5B4FC)
    val IndigoTextLight = Color(0xFF4F46E5)

    val BadgeNewBgDark = Color(0xFF1E3A8A)
    val BadgeNewBgLight = Color(0xFFE0EDFF)
    val BadgeNewTextDark = Color(0xFFBFDBFE)
    val BadgeNewTextLight = Color(0xFF1D4ED8)

    val BadgeLearningBgDark = Color(0xFF083344)
    val BadgeLearningBgLight = Color(0xFFE0F2FE)
    val BadgeLearningTextDark = Color(0xFF22D3EE)
    val BadgeLearningTextLight = Color(0xFF0891B2)

    val BadgeReviewBgDark = Color(0xFF14532D)
    val BadgeReviewBgLight = Color(0xFFDCFCE7)
    val BadgeReviewTextDark = Color(0xFFBBF7D0)
    val BadgeReviewTextLight = Color(0xFF166534)

    val BadgeRelearnBgDark = Color(0xFF7C2D12)
    val BadgeRelearnBgLight = Color(0xFFFFEDD5)
    val BadgeRelearnTextDark = Color(0xFFFED7AA)
    val BadgeRelearnTextLight = Color(0xFF9A3412)

    val YellowTipsBgDark = Color(0xFF713F12)
    val YellowTipsBgLight = Color(0xFFFEFCE8)
    val YellowTipsBorderDark = Color(0xFF92400E)
    val YellowTipsBorderLight = Color(0xFFFEF3C7)
    val YellowTipsIconDark = Color(0xFFFDE047)
    val YellowTipsIconLight = Color(0xFFCA8A04)
    val YellowTipsTextDark = Color(0xFFFEF08A)
    val YellowTipsTextLight = Color(0xFF92400E)

    val ExampleBoxDark = Color(0xFF2D2D2D)

    val ShareGradTeal = Color(0xFF0F766E)
    val ShareSlateText = Color(0xFF0F172A)
    val ShareSubText = Color(0xFF64748B)

    val ReportZinc900 = Color(0xFF18181B)
    val ReportZinc800 = Color(0xFF27272A)
    val ReportZinc700 = Color(0xFF3F3F46)
    val ReportZinc600 = Color(0xFF52525B)
    val ReportZinc500 = Color(0xFF71717A)
    val ReportZinc400 = Color(0xFFA1A1AA)
    val ReportZinc200 = Color(0xFFE4E4E7)
    val ReportZinc100 = Color(0xFFF4F4F5)

    // 白板笔刷色值 (NemoWhiteboard)
    val WhiteboardPenPearlWhite = Color(0xFFF8FAFC)
    val WhiteboardPenNeonRed = Color(0xFFFF5252)
    val WhiteboardPenNeonBlue = Color(0xFF40C4FF)
    val WhiteboardPenMintGreen = Color(0xFF69F0AE)
    val WhiteboardPenInkBlack = Color(0xFF1E1E1E)
    val WhiteboardPenPureRed = Color(0xFFE53935)
    val WhiteboardPenLakeBlue = Color(0xFF1E88E5)
    val WhiteboardPenGrassGreen = Color(0xFF43A047)
    val WhiteboardIconDark = Color(0xFF333333)

    // 结算完成页面 (LearningFinishedContent)
    val FinishedDeepOrange = Color(0xFFFF5722)
    val FinishedWarmBgDark = Color(0xFF2B1F17)
    val FinishedWarmBgLight = Color(0xFFFFF7ED)

    // 动词变形手册避坑警告色盘 (VerbConjugationHandbookScreen)
    val VerbBanRedLight = Color(0xFFDC2626)
    val VerbBanRedDark = Color(0xFFEF4444)
    val VerbBanBgLight = Color(0xFFFEF2F2)
    val VerbBanBgDark = Color(0xFF7F1D1D)

    val VerbWarningBgDark = Color(0xFF3B1E1E)
    val VerbWarningBgLight = Color(0xFFFFF1F2)
    val VerbWarningBorderDark = Color(0xFF7F1D1D)
    val VerbWarningBorderLight = Color(0xFFFFE4E6)
    val VerbWarningChipDark = Color(0xFF4C1D1D)
    val VerbWarningChipLight = Color(0xFFFFE4E6)
    val VerbWarningTextDark = Color(0xFFFDA4AF)
    val VerbWarningTextLight = Color(0xFFBE123C)
    val VerbWarningRose = Color(0xFF9F1239)

    // 五十音图专供色盘 (KanaChartScreen)
    val KanaChipBgLight = Color(0xFFDFF4FF)
    val KanaAccentLight = Color(0xFF0EA5A8)
    val KanaQuickNavBaseLight = Color(0xFFF3FAFF)
    val KanaQuickNavSelectedLight = Color(0xFFD7F1FF)
    val KanaTabBgLight = Color(0xFFEAF6FF)
    val KanaIndigoAccent = Color(0xFF4F46E5)
    val KanaPinkAccent = Color(0xFFDB2777)
    val KanaSlateDark = Color(0xFF334155)
    val KanaSlateSub = Color(0xFF64748B)

    // AI 系列页面（AIReading / AIReadingHistory / AIWorkshop）
    val ReadingIconBgRed = Color(0xFFFEE2E2)
    val ReadingAccentRed = Color(0xFFEF4444)
    val ReadingIconBgGreen = Color(0xFFD1FAE5)
    val ReadingAccentGreen = Color(0xFF10B981)
    val ReadingIconBgOrange = Color(0xFFFEF3C7)
    val ReadingAccentOrange = Color(0xFFD97706)
    val ReadingIconBgPink = Color(0xFFFCE7F3)
    val ReadingAccentPink = Color(0xFFEC4899)
    val ReadingIconBgIndigo = Color(0xFFEEF2FF)
    val ReadingAccentIndigo = Color(0xFF6366F1)

    val AiCoralOrange = Color(0xFFFB923C)
    val AiDeepOrange = Color(0xFFEA580C)
    val AiAmberYellow = Color(0xFFFBBF24)
    val AiSkyBlueDark = Color(0xFF38BDF8)
    val AiRoyalBlueLight = Color(0xFF2563EB)
    val AiSlateBg = Color(0xFFFAFAFB)
    val AiTrackBgLight = Color(0xFFF1F5F9)
    val AiBorderLight = Color(0xFFE2E8F0)
    val AiSlateText = Color(0xFF0F172A)
    val AiMutedText = Color(0xFF64748B)

    val ShadowDark = Color(0x26000000)
    val ShadowLight = Color(0x0C000000)
    val ReadingBorderLight = Color(0x0D000000)
    val ReadingDarkShadow = Color(0x20000000)
    val ReadingLightShadow = Color(0x08000000)
    val ReadingDarkText = Color(0xFF2C3E50)

    // 学习通用组件 (LearningCommonComponents)
    val AuroraMaskDark1 = Color(0x33090714)
    val AuroraMaskDark2 = Color(0x05090714)
    val AuroraMaskDark3 = Color(0x66090714)
    val AuroraMaskLight1 = Color(0x66FFFFFF)
    val AuroraMaskLight2 = Color(0x10FFFFFF)
    val AuroraMaskLight3 = Color(0x55F8FAFC)
    val AuroraMaskLight4 = Color(0x88F1F5F9)

    val Slate300 = Color(0xFFCBD5E1)
    val Slate600 = Color(0xFF475569)
    val CooldownIndigoDark = Color(0xFF1E1B4B)
    val CooldownCardBgDark = Color(0xB2120F24)
    val CooldownCardBgLight = Color(0xEBFFFFFF)
    val CooldownCardBorderDark = Color(0x38A78BFA)
    val CooldownCardBorderLight = Color(0x297C3AED)
    val CooldownPurpleTextDark = Color(0xFFC4B5FD)
    val CooldownPurpleTextLight = Color(0xFF7C3AED)
    val CooldownBadgeBg = Color(0x26F59E0B)
    val CooldownBadgeText = Color(0xFFFBBF24)
    val CooldownStatBgDark = Color(0x0DFFFFFF)
    val CooldownStatBgLight = Color(0xF2F1F5F9)
    val CooldownMutedDark = Color(0xFF94A3B8)
    val RestButtonSurfaceDark = Color(0xFF262038)
    val AccentOrange = Color(0xFFF59E0B)

    // 20 分钟等待界面（窗边热茶纯色色盘）
    val WaitingBgLight = Color(0xFFFFFFFF)
    val WaitingBgDark = Color(0xFF0D0F14)
    val WaitingCardBgLight = Color(0xFFF5F7FA)
    val WaitingCardBgDark = Color(0xFF181B22)
    val WaitingRestBtnLight = Color(0xFFF2F4F7)
    val WaitingRestBtnDark = Color(0xFF1C2029)
    val WaitingRestBtnTextLight = Color(0xFF344054)
    val WaitingRestBtnTextDark = Color(0xFFD1D5DB)
    val WaitingTextPrimaryLight = Color(0xFF14171F)
    val WaitingTextPrimaryDark = Color(0xFFF5F7FA)
    val WaitingTextSecondaryLight = Color(0xFF647082)
    val WaitingTextSecondaryDark = Color(0xFF9CA3AF)
    val WaitingTextMutedLight = Color(0xFF98A2B3)
    val WaitingTextMutedDark = Color(0xFF6B7280)
    val WaitingDividerLight = Color(0xFFE9ECF2)
    val WaitingDividerDark = Color(0xFF262A34)

    val TeaSunBgLight = Color(0xFFFFF6E5)
    val TeaSunBgDark = Color(0xFF242018)
    val TeaSunDotLight = Color(0xFFFDE6B8)
    val TeaSunDotDark = Color(0xFF473B22)
    val TeaCupStrokeLight = Color(0xFFDCE3EC)
    val TeaCupStrokeDark = Color(0xFF4B5563)
    val TeaCupBodyDark = Color(0xFF2A303C)
    val TeaSaucerLight = Color(0xFFEDF2F7)
    val TeaSaucerDark = Color(0xFF222731)
    val TeaLiquidLight = Color(0xFF8CE0C0)
    val TeaLiquidDark = Color(0xFF2E8B6E)
    val TeaSteamLight = Color(0xFF94A3B8)
    val TeaSteamDark = Color(0xFF93C5FD)
    val TeaAmberLight = Color(0xFFF59E0B)
    val TeaAmberDark = Color(0xFFFBBF24)
    val TeaBadgeBgLight = Color(0xFFFFF7E6)
    val TeaBadgeBgDark = Color(0xFF2B2214)

    // 结算界面 Bento 纯色色盘
    val FinishedBonusBgLight = Color(0xFFFFF7E8)
    val FinishedBonusBgDark = Color(0xFF261E14)
    val FinishedBonusIconBgLight = Color(0xFFFFE8C2)
    val FinishedBonusIconBgDark = Color(0xFF382B19)
    val FinishedBonusTextLight = Color(0xFFC26A00)
    val FinishedBonusTextDark = Color(0xFFFBBF24)
    val FinishedTrackIdleLight = Color(0xFFEAECEF)
    val FinishedTrackIdleDark = Color(0xFF242934)
}



