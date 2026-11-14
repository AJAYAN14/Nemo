package com.kyant.backdrop

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.backdrop.shape.RoundedRectangularShape
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BackdropCommonTest {

    @Test
    fun testDefaultCorners() {
        val corners = RoundedRectangularShape.DefaultCorners(
            topLeft = 12f,
            topRight = 12f,
            bottomRight = 16f,
            bottomLeft = 16f
        )
        assertEquals(12f, corners.topLeft)
        assertEquals(12f, corners.topRight)
        assertEquals(16f, corners.bottomRight)
        assertEquals(16f, corners.bottomLeft)
    }

    @Test
    fun testDefaultCornersZeroAndBoundaries() {
        val zeroCorners = RoundedRectangularShape.DefaultCorners(0f, 0f, 0f, 0f)
        assertEquals(0f, zeroCorners.topLeft)
        assertEquals(0f, zeroCorners.topRight)
        assertEquals(0f, zeroCorners.bottomRight)
        assertEquals(0f, zeroCorners.bottomLeft)

        val largeCorners = RoundedRectangularShape.DefaultCorners(9999f, 9999f, 9999f, 9999f)
        assertEquals(9999f, largeCorners.topLeft)
    }

    @Test
    fun testPlatformSupportMethods() {
        // Must be callable without throwing unexpected exceptions
        val renderSupported = isRenderEffectSupported()
        val shaderSupported = isRuntimeShaderSupported()
        assertNotNull(renderSupported)
        assertNotNull(shaderSupported)
    }

    @Test
    fun testEmptyBackdropCoordinatesDependent() {
        val backdrop = emptyBackdrop()
        assertFalse(backdrop.isCoordinatesDependent)
    }

    @Test
    fun testShadowModel() {
        val shadow = Shadow(
            color = Color.Black.copy(alpha = 0.5f),
            radius = 8.dp,
            offset = DpOffset(2.dp, 4.dp),
            alpha = 0.8f
        )
        assertEquals(8.dp, shadow.radius)
        assertEquals(DpOffset(2.dp, 4.dp), shadow.offset)
        assertEquals(0.8f, shadow.alpha)
    }

    @Test
    fun testInnerShadowModel() {
        val innerShadow = InnerShadow(
            color = Color.White.copy(alpha = 0.3f),
            radius = 4.dp,
            offset = DpOffset(0.dp, 1.dp),
            alpha = 1.0f
        )
        assertEquals(4.dp, innerShadow.radius)
        assertEquals(DpOffset(0.dp, 1.dp), innerShadow.offset)
        assertEquals(1.0f, innerShadow.alpha)
    }

    @Test
    fun testHighlightStyles() {
        val plain = HighlightStyle.Plain()
        assertEquals(Color.White.copy(alpha = 0.38f), plain.color)

        val defaultStyle = HighlightStyle.Default
        assertEquals(Color.White.copy(alpha = 0.5f), defaultStyle.color)
        assertEquals(45f, defaultStyle.angle)

        val ambient = HighlightStyle.Ambient
        assertEquals(Color.White.copy(alpha = 0.38f), ambient.color)
    }
}
