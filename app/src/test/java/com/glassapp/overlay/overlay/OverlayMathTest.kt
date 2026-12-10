package com.glassapp.overlay.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayMathTest {

    @Test
    fun clampWindowBounds_enforcesMinMaxAndScreenBounds() {
        val clamped = OverlayMath.clampWindowBounds(
            x = -40,
            y = 1900,
            widthPx = 120,
            heightPx = 1800,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            minWidthPx = 400,
            minHeightPx = 360,
            maxWidthPx = 960,
            maxHeightPx = 1600
        )
        assertEquals(400, clamped.width)
        assertEquals(1600, clamped.height)
        assertEquals(0, clamped.x)
        assertTrue(clamped.y <= 2400 - 1600 - 48)
    }

    @Test
    fun computeEdgeSnapTargetX_snapsToNearestSide() {
        assertEquals(16, OverlayMath.computeEdgeSnapTargetX(200, 120, 1080, 16))
        assertEquals(1080 - 120 - 16, OverlayMath.computeEdgeSnapTargetX(700, 120, 1080, 16))
    }

    @Test
    fun isInsideDismissTarget_detectsProximityCorrectly() {
        assertTrue(OverlayMath.isInsideDismissTarget(540f, 2100f, 540f, 2120f, 120f))
        assertFalse(OverlayMath.isInsideDismissTarget(100f, 500f, 540f, 2120f, 120f))
    }

    @Test
    fun evaluateCalculatorExpression_handlesPrecedenceAndErrors() {
        assertEquals("14", OverlayMath.evaluateCalculatorExpression("2+3×4"))
        assertEquals("2.5", OverlayMath.evaluateCalculatorExpression("(10-5)÷2"))
        assertEquals("Error", OverlayMath.evaluateCalculatorExpression("5÷0"))
    }
}
