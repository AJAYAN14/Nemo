package com.jian.nemo.core.ui.component.common

import androidx.compose.ui.unit.dp
import com.jian.nemo.core.ui.component.surface.NemoToolbarActionStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedHeaderMotionTest {

    @Test
    fun `presence spring matches 416ms duration and 0_25 bounce`() {
        val spring = HeaderSprings.presence
        assertEquals(0.75f, spring.damping, 0.0001f)
        assertEquals(228.125f, spring.stiffness, 0.5f)
        assertEquals(0f, spring.unitStepAt(0f), 0.0001f)
        assertTrue("Underdamped spring should overshoot 1.0", spring.unitStepAt(0.26f) > 1.0f)
        assertEquals(1f, spring.unitStepAt(1.5f), 0.001f)
    }

    @Test
    fun `pulse scale starts and ends at identity and swells asymmetrically mid-flight`() {
        assertEquals(HeaderPulseScale.Identity, HeaderSprings.pulseScaleAt(0f))
        assertEquals(HeaderPulseScale.Identity, HeaderSprings.pulseScaleAt(1f))

        val early = HeaderSprings.pulseScaleAt(0.15f)
        assertTrue("Pulse should swell above 1.0", early.scaleX > 1.05f && early.scaleY > 1.05f)

        val mid = HeaderSprings.pulseScaleAt(0.22f)
        assertTrue(
            "Horizontal and vertical pulse lags should produce asymmetric swell",
            kotlin.math.abs(mid.scaleX - mid.scaleY) > 0.001f,
        )
    }

    @Test
    fun `flattenHeaderSlots reverses trailing slots so right-most button stays at index 0`() {
        val leftAction = SharedHeaderAction(key = "filter", onClick = {}) {}
        val rightAction = SharedHeaderAction(key = "more", onClick = {}) {}
        val groups = listOf(
            SharedHeaderGroup(
                key = "g1",
                actions = listOf(leftAction, rightAction),
                style = NemoToolbarActionStyle.Separated,
            ),
        )

        val leading = flattenHeaderSlots(groups, 44.dp, reverseForTrailing = false)
        assertEquals(2, leading.size)
        assertEquals("filter", (leading[0] as HeaderSlotSpec.SingleButton).action.key)
        assertEquals("more", (leading[1] as HeaderSlotSpec.SingleButton).action.key)

        val trailing = flattenHeaderSlots(groups, 44.dp, reverseForTrailing = true)
        assertEquals(2, trailing.size)
        assertEquals("more", (trailing[0] as HeaderSlotSpec.SingleButton).action.key)
        assertEquals("filter", (trailing[1] as HeaderSlotSpec.SingleButton).action.key)
    }

    @Test
    fun `slot takeover rules separate compatible containers from incompatible geometries`() {
        val a1 = SharedHeaderAction(key = "search", visualKey = "search", onClick = {}) {}
        val a2 = SharedHeaderAction(key = "settings", visualKey = "settings", onClick = {}) {}
        val single44A = HeaderSlotSpec.SingleButton(a1, 44.dp)
        val single44B = HeaderSlotSpec.SingleButton(a2, 44.dp)
        val single48A = HeaderSlotSpec.SingleButton(a1, 48.dp)
        val merged2 = HeaderSlotSpec.MergedGroup("m", listOf(a1, a2), 44.dp)
        val legacy1 = HeaderSlotSpec.LegacyActions(Any(), {}, 44.dp)
        val legacy2 = HeaderSlotSpec.LegacyActions(Any(), {}, 44.dp)

        assertTrue(canSlotTakeOver(single44A, single44B))
        assertFalse(isSlotVisualSame(single44A, single44B))
        assertTrue(isSlotVisualSame(single44A, HeaderSlotSpec.SingleButton(a1, 44.dp)))

        assertFalse(canSlotTakeOver(single44A, single48A))
        assertFalse(canSlotTakeOver(single44A, merged2))
        assertTrue(canSlotTakeOver(merged2, HeaderSlotSpec.MergedGroup("m2", listOf(a2, a1), 44.dp)))
        assertFalse(canSlotTakeOver(legacy1, legacy2))
        assertTrue(canSlotTakeOver(legacy1, legacy1))
    }
}
