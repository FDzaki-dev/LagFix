package com.lagfix.fstrim

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class NeoThemeTest {
    private fun channel(v: Float): Double = if (v <= 0.03928f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)

    private fun luminance(c: Color): Double =
        0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun parseAppTheme_knownNames_roundTrip() {
        AppTheme.entries.forEach { assertEquals(it, parseAppTheme(it.name)) }
    }

    @Test
    fun parseAppTheme_nullOrUnknown_fallsBackToGlass() {
        assertEquals(AppTheme.GLASS, parseAppTheme(null))
        assertEquals(AppTheme.GLASS, parseAppTheme(""))
        assertEquals(AppTheme.GLASS, parseAppTheme("neo"))
        assertEquals(AppTheme.GLASS, parseAppTheme("LIGHT"))
    }

    @Test
    fun neoText_meetsWcagAaOnBrightestPlate() {
        val plate = NeoPalette.PlateTop
        listOf(
            NeoPalette.Ivory, NeoPalette.Muted, NeoPalette.Rose, NeoPalette.Sage,
            NeoPalette.Champagne, NeoPalette.Success, NeoPalette.Warning, neoScheme.error
        ).forEach { fg ->
            assertTrue("kontras $fg di atas pelat < 4.5", contrast(fg, plate) >= 4.5)
        }
        assertTrue(contrast(NeoPalette.Ivory, NeoPalette.BurgundyTop) >= 4.5)
        assertTrue(contrast(NeoPalette.Ivory, NeoPalette.BurgundyPressedBottom) >= 4.5)
        assertTrue(contrast(NeoPalette.SageText, NeoPalette.SageTop) >= 4.5)
        assertTrue(contrast(NeoPalette.Rose, NeoPalette.WellBottom) >= 4.5)
    }

    @Test
    fun neoPlate_isDistinctFromBackdrop_notBlending() {
        assertTrue(contrast(NeoPalette.PlateTop, NeoPalette.BackdropTop) >= 1.1)
        assertTrue(contrast(NeoPalette.PlateBottom, NeoPalette.BackdropBottom) >= 1.1)
    }

    @Test
    fun neoSwitchKnob_hasNonTextContrastAgainstTrack() {
        assertTrue(contrast(NeoPalette.KnobOnBottom, NeoPalette.TrackOnBottom) >= 3.0)
        assertTrue(contrast(NeoPalette.KnobOffBottom, NeoPalette.WellBottom) >= 3.0)
    }

    private val engineFills = listOf(
        NeoFill(NeoPalette.PlateTop, NeoPalette.PlateBottom, WineInk),
        NeoFill(NeoPalette.ControlTop, NeoPalette.ControlBottom, WineInk),
        NeoFill(EmberPalette.PlateTop, EmberPalette.PlateBottom, EmberInk),
        NeoFill(AbyssPalette.PlateTop, AbyssPalette.PlateBottom, AbyssInk),
        NeoFill(ForestPalette.PlateTop, ForestPalette.PlateBottom, ForestInk),
        NeoFill(DesertPalette.PlateTop, DesertPalette.PlateBottom, DesertInk)
    )

    @Test
    fun reliefTokens_stepLuminance_cavityBelowPlateBelowBevel() {
        engineFills.forEach { fill ->
            val t = reliefTokens(fill)
            assertTrue("rongga harus lebih gelap dari pelat", luminance(t.cavity) < luminance(fill.bottom))
            assertTrue("dinding harus lebih gelap dari pelat", luminance(t.wall) < luminance(fill.bottom))
            assertTrue("bevel harus lebih terang dari pelat", luminance(t.bevel) > luminance(fill.top))
            assertTrue("rim harus lebih terang dari dinding", luminance(t.rim) > luminance(t.wall))
        }
    }

    @Test
    fun reliefTokens_rimAndBevelAreVisibleAgainstDarkNeighbours() {
        engineFills.forEach { fill ->
            val t = reliefTokens(fill)
            assertTrue("rim vs dinding < 1,3", contrast(t.rim, t.wall) >= 1.3)
            assertTrue("bevel vs pelat < 1,1", contrast(t.bevel, fill.top) >= 1.1)
        }
    }

    @Test
    fun fadeBy_scalesAlphaOnly() {
        val c = Color(0xFF102030).fadeBy(0.25f)
        // Color sRGB menyimpan alpha 8-bit (0,25 -> 64/255 = 0,2510): toleransi harus selebar 1 langkah (1/255).
        assertEquals(0.25f, c.alpha, 1f / 255f)
        assertEquals(Color(0xFF102030).red, c.red, 1e-4f)
    }

    @Test
    fun neoSnackbar_isReadableOnPlumSurface() {
        val bg = neoScheme.inverseSurface
        assertTrue(contrast(neoScheme.inverseOnSurface, bg) >= 4.5)
        assertTrue(contrast(neoScheme.inversePrimary, bg) >= 4.5)
    }
}
