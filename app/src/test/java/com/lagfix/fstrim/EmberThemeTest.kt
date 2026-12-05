package com.lagfix.fstrim

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.math.pow

/** Batch 1.4.3: tema Ember Basalt: pilihan tema, kontras, aksen hangat/dingin, geometri murni, anggaran GPU. */
class EmberThemeTest {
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
    fun appTheme_emberIsListedAndRoundTrips() {
        assertTrue(AppTheme.entries.contains(AppTheme.EMBER))
        assertEquals("Ember Basalt", AppTheme.EMBER.label)
        assertEquals(AppTheme.EMBER, parseAppTheme("EMBER"))
        assertEquals(AppTheme.GLASS, parseAppTheme("ember"))
        assertTrue(AppTheme.EMBER.raisedControls)
    }

    @Test
    fun emberText_meetsWcagAaOnBrightestPlate() {
        val plate = EmberPalette.PlateTop
        listOf(
            EmberPalette.Ivory, EmberPalette.IvoryMuted, EmberPalette.Ember, emberScheme.secondary,
            emberScheme.tertiary, emberScheme.error, EmberPalette.Success, EmberPalette.Warning
        ).forEach { assertTrue("kontras ${contrast(it, plate)}", contrast(it, plate) >= 4.5) }
        assertTrue(contrast(emberScheme.outline, plate) >= 3.0)
        val s = emberScheme
        listOf(
            s.onPrimary to s.primary, s.onSecondary to s.secondary, s.onTertiary to s.tertiary,
            s.onPrimaryContainer to s.primaryContainer, s.onSecondaryContainer to s.secondaryContainer,
            s.onTertiaryContainer to s.tertiaryContainer, s.onError to s.error,
            s.onErrorContainer to s.errorContainer, s.inverseOnSurface to s.inverseSurface,
            s.inversePrimary to s.inverseSurface, s.onSurface to s.surface, s.onSurfaceVariant to s.surfaceVariant
        ).forEach { (fg, bg) -> assertTrue("kontras ${contrast(fg, bg)}", contrast(fg, bg) >= 4.5) }
    }

    @Test
    fun emberPlate_standsOutFromTheBasalt() {
        // Pelajaran Desert 1.3.7 ("agak mid"): pelat harus jelas lebih terang dari langit basalt di belakangnya.
        assertTrue(contrast(EmberPalette.PlateTop, EmberPalette.SkyMid) >= 1.7)
        assertTrue(contrast(EmberPalette.PlateBottom, EmberPalette.GroundBottom) >= 1.5)
        assertTrue(luminance(EmberPalette.PlateTop) > luminance(EmberPalette.PlateBottom))
        assertTrue(luminance(EmberPalette.SkyMid) > luminance(EmberPalette.GroundBottom))
        assertTrue(luminance(EmberPalette.SkyTop) > luminance(EmberPalette.GroundBottom))
    }

    @Test
    fun emberIsWarm_slateIsCool() {
        assertEquals(EmberPalette.Ember, emberScheme.primary)
        assertEquals(EmberPalette.Slate, emberScheme.secondary)
        assertEquals(EmberPalette.Ash, emberScheme.tertiary)
        assertTrue(EmberPalette.Ember.red > EmberPalette.Ember.blue + 0.25f)
        assertTrue(EmberPalette.Slate.blue > EmberPalette.Slate.red + 0.15f)
        assertTrue(EmberPalette.Ash.red > EmberPalette.Ash.blue)
        assertTrue(EmberPalette.PlateTop.red > EmberPalette.PlateTop.blue)
    }

    @Test
    fun emberInk_isDarkWarmShadowAndWarmWhiteLight() {
        assertTrue(luminance(EmberInk.shadow) < 0.01)
        assertTrue(luminance(EmberInk.inset) < 0.01)
        assertTrue(EmberInk.shadow.red >= EmberInk.shadow.blue)
        assertTrue(luminance(EmberInk.light) > 0.7)
        assertTrue(EmberInk.light.red > EmberInk.light.blue)
        assertNotEquals(WineInk.shadow, EmberInk.shadow)
        assertNotEquals(WineInk.light, EmberInk.light)
        assertNotEquals(ForestInk.shadow, EmberInk.shadow)
        assertNotEquals(ForestInk.light, EmberInk.light)
        assertNotEquals(DesertInk.shadow, EmberInk.shadow)
        assertNotEquals(DesertInk.light, EmberInk.light)
        assertNotEquals(AbyssInk.shadow, EmberInk.shadow)
        assertNotEquals(AbyssInk.light, EmberInk.light)
    }

    @Test
    fun emberSkin_carriesEmberInkEverywhere() {
        val k = EmberSkin
        listOf(
            k.primary.raised, k.primary.sunk, k.tonal.raised, k.tonal.sunk, k.chip.raised, k.chip.sunk,
            k.disabled, k.switch.trackOn, k.switch.trackOff, k.switch.knobOn, k.switch.knobOff
        ).forEach { assertSame(EmberInk, it.ink) }
    }

    @Test
    fun emberSkin_buttonAndChipTextMeetAa() {
        val k = EmberSkin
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
    fun emberSkin_switchKnobStandsOutFromTrack() {
        val sw = EmberSkin.switch
        assertTrue(contrast(sw.knobOn.bottom, sw.trackOn.top) >= 3.0)
        assertTrue(contrast(sw.knobOff.bottom, sw.trackOff.bottom) >= 3.0)
        assertTrue(luminance(sw.trackOn.bottom) > luminance(sw.trackOff.bottom))
    }

    @Test
    fun fractureWorstCase_keepsBodyTextReadable() {
        assertTrue(EmberGeometry.CRACK_MAJOR_ALPHA >= EmberGeometry.CRACK_MINOR_ALPHA)
        assertTrue(EmberGeometry.CRACK_MAJOR_ALPHA <= 0.20f)
        val plate = EmberPalette.PlateTop
        val cinder = EmberPalette.Cinder
        // Tiga retak bertumpuk di dekat sudut (mayor + dua minor): skenario terburuk teks menimpa ornamen.
        val stacked = over(
            cinder, EmberGeometry.CRACK_MINOR_ALPHA,
            over(cinder, EmberGeometry.CRACK_MINOR_ALPHA, over(cinder, EmberGeometry.CRACK_MAJOR_ALPHA, plate))
        )
        assertTrue(contrast(EmberPalette.Ivory, stacked) >= 4.5)
        assertTrue(contrast(EmberPalette.IvoryMuted, stacked) >= 4.5)
        listOf(EmberGeometry.TWIG_ALPHA, EmberGeometry.FRAME_ALPHA).forEach { alpha ->
            val under = over(cinder, alpha, over(cinder, EmberGeometry.CRACK_MAJOR_ALPHA, plate))
            assertTrue(contrast(EmberPalette.Ivory, under) >= 4.5)
            assertTrue(contrast(EmberPalette.IvoryMuted, under) >= 4.5)
        }
    }

    @Test
    fun tipAndFissure_keepPrimaryTextReadable() {
        val plate = EmberPalette.PlateTop
        assertTrue(EmberGeometry.TIP_ALPHA <= 0.26f)
        val tip = over(EmberPalette.Ember, EmberGeometry.TIP_ALPHA, plate)
        assertTrue(contrast(EmberPalette.Ivory, tip) >= 4.5)
        val fissure = over(
            EmberPalette.Ember, EmberGeometry.FISSURE_LINE_ALPHA,
            over(EmberPalette.Ember, EmberGeometry.FISSURE_GLOW_ALPHA, EmberPalette.SkyMid)
        )
        assertTrue(contrast(EmberPalette.Ivory, fissure) >= 4.5)
        assertTrue(contrast(EmberPalette.IvoryMuted, fissure) >= 4.5)
    }

    @Test
    fun scatter_isDeterministicAndInRange() {
        val a = EmberGeometry.scatter(48, 41, 0.25f, 0.98f)
        val b = EmberGeometry.scatter(48, 41, 0.25f, 0.98f)
        assertTrue(a.contentEquals(b))
        assertEquals(144, a.size)
        for (i in a.indices step 3) {
            assertTrue(a[i] in 0f..1f)
            assertTrue(a[i + 1] in 0.25f..0.98f)
            assertTrue(a[i + 2] in 0f..1f)
        }
        assertTrue(!a.contentEquals(EmberGeometry.scatter(48, 7, 0.25f, 0.98f)))
    }

    @Test
    fun crack_startsAtCornerStaysInsideAndMovesAway() {
        assertEquals(EmberGeometry.CRACK_COUNT, EmberGeometry.CRACK_ANGLES.size)
        assertEquals(EmberGeometry.CRACK_COUNT, EmberGeometry.CRACK_LENGTHS.size)
        for (index in 0 until EmberGeometry.CRACK_COUNT) {
            val c = EmberGeometry.crack(index, EmberGeometry.CRACK_SEGMENTS)
            assertEquals((EmberGeometry.CRACK_SEGMENTS + 1) * 2, c.size)
            assertEquals(1f, c[0], 0f)
            assertEquals(0f, c[1], 0f)
            var previous = 0f
            for (i in c.indices step 2) {
                assertTrue(c[i] in 0f..1f)
                assertTrue(c[i + 1] in 0f..1f)
                val distance = hypot(1f - c[i], c[i + 1])
                if (i > 0) assertTrue("retak $index titik ${i / 2}", distance > previous)
                previous = distance
            }
            assertTrue(c[c.size - 2] < c[2])
        }
        assertTrue(EmberGeometry.crack(0, 5).contentEquals(EmberGeometry.crack(0, 5)))
        assertTrue(!EmberGeometry.crack(0, 5).contentEquals(EmberGeometry.crack(1, 5)))
    }

    @Test
    fun twig_startsOnItsParentNodeWithRequestedLength() {
        assertTrue(EmberGeometry.TWIGS.isNotEmpty())
        EmberGeometry.TWIGS.forEach { spec ->
            val parent = EmberGeometry.crack(spec.crack, EmberGeometry.CRACK_SEGMENTS)
            assertTrue(spec.node in 1..EmberGeometry.CRACK_SEGMENTS)
            val t = EmberGeometry.twig(parent, spec.node, spec.turnDeg, spec.length)
            assertEquals(4, t.size)
            assertEquals(parent[spec.node * 2], t[0], 0f)
            assertEquals(parent[spec.node * 2 + 1], t[1], 0f)
            assertEquals(spec.length, hypot(t[2] - t[0], t[3] - t[1]), 1e-4f)
            assertTrue(t[2] in 0f..1f)
            assertTrue(t[3] in 0f..1f)
        }
    }

    @Test
    fun fissure_risesFromBottomAndStaysInside() {
        assertEquals(EmberGeometry.FISSURE_X.size, EmberGeometry.FISSURE_REACH.size)
        for (index in EmberGeometry.FISSURE_X.indices) {
            val f = EmberGeometry.fissure(index, EmberGeometry.FISSURE_SEGMENTS)
            assertEquals((EmberGeometry.FISSURE_SEGMENTS + 1) * 2, f.size)
            assertEquals(EmberGeometry.FISSURE_X[index], f[0], 0f)
            assertEquals(1f, f[1], 0f)
            assertEquals(1f - EmberGeometry.FISSURE_REACH[index], f[f.size - 1], 1e-4f)
            for (i in f.indices step 2) {
                assertTrue(f[i] in 0f..1f)
                if (i > 0) assertTrue(f[i + 1] < f[i - 1])
            }
        }
    }

    @Test
    fun cardSprites_stayWithinGpuBudget() {
        // Batch 1.4.3 (bukti perangkat 1.4.2: gpu Abyss 120 Hz tertinggi dari 21 sesi): maks SATU sprite per kartu.
        listOf(AbyssSprites::class.java, EmberSprites::class.java).forEach { type ->
            val bitmaps = type.declaredFields.count { it.type == ImageBitmap::class.java }
            assertEquals(type.simpleName, 1, bitmaps)
        }
    }
}
