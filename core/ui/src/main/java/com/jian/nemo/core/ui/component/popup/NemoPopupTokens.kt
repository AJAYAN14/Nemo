package com.jian.nemo.core.ui.component.popup

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.Color
import kotlin.math.PI

internal object NemoPopupTokens {
    const val ScreenMarginDp = 16.0f
    const val AnchorOverlapDp = 8.0f
    const val CardInsetDp = 8.0f
    const val ItemRadiusDp = 16.0f
    const val CardRadiusDp = ItemRadiusDp + CardInsetDp
    const val MinWidthDp = 216.0f
    const val MaxWidthDp = 280.0f
    const val ItemIconSizeDp = 20.0f
    const val SubmenuArrowSizeDp = 16.0f
    const val ItemVerticalPaddingDp = 9.0f
    const val DividerHeightDp = 11.0f
    const val DwellMs = 400L

    const val LevelWidthScale = 1.12f
    const val LevelScaleStep = 0.05f
    const val LevelFadeStep = 0.2f
    const val LevelShadowStep = 1f / 3f
    const val MinShadow = 1f / 6f
    const val WidthSpan = 0.3f

    const val UnfoldDurationSec = 0.42f
    const val UnfoldBounce = 0.15f
    const val FoldDurationSec = 0.34f
    val UnfoldStiffness: Float = ((2.0 * PI / UnfoldDurationSec) * (2.0 * PI / UnfoldDurationSec)).toFloat()
    const val UnfoldDampingRatio: Float = 1f - UnfoldBounce
    val FoldStiffness: Float = ((2.0 * PI / FoldDurationSec) * (2.0 * PI / FoldDurationSec)).toFloat()

    const val OpenDurationSec = 0.450f
    const val ReturnDurationSec = 0.500f
    const val ShrinkDurationMs = 200
    const val CornersDelaySec = 0.070f
    const val CornersReachPerWidth = 0.48f
    const val PlatterInControl = 0.41f
    const val DropletShare = 0.25f
    const val DropletBlendDp = 28.0f
    const val RimDepthDp = 8.0f
    const val GlyphUnderAt = 0.25f
    const val DropletGlyphInSec = 0.470f
    const val DropletContentOutSec = 0.100f
    const val OpenContentBlurDp = 4.0f
    const val OpenBlurBumpDp = 1.9f
    const val MaxContentBlurDp = 8.0f
    const val UnseenBlurDp = 0.1f
    const val DismissScale = 0.8f
    const val BareMarginHorizontalDp = 12.0f
    const val BareMarginVerticalDp = 6.0f

    const val ShadowBlurDp = 29.0f
    const val ShadowOffsetYDp = 8.0f
    const val ShadowAlphaLight = 0.118f
    const val ShadowAlphaDark = 0.118f * 1.5f

    val PressedFillLight = Color(0x66BCBCBC)
    val PressedFillDark = Color(0x40CCCCCC)

    val EaseIn = CubicBezierEasing(0.42f, 0f, 1f, 1f)
    val EaseOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)
    val EaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
    val DropletGlyphCurve = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
}
