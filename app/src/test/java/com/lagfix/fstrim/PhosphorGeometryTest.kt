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

    @Test
    fun bracketLines_formFourCornersInsideTheCard() {
        val lines = PhosphorGeometry.bracketLines(300f, 120f, 1f)
        assertEquals(16, lines.size) // 4 sudut x 2 lengan x 2 titik
        lines.forEach { assertTrue("$it di luar kartu", it.x in 0f..300f && it.y in 0f..120f) }
        assertEquals(5f, lines.minOf { it.x }, 1e-4f)
        assertEquals(295f, lines.maxOf { it.x }, 1e-4f)
        assertEquals(115f, lines.maxOf { it.y }, 1e-4f)
    }

    @Test
    fun bracketLines_scaleWithDensity() {
        val one = PhosphorGeometry.bracketLines(300f, 120f, 1f)
        val two = PhosphorGeometry.bracketLines(600f, 240f, 2f)
        one.zip(two).forEach { (a, b) ->
            assertEquals(a.x * 2f, b.x, 1e-3f)
            assertEquals(a.y * 2f, b.y, 1e-3f)
        }
    }

    @Test
    fun tickLines_skipCornerZones_andMirrorBothEdges() {
        val ticks = PhosphorGeometry.tickLines(300f, 200f, 1f)
        assertTrue(ticks.isNotEmpty() && ticks.size % 4 == 0)
        val clear = PhosphorGeometry.BRACKET_INSET_DP + PhosphorGeometry.BRACKET_ARM_DP + 2f
        ticks.forEach { assertTrue("tick ${it.y} di zona siku", it.y >= clear && it.y <= 200f - clear) }
        assertTrue(ticks.any { it.x < 20f } && ticks.any { it.x > 280f })
        assertEquals(0, PhosphorGeometry.tickLines(300f, 0f, 1f).size)
    }

    @Test
    fun ventLines_areCenteredAndEmptyOnNarrowCards() {
        val vents = PhosphorGeometry.ventLines(300f, 120f, 1f)
        assertEquals(PhosphorGeometry.VENT_COUNT * 2, vents.size)
        assertEquals(300f - vents.last().x, vents.first().x, 1e-3f) // simetris kiri-kanan
        assertEquals(0, PhosphorGeometry.ventLines(40f, 120f, 1f).size)
    }

    @Test
    fun indicatorCenters_runRightToLeftAtTheTopEdge() {
        val c = PhosphorGeometry.indicatorCenters(300f, 1f)
        assertEquals(PhosphorGeometry.INDICATOR_COUNT, c.size)
        assertTrue(c[0].x > c[1].x && c[1].x > c[2].x)
        c.forEach { assertEquals(PhosphorGeometry.INDICATOR_Y_DP, it.y, 1e-4f) }
    }

    @Test
    fun brightOrnaments_stayInsideCardPadding() {
        // Ornamen bercahaya tak boleh masuk zona isi (padding kartu terkecil = LagSpacing.lg): jarak terjauh dari tepi.
        val pad = LagSpacing.lg.value
        val g = PhosphorGeometry
        assertTrue(g.BRACKET_INSET_DP + g.BRACKET_STROKE_DP <= pad)
        assertTrue(g.TICK_INSET_DP + g.TICK_MAJOR_LEN_DP <= pad)
        assertTrue(g.VENT_INSET_DP + g.BRACKET_STROKE_DP <= pad)
        assertTrue(g.INDICATOR_Y_DP + g.INDICATOR_RADIUS_DP <= pad)
    }

    @Test
    fun glowScanlines_keepSecondaryTextReadableOnBrightestPlate() {
        val plate = PhosphorPlate.top
        val lit = PhosphorPalette.InkPrimary.copy(alpha = PhosphorGeometry.SCAN_GLOW_ALPHA).compositeOver(plate)
        assertTrue(PhosphorGeometry.SCAN_GLOW_ALPHA <= 0.05f)
        textInks.forEach { fg -> assertTrue("kontras $fg di atas garis terang < 4.5", contrast(fg, lit) >= 4.5) }
    }

    @Test
    fun brightOrnaments_areVisibleAgainstThePlate() {
        val plate = PhosphorPlate.top
        val bracket = PhosphorPalette.InkPrimary.copy(alpha = PhosphorGeometry.BRACKET_ALPHA).compositeOver(plate)
        val vent = PhosphorPalette.Amber.copy(alpha = PhosphorGeometry.VENT_ALPHA).compositeOver(plate)
        assertTrue("siku terlalu samar", contrast(bracket, plate) >= 3.0)
        assertTrue("ventilasi terlalu samar", contrast(vent, plate) >= 2.0)
    }
}
