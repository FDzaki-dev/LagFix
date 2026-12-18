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

    @Test
    fun fitTextScale_fitsWidthInOneStepWithMargin() {
        // teks 125 px di lebar 100 px pada skala 1 -> 0,8 x 0,98 (di atas lantai FIT_TEXT_MIN 0,6)
        assertEquals(0.784f, fitTextScale(1f, 100f, 125f), 1e-5f)
        // skala dasar 0,9, lebar 150 px untuk teks 200 px -> 0,9 x 0,75 x 0,98
        assertEquals(0.6615f, fitTextScale(0.9f, 150f, 200f), 1e-5f)
    }

    @Test
    fun fitTextScale_alwaysShrinksAndStopsAtMinimum() {
        assertTrue(fitTextScale(1f, 100f, 100f) < 1f)
        assertTrue(fitTextScale(1f, 200f, 100f) < 1f)
        assertEquals(FIT_TEXT_MIN, fitTextScale(1f, 10f, 1000f), 1e-6f)
    }

    @Test
    fun fitTextScale_invalidMeasurementFallsBackToStep() {
        assertEquals(nextFitScale(1f), fitTextScale(1f, 0f, 100f), 1e-6f)
        assertEquals(nextFitScale(0.9f), fitTextScale(0.9f, 100f, 0f), 1e-6f)
    }
}

class MenuSheetPagingTest {

    @Test
    fun rowsPerPage_followsWindowHeightAndFontScale() {
        val normal = rowsPerPage(800f, 1f)
        assertTrue(normal in 3..12)
        assertTrue(rowsPerPage(800f, 1.5f) <= normal)
        assertTrue(rowsPerPage(1200f, 1f) >= normal)
    }

    @Test
    fun rowsPerPage_isClampedToBounds() {
        assertEquals(3, rowsPerPage(100f, 1f))
        assertEquals(12, rowsPerPage(5000f, 1f))
        assertEquals(rowsPerPage(800f, 1f), rowsPerPage(800f, 0.5f))
    }

    @Test
    fun pageSlices_emptyListIsOneEmptyPage() {
        val slices = pageSlices(0, 5, 10)
        assertEquals(1, slices.size)
        assertTrue(slices.single().isEmpty())
    }

    @Test
    fun pageSlices_coverEveryRowExactlyOnceInOrder() {
        val slices = pageSlices(30, 6, 10)
        assertEquals(listOf(0 until 6, 6 until 16, 16 until 26, 26 until 30), slices)
        assertEquals((0 until 30).toList(), slices.flatMap { it.toList() })
    }

    @Test
    fun pageSlices_firstCapLargerThanTotalGivesSinglePage() {
        assertEquals(listOf(0 until 3), pageSlices(3, 8, 10))
    }

    @Test
    fun fitScale_isOneWhenContentFitsOrUnknown() {
        assertEquals(1f, fitScale(500, 800), 0f)
        assertEquals(1f, fitScale(800, 800), 0f)
        assertEquals(1f, fitScale(0, 800), 0f)
        assertEquals(1f, fitScale(500, 0), 0f)
    }

    @Test
    fun fitScale_shrinksProportionallyAndNeverEnlarges() {
        assertEquals(0.5f, fitScale(1000, 500), 1e-6f)
        assertEquals(0.8f, fitScale(1000, 800), 1e-6f)
        assertTrue(fitScale(1200, 800) < 1f)
    }

    @Test
    fun fitScale_isClampedToFloor() {
        assertEquals(FIT_PAGE_MIN, fitScale(10_000, 100), 0f)
    }

    @Test
    fun swipeTarget_movesOnePageBeyondThresholdAndClamps() {
        assertEquals(2, swipeTarget(1, 4, -80f, 50f))
        assertEquals(0, swipeTarget(1, 4, 80f, 50f))
        assertEquals(1, swipeTarget(1, 4, -20f, 50f))
        assertEquals(3, swipeTarget(3, 4, -80f, 50f))
        assertEquals(0, swipeTarget(0, 4, 80f, 50f))
    }
}
