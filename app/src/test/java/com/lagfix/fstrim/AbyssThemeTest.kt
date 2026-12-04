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

/** Batch 1.4.2: tema Abyssal Teal: pilihan tema, kontras, aksen dingin/hangat, dan geometri ornamen (murni). */
class AbyssThemeTest {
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
    fun appTheme_abyssIsListedAndRoundTrips() {
        assertTrue(AppTheme.entries.contains(AppTheme.ABYSS))
        assertEquals("Abyssal Teal", AppTheme.ABYSS.label)
        assertEquals(AppTheme.ABYSS, parseAppTheme("ABYSS"))
        assertEquals(AppTheme.GLASS, parseAppTheme("abyss"))
        assertTrue(AppTheme.ABYSS.raisedControls)
    }

    @Test
    fun abyssText_meetsWcagAaOnBrightestPlate() {
        val plate = AbyssPalette.PlateTop
        listOf(
            AbyssPalette.Foam, AbyssPalette.FoamMuted, AbyssPalette.Biolume, abyssScheme.secondary,
            abyssScheme.tertiary, abyssScheme.error, AbyssPalette.Success, AbyssPalette.Warning
        ).forEach { assertTrue("kontras ${contrast(it, plate)}", contrast(it, plate) >= 4.5) }
        assertTrue(contrast(abyssScheme.outline, plate) >= 3.0)
        val s = abyssScheme
        listOf(
            s.onPrimary to s.primary, s.onSecondary to s.secondary, s.onTertiary to s.tertiary,
            s.onPrimaryContainer to s.primaryContainer, s.onSecondaryContainer to s.secondaryContainer,
            s.onTertiaryContainer to s.tertiaryContainer, s.onError to s.error,
            s.onErrorContainer to s.errorContainer, s.inverseOnSurface to s.inverseSurface,
            s.inversePrimary to s.inverseSurface, s.onSurface to s.surface, s.onSurfaceVariant to s.surfaceVariant
        ).forEach { (fg, bg) -> assertTrue("kontras ${contrast(fg, bg)}", contrast(fg, bg) >= 4.5) }
    }

    @Test
    fun abyssPlate_standsOutFromTheWater() {
        // Pelajaran Desert 1.3.7 ("agak mid"): pelat harus jelas lebih terang dari kolom air di belakangnya.
        assertTrue(contrast(AbyssPalette.PlateTop, AbyssPalette.SkyMid) >= 1.7)
        assertTrue(contrast(AbyssPalette.PlateBottom, AbyssPalette.GroundBottom) >= 1.5)
        assertTrue(luminance(AbyssPalette.PlateTop) > luminance(AbyssPalette.PlateBottom))
        assertTrue(luminance(AbyssPalette.SkyMid) > luminance(AbyssPalette.GroundBottom))
        assertTrue(luminance(AbyssPalette.SkyTop) > luminance(AbyssPalette.GroundBottom))
    }

    @Test
    fun biolumeIsCool_coralIsWarm() {
        assertEquals(AbyssPalette.Biolume, abyssScheme.primary)
        assertEquals(AbyssPalette.Coral, abyssScheme.secondary)
        assertEquals(AbyssPalette.Mist, abyssScheme.tertiary)
        assertTrue(AbyssPalette.Biolume.green > AbyssPalette.Biolume.red + 0.25f)
        assertTrue(AbyssPalette.Coral.red > AbyssPalette.Coral.blue + 0.15f)
        assertTrue(AbyssPalette.Mist.blue > AbyssPalette.Mist.red)
        assertTrue(AbyssPalette.PlateTop.blue > AbyssPalette.PlateTop.red)
    }

    @Test
    fun abyssInk_isDarkBlueShadowAndTealWhiteLight() {
        assertTrue(luminance(AbyssInk.shadow) < 0.01)
        assertTrue(luminance(AbyssInk.inset) < 0.01)
        assertTrue(AbyssInk.shadow.blue >= AbyssInk.shadow.red)
        assertTrue(luminance(AbyssInk.light) > 0.7)
        assertTrue(AbyssInk.light.green > AbyssInk.light.red)
        assertTrue(AbyssInk.light.blue > AbyssInk.light.red)
        assertNotEquals(WineInk.shadow, AbyssInk.shadow)
        assertNotEquals(WineInk.light, AbyssInk.light)
        assertNotEquals(ForestInk.shadow, AbyssInk.shadow)
        assertNotEquals(ForestInk.light, AbyssInk.light)
        assertNotEquals(DesertInk.shadow, AbyssInk.shadow)
        assertNotEquals(DesertInk.light, AbyssInk.light)
    }

    @Test
    fun abyssSkin_carriesAbyssInkEverywhere() {
        val k = AbyssSkin
        listOf(
            k.primary.raised, k.primary.sunk, k.tonal.raised, k.tonal.sunk, k.chip.raised, k.chip.sunk,
            k.disabled, k.switch.trackOn, k.switch.trackOff, k.switch.knobOn, k.switch.knobOff
        ).forEach { assertSame(AbyssInk, it.ink) }
    }

    @Test
    fun abyssSkin_buttonAndChipTextMeetAa() {
        val k = AbyssSkin
        listOf(k.primary, k.tonal).forEach { v ->
            listOf(v.raised.top, v.raised.bottom, v.sunk.top, v.sunk.bottom).forEach { bg ->
                assertTrue("kontras ${contrast(v.text, bg)}", contrast(v.text, bg) >= 4.5)
            }
        }
        assertTrue(contrast(k.chip.text, k.chip.raised.top) >= 4.5)
        assertTrue(contrast(k.chip.text, k.chip.raised.bottom) >= 4.5)
        assertTrue(contrast(k.chip.accent, k.chip.sunk.top) >= 4.5)
        assertTrue(contrast(k.chip.accent, k.chip.sunk.bottom) >= 4.5)
    }

    @Test
    fun abyssSkin_switchKnobStandsOutFromTrack() {
        val sw = AbyssSkin.switch
        assertTrue(contrast(sw.knobOn.bottom, sw.trackOn.top) >= 3.0)
        assertTrue(contrast(sw.knobOff.bottom, sw.trackOff.bottom) >= 3.0)
        assertTrue(luminance(sw.trackOn.bottom) > luminance(sw.trackOff.bottom))
    }

    @Test
    fun ornamentWorstCase_keepsBodyTextReadable() {
        val a = AbyssGeometry.RING_ALPHAS
        assertEquals(3, a.size)
        assertTrue(a[0] >= a[1] && a[1] >= a[2])
        assertTrue(a[0] <= 0.10f)
        val plate = AbyssPalette.PlateTop
        val twoRings = over(AbyssPalette.Drift, a[1], over(AbyssPalette.Drift, a[0], plate))
        assertTrue(contrast(AbyssPalette.Foam, twoRings) >= 4.5)
        assertTrue(contrast(AbyssPalette.FoamMuted, twoRings) >= 4.5)
        listOf(AbyssGeometry.BUBBLE_ALPHA, AbyssGeometry.TICK_MAJOR_ALPHA).forEach { alpha ->
            val under = over(AbyssPalette.Drift, alpha, plate)
            assertTrue(contrast(AbyssPalette.Foam, under) >= 4.5)
            assertTrue(contrast(AbyssPalette.FoamMuted, under) >= 4.5)
        }
        assertTrue(AbyssGeometry.TICK_MAJOR_ALPHA > AbyssGeometry.TICK_MINOR_ALPHA)
    }

    @Test
    fun accentAndPing_keepPrimaryTextReadable() {
        val plate = AbyssPalette.PlateTop
        val accent = over(AbyssPalette.Biolume, AbyssGeometry.ACCENT_ALPHA, plate)
        assertTrue(contrast(AbyssPalette.Foam, accent) >= 4.5)
        val ping = over(AbyssPalette.Coral, AbyssGeometry.PING_ALPHA, plate)
        assertTrue(contrast(AbyssPalette.Foam, ping) >= 4.5)
        val shaft = over(AbyssPalette.Biolume, AbyssGeometry.SHAFT_ALPHA, AbyssPalette.SkyMid)
        assertTrue(contrast(AbyssPalette.Foam, shaft) >= 4.5)
        assertTrue(contrast(AbyssPalette.FoamMuted, shaft) >= 4.5)
    }

    @Test
    fun scatter_isDeterministicAndInRange() {
        val a = AbyssGeometry.scatter(60, 17, 0.03f, 0.97f)
        val b = AbyssGeometry.scatter(60, 17, 0.03f, 0.97f)
        assertTrue(a.contentEquals(b))
        assertEquals(180, a.size)
        for (i in a.indices step 3) {
            assertTrue(a[i] in 0f..1f)
            assertTrue(a[i + 1] in 0.03f..0.97f)
            assertTrue(a[i + 2] in 0f..1f)
        }
        assertTrue(!a.contentEquals(AbyssGeometry.scatter(60, 29, 0.03f, 0.97f)))
    }

    @Test
    fun shafts_widenDownwardAndStayOrdered() {
        assertTrue(AbyssGeometry.SHAFTS.isNotEmpty())
        AbyssGeometry.SHAFTS.forEach { spec ->
            val p = AbyssGeometry.shaft(spec, 400f, 800f)
            assertEquals(8, p.size)
            assertEquals(0f, p[1], 0f)
            assertEquals(0f, p[3], 0f)
            assertEquals(spec.reach * 800f, p[5], 0.01f)
            assertEquals(spec.reach * 800f, p[7], 0.01f)
            assertTrue(p[0] < p[2])
            assertTrue(p[6] < p[4])
            assertTrue((p[4] - p[6]) > (p[2] - p[0]))
            assertTrue(spec.reach in 0.1f..1f)
        }
    }

    @Test
    fun causticRing_isClosedAndGrowsWithIndex() {
        val samples = 36
        var previousReach = 0f
        for (index in 0 until AbyssGeometry.CAUSTIC_RINGS) {
            val ring = AbyssGeometry.causticRing(index, samples)
            assertEquals((samples + 1) * 2, ring.size)
            assertEquals(ring[0], ring[ring.size - 2], 1e-3f)
            assertEquals(ring[1], ring[ring.size - 1], 1e-3f)
            var maxX = 0f
            for (i in ring.indices step 2) maxX = maxOf(maxX, abs(ring[i]))
            assertTrue(maxX > previousReach)
            previousReach = maxX
        }
        assertTrue(previousReach <= 1.05f)
    }

    @Test
    fun sonarArc_staysInsideSpriteAndSpansTopToRight() {
        for (index in AbyssGeometry.SONAR_RADII.indices) {
            val r = AbyssGeometry.SONAR_RADII[index]
            val arc = AbyssGeometry.sonarArc(index, 24)
            assertEquals(25 * 2, arc.size)
            assertEquals(0f, arc[0], 1e-4f)
            assertEquals(1f - r, arc[1], 1e-4f)
            assertEquals(r, arc[arc.size - 2], 1e-4f)
            assertEquals(1f, arc[arc.size - 1], 1e-4f)
            for (i in arc.indices step 2) {
                assertTrue(arc[i] in -1e-4f..1.0001f)
                assertTrue(arc[i + 1] in -1e-4f..1.0001f)
                assertEquals(r, hypot(arc[i], arc[i + 1] - 1f), 1e-3f)
            }
        }
    }

    @Test
    fun sonarSpokes_runBetweenInnerAndOuterRadius() {
        val spokes = AbyssGeometry.sonarSpokes(4, 0.10f, 0.88f)
        assertEquals(16, spokes.size)
        for (i in spokes.indices step 4) {
            assertEquals(0.10f, hypot(spokes[i], spokes[i + 1] - 1f), 1e-4f)
            assertEquals(0.88f, hypot(spokes[i + 2], spokes[i + 3] - 1f), 1e-4f)
        }
        assertEquals(0f, spokes[0], 1e-4f)
        assertEquals(1f, spokes[13], 1e-4f)
    }

    @Test
    fun sonarPoint_liesOnItsArc() {
        for (index in AbyssGeometry.SONAR_RADII.indices) {
            listOf(-90f, -60f, -38f, 0f).forEach { deg ->
                val p = AbyssGeometry.sonarPoint(index, deg)
                assertEquals(AbyssGeometry.SONAR_RADII[index], hypot(p[0], p[1] - 1f), 1e-4f)
            }
        }
    }

    @Test
    fun bubbleColumn_risesGrowsAndStaysInsideSprite() {
        val count = 6
        val column = AbyssGeometry.bubbleColumn(count)
        assertEquals(count * 3, column.size)
        for (i in 0 until count) {
            val x = column[i * 3]
            val y = column[i * 3 + 1]
            val r = column[i * 3 + 2]
            assertTrue(x - r >= 0f && x + r <= 1f)
            assertTrue(y - r >= 0f && y + r <= 1f)
            if (i > 0) {
                assertTrue(y < column[(i - 1) * 3 + 1])
                assertTrue(r > column[(i - 1) * 3 + 2])
            }
        }
    }
}
