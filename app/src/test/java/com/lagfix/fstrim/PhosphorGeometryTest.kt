package com.lagfix.fstrim

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.pow

// Batch 1.4.40 (Phosphor CRT fase 4): geometri murni ornamen panel + kontras teks di atas ornamen gelap.
class PhosphorGeometryTest {
    private fun channel(v: Float): Double = if (v <= 0.03928f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)

    private fun luminance(c: Color): Double =
        0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private val textInks = listOf(
        PhosphorPalette.InkBright, PhosphorPalette.InkPrimary, PhosphorPalette.InkSecondaryText,
        PhosphorPalette.Amber, phosphorScheme.error
    )

    @Test
    fun scanlineYs_centersEachLane_andStaysInsideHeight() {
        val ys = PhosphorGeometry.scanlineYs(30f, 3f)
        assertEquals(10, ys.size)
        assertEquals(1.5f, ys.first(), 1e-4f)
        assertEquals(28.5f, ys.last(), 1e-4f)
        ys.forEach { assertTrue("scanline $it di luar [0, 30)", it >= 0f && it < 30f) }
        for (i in 1 until ys.size) assertEquals(3f, ys[i] - ys[i - 1], 1e-3f)
    }

    @Test
    fun scanlineYs_degenerateInput_isEmpty() {
        assertEquals(0, PhosphorGeometry.scanlineYs(0f, 3f).size)
        assertEquals(0, PhosphorGeometry.scanlineYs(-5f, 3f).size)
        assertEquals(0, PhosphorGeometry.scanlineYs(30f, 0f).size)
        assertEquals(0, PhosphorGeometry.scanlineYs(30f, -1f).size)
        assertEquals(0, PhosphorGeometry.scanlineYs(2f, 3f).size) // lebih pendek dari satu jalur
    }

    @Test
    fun vignetteDepth_capsAtMax_andShrinksOnSmallCards() {
        assertEquals(20f, PhosphorGeometry.vignetteDepth(400f, 300f, 20f), 1e-4f)
        assertEquals(10.5f, PhosphorGeometry.vignetteDepth(40f, 30f, 60f), 1e-4f) // 35% sisi terpendek
        assertEquals(
            PhosphorGeometry.vignetteDepth(30f, 40f, 60f),
            PhosphorGeometry.vignetteDepth(40f, 30f, 60f),
            1e-4f
        )
        assertEquals(0f, PhosphorGeometry.vignetteDepth(0f, 30f, 20f), 1e-4f)
    }

    @Test
    fun ornamentConstants_stayWithinBudget() {
        assertTrue("scanline terlalu pekat (moire)", PhosphorGeometry.SCAN_ALPHA <= 0.20f)
        assertTrue("scanline terlalu rapat", PhosphorGeometry.SCAN_SPACING_DP >= 2f)
        assertTrue(PhosphorGeometry.BEZEL_DP > 0f && PhosphorGeometry.WELL_DEPTH_DP > 0f)
        assertTrue(PhosphorGeometry.DISPLAY_WELL_DP > 0f)
        assertTrue(PhosphorGeometry.VIGNETTE_FRACTION in 0.05f..0.5f)
    }

    @Test
    fun ledHalo_equalsSpecGlowAlpha() {
        assertTrue(abs(PhosphorGeometry.LED_HALO_ALPHA - PhosphorPalette.GlowPhosphor.alpha) < 0.005f)
        assertTrue(abs(PhosphorGeometry.LED_HALO_ALPHA - PhosphorPalette.GlowAmber.alpha) < 0.005f)
    }

    @Test
    fun ornamentInks_areDarkerThanTheDisplayFill() {
        val recessed = luminance(PhosphorPalette.Recessed)
        assertTrue(luminance(PhosphorInk.shadow) < recessed)
        assertTrue(luminance(PhosphorInk.inset) < recessed)
    }

    @Test
    fun textOnDisplay_meetsWcagAa() {
        textInks.forEach { fg ->
            assertTrue("kontras $fg di atas display < 4.5", contrast(fg, PhosphorPalette.Recessed) >= 4.5)
        }
    }

    @Test
    fun textOnPlate_stillMeetsWcagAa_underDarkOrnaments() {
        val plate = PhosphorPlate.top
        val vignetted = PhosphorInk.shadow.copy(alpha = PhosphorGeometry.VIGNETTE_ALPHA).compositeOver(plate)
        val welled = PhosphorInk.inset.copy(alpha = PhosphorGeometry.WELL_ALPHA).compositeOver(plate)
        textInks.forEach { fg ->
            assertTrue("kontras $fg di atas vinyet < 4.5", contrast(fg, vignetted) >= 4.5)
            assertTrue("kontras $fg di atas sumur < 4.5", contrast(fg, welled) >= 4.5)
        }
    }

    @Test
    fun statusBadgeEdge_isVisibleAgainstDisplay() {
        listOf(phosphorStatusColors.success, phosphorStatusColors.warning).forEach { tint ->
            val edge = tint.copy(alpha = 0.6f).compositeOver(PhosphorPalette.Recessed)
            assertTrue("bingkai lencana $tint < 3:1", contrast(edge, PhosphorPalette.Recessed) >= 3.0)
        }
    }
}
