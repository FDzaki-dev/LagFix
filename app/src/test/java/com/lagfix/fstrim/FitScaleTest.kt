package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FitScaleTest {

    @Test
    fun fitFontScale_referenceOrWiderKeepsSystemScale() {
        assertEquals(1f, fitFontScale(360, 1f), 1e-4f)
        assertEquals(1.15f, fitFontScale(411, 1.15f), 1e-4f)
        assertEquals(1f, fitFontScale(840, 1f), 1e-4f)
    }

    @Test
    fun fitFontScale_narrowerWidthShrinksProportionally() {
        assertEquals(320f / 360f, fitFontScale(320, 1f), 1e-4f)
        assertTrue(fitFontScale(300, 1.3f) < 1.3f)
    }

    @Test
    fun fitFontScale_clampsToMinimumFactor() {
        assertEquals(FIT_MIN_FACTOR, fitFontScale(100, 1f), 1e-4f)
    }

    @Test
    fun fitFontScale_unknownWidthKeepsSystemScale() {
        assertEquals(1.2f, fitFontScale(0, 1.2f), 1e-4f)
        assertEquals(1.2f, fitFontScale(-5, 1.2f), 1e-4f)
    }

    @Test
    fun nextFitScale_shrinksStrictlyThenStopsAtMinimum() {
        var s = 1f
        repeat(40) {
            val n = nextFitScale(s)
            assertTrue(n <= s)
            s = n
        }
        assertEquals(FIT_TEXT_MIN, s, 1e-6f)
        assertTrue(nextFitScale(1f) < 1f)
    }
}
