package com.wangzan101.mika.core.screen.visual

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GridLinesTest {
    @Test fun stepKeepsAboutTargetLines() {
        val step = GridLines.stepFor(1080, target = 12)
        assertTrue(1080 / step <= 12)
        assertTrue(step > 0)
    }

    @Test fun marksStartAfterZero() {
        assertEquals(listOf(100, 200, 300), GridLines.marks(350, 100))
        assertEquals(emptyList<Int>(), GridLines.marks(0, 100))
        assertEquals(emptyList<Int>(), GridLines.marks(350, 0))
    }

    @Test fun offDrawsNothing() {
        val (xs, ys) = GridLines.lines(1080, 2400, GridLines.Options.OFF)
        assertTrue(xs.isEmpty() && ys.isEmpty())
    }

    @Test fun onUsesOneStepForBothAxes() {
        val (xs, ys) = GridLines.lines(1080, 2400, GridLines.Options(enabled = true))
        assertTrue(xs.isNotEmpty() && ys.isNotEmpty())
        val dx = xs[0]
        val dy = ys[0]
        assertEquals(dx, dy)
    }
}
