package com.lagfix.fstrim

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.pow

/** Batch 1.3.5: tema Desert Titanium: pilihan tema, kontras, aksen dingin, dan geometri ornamen (murni). */
class DesertThemeTest {
    private fun channel(v: Float): Double = if (v <= 0.03928f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)

    private fun luminance(c: Color): Double =
        0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun over(fg: Color, alpha: Float, bg: Color): Color = Color(
        red = fg.red * alpha + bg.red * (1f - alpha),
        green = fg.green * alpha + bg.green * (1f - alpha),
        blue = fg.blue * alpha + bg.blue * (1f - alpha)
    )

    @Test
    fun appTheme_desertIsListedAndRoundTrips() {
        assertTrue(AppTheme.entries.contains(AppTheme.DESERT))
        assertEquals("Desert Titanium", AppTheme.DESERT.label)
        assertEquals(AppTheme.DESERT, parseAppTheme("DESERT"))
        assertEquals(AppTheme.GLASS, parseAppTheme("desert"))
        assertTrue(AppTheme.DESERT.raisedControls)
    }

    @Test
    fun desertText_meetsWcagAaOnBrightestPlate() {
        val plate = DesertPalette.PlateTop
        listOf(
            DesertPalette.Ivory, DesertPalette.IvoryMuted, DesertPalette.Ice, desertScheme.secondary,
            desertScheme.tertiary, desertScheme.error, DesertPalette.Success, DesertPalette.Warning
        ).forEach { fg -> assertTrue("kontras $fg di atas pelat < 4.5", contrast(fg, plate) >= 4.5) }
        assertTrue(contrast(desertScheme.onPrimary, desertScheme.primary) >= 4.5)
        assertTrue(contrast(desertScheme.onSecondary, desertScheme.secondary) >= 4.5)
        assertTrue(contrast(desertScheme.onTertiary, desertScheme.tertiary) >= 4.5)
        assertTrue(contrast(desertScheme.onSecondaryContainer, desertScheme.secondaryContainer) >= 4.5)
        assertTrue(contrast(desertScheme.onPrimaryContainer, desertScheme.primaryContainer) >= 4.5)
        assertTrue(contrast(desertScheme.onTertiaryContainer, desertScheme.tertiaryContainer) >= 4.5)
        assertTrue(contrast(desertScheme.inverseOnSurface, desertScheme.inverseSurface) >= 4.5)
        assertTrue(contrast(desertScheme.inversePrimary, desertScheme.inverseSurface) >= 4.5)
        assertTrue(contrast(desertScheme.outline, DesertPalette.PlateTop) >= 3.0)
    }

    @Test
    fun desertPlate_isDistinctFromBackdrop() {
        // Neumorphism: pelat timbul HARUS lebih terang dari latar supaya relief (bayangan + bevel) terbaca.
        assertTrue(contrast(DesertPalette.PlateTop, DesertPalette.SkyMid) >= 1.25)
        assertTrue(contrast(DesertPalette.PlateBottom, DesertPalette.GroundBottom) >= 1.25)
        assertTrue(luminance(DesertPalette.PlateTop) > luminance(DesertPalette.PlateBottom))
    }

    @Test
    fun accentIsCold_bodyIsWarm() {
        assertEquals(DesertPalette.Ice, desertScheme.primary)
        assertEquals(DesertPalette.Sand, desertScheme.secondary)
        assertTrue(DesertPalette.Ice.blue > DesertPalette.Ice.red + 0.25f)
        assertTrue(DesertPalette.Steel.blue > DesertPalette.Steel.red)
        assertTrue(DesertPalette.Sand.red > DesertPalette.Sand.blue + 0.15f)
        assertTrue(DesertPalette.PlateTop.red > DesertPalette.PlateTop.blue)
    }

    @Test
    fun desertInk_isNeutralShadowWithColdLight() {
        assertTrue(luminance(DesertInk.shadow) < 0.01)
        assertTrue(luminance(DesertInk.inset) < 0.01)
        assertTrue(luminance(DesertInk.light) > 0.7)
        assertTrue(DesertInk.light.blue > DesertInk.light.red)
        assertNotEquals(WineInk.shadow, DesertInk.shadow)
        assertNotEquals(WineInk.light, DesertInk.light)
        assertNotEquals(ForestInk.light, DesertInk.light)
    }

    @Test
    fun desertSkin_carriesDesertInk() {
        val k = DesertSkin
        listOf(k.primary.raised, k.primary.sunk, k.tonal.raised, k.tonal.sunk, k.chip.raised, k.chip.sunk, k.disabled)
            .plus(listOf(k.switch.trackOn, k.switch.trackOff, k.switch.knobOn, k.switch.knobOff))
            .forEach { assertSame(DesertInk, it.ink) }
    }

    @Test
    fun desertSkin_buttonAndChipTextMeetAa() {
        val k = DesertSkin
        assertTrue(contrast(k.primary.text, k.primary.raised.top) >= 4.5)
        assertTrue(contrast(k.primary.text, k.primary.sunk.bottom) >= 4.5)
        assertTrue(contrast(k.tonal.text, k.tonal.raised.top) >= 4.5)
        assertTrue(contrast(k.tonal.text, k.tonal.sunk.bottom) >= 4.5)
        assertTrue(contrast(k.chip.text, k.chip.raised.top) >= 4.5)
        assertTrue(contrast(k.chip.accent, k.chip.sunk.top) >= 4.5)
    }

    @Test
    fun desertSkin_switchKnobStandsOutFromTrack() {
        val sw = DesertSkin.switch
        assertTrue(contrast(sw.knobOn.bottom, sw.trackOn.top) >= 3.0)
        assertTrue(contrast(sw.knobOff.bottom, sw.trackOff.bottom) >= 3.0)
    }

    @Test
    fun ornamentWorstCase_keepsBodyTextReadable() {
        val a = DesertGeometry.CONTOUR_ALPHAS
        assertEquals(3, a.size)
        assertTrue(a[0] >= a[1] && a[1] >= a[2])
        // dua kelompok kontur terkuat bertumpuk di atas pelat terterang
        var worst = over(DesertPalette.Dune, a[0], DesertPalette.PlateTop)
        worst = over(DesertPalette.Dune, a[1], worst)
        assertTrue(contrast(DesertPalette.Ivory, worst) >= 4.5)
        assertTrue(contrast(DesertPalette.IvoryMuted, worst) >= 4.5)
        // baut dan tanda skala utama
        listOf(DesertGeometry.BOLT_ALPHA, DesertGeometry.TICK_MAJOR_ALPHA).forEach { alpha ->
            val spot = over(DesertPalette.Dune, alpha, DesertPalette.PlateTop)
            assertTrue(contrast(DesertPalette.Ivory, spot) >= 4.5)
            assertTrue(contrast(DesertPalette.IvoryMuted, spot) >= 4.5)
        }
        assertTrue(DesertGeometry.TICK_MAJOR_ALPHA > DesertGeometry.TICK_MINOR_ALPHA)
    }

    @Test
    fun accentContour_keepsPrimaryTextReadable() {
        val accent = over(DesertPalette.Ice, DesertGeometry.ACCENT_ALPHA, DesertPalette.PlateTop)
        assertTrue(contrast(DesertPalette.Ivory, accent) >= 4.5)
    }

    @Test
    fun scatter_isDeterministicAndWithinRange() {
        val a = DesertGeometry.scatter(40, 11, 0.015f, 0.40f)
        val b = DesertGeometry.scatter(40, 11, 0.015f, 0.40f)
        assertEquals(40 * 3, a.size)
        assertTrue(a.contentEquals(b))
        assertTrue(!a.contentEquals(DesertGeometry.scatter(40, 12, 0.015f, 0.40f)))
        for (i in a.indices step 3) {
            assertTrue(a[i] in 0f..1f)
            assertTrue(a[i + 1] in 0.015f..0.40f)
            assertTrue(a[i + 2] in 0f..1f)
        }
    }

    @Test
    fun dunes_layerOrderAndProfileStayInsideAmplitude() {
        var baseline = 0f
        var amplitude = 0f
        DesertGeometry.DUNES.forEach { layer ->
            assertTrue("lapis makin dekat = garis dasar & amplitudo naik", layer.baseline > baseline)
            assertTrue(layer.amplitudeDp > amplitude)
            baseline = layer.baseline
            amplitude = layer.amplitudeDp
            val p = DesertGeometry.duneProfile(layer, 400f, 6f)
            assertTrue(p.size % 2 == 0)
            assertEquals(0f, p[0], 0f)
            assertTrue(p[p.size - 2] >= 400f)
            for (i in p.indices step 2) {
                assertTrue(abs(p[i + 1]) <= layer.amplitudeDp + 0.001f)
                if (i >= 2) assertTrue("urutan x naik", p[i] > p[i - 2])
            }
        }
    }

    @Test
    fun contours_stayInsideSpriteAndMapToAlphaGroups() {
        for (index in 0 until DesertGeometry.CONTOUR_COUNT) {
            val c = DesertGeometry.contour(index, 24)
            assertEquals(50, c.size)
            for (i in c.indices step 2) {
                assertTrue("x kontur $index di luar sprite", c[i] in -0.0001f..1.0001f)
                assertTrue("y kontur $index di luar sprite", c[i + 1] in -0.0001f..1.0001f)
            }
            assertTrue(DesertGeometry.contourGroup(index) in DesertGeometry.CONTOUR_ALPHAS.indices)
        }
        assertTrue(DesertGeometry.CONTOUR_ACCENT_INDEX in 0 until DesertGeometry.CONTOUR_COUNT)
        assertEquals(0, DesertGeometry.contourGroup(1))
        assertEquals(1, DesertGeometry.contourGroup(2))
        assertEquals(2, DesertGeometry.contourGroup(5))
    }

    @Test
    fun rulerTicks_majorEveryFifthAndEndsAtLength() {
        val t = DesertGeometry.rulerTicks(72f, 4f, 5)
        assertEquals(19 * 2, t.size)
        assertEquals(1f, t[1], 0f)
        assertEquals(0.5f, t[3], 0f)
        assertEquals(1f, t[11], 0f)
        assertEquals(72f, t[t.size - 2], 0f)
    }

    @Test
    fun hexagon_hasSixVerticesOnCircle() {
        val h = DesertGeometry.hexagon(10f, 20f, 4f)
        assertEquals(12, h.size)
        for (i in 0 until 6) assertEquals(4f, hypot(h[i * 2] - 10f, h[i * 2 + 1] - 20f), 1e-3f)
    }

    @Test
    fun diamond_isSymmetricAroundCenter() {
        val d = DesertGeometry.diamond(10f, 20f, 4f)
        assertEquals(8, d.size)
        assertEquals(40f, d[1] + d[5], 1e-4f)
        assertEquals(20f, d[2] + d[6], 1e-4f)
    }

    @Test
    fun dialTicks_endOnOuterRadiusAndMajorsReachInward() {
        val t = DesertGeometry.dialTicks(24, 1.12f, 1.28f)
        assertEquals(24 * 4, t.size)
        for (i in 0 until 24) {
            assertEquals(1.28f, hypot(t[i * 4 + 2], t[i * 4 + 3]), 1e-3f)
            assertTrue(hypot(t[i * 4], t[i * 4 + 1]) <= 1.12f + 1e-3f)
        }
        assertTrue(hypot(t[0], t[1]) < hypot(t[4], t[5]))
    }
}
