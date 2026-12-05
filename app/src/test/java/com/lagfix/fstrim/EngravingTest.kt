package com.lagfix.fstrim

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * Batch 1.4.4: ornamen kartu tema berguratan GELAP (tinta bayangan) di bawah garis terang tipis. Laporan user:
 * "ciri khas ornamen setiap tema gak kelihatan, karena kehalang kartu" (latar tertutup kartu; ornamen kartu hairline
 * terang alpha 0,06-0,20 nyaris tak terlihat). Guratan gelap aman utk teks terang: hanya menggelapkan latar teks.
 */
class EngravingTest {
    private class Theme(
        val name: String,
        val plateTop: Color,
        val plateBottom: Color,
        val shadow: Color,
        val text: Color,
        val muted: Color,
        val groove: Float
    )

    private val themes = listOf(
        Theme(
            "Ember", EmberPalette.PlateTop, EmberPalette.PlateBottom, EmberInk.shadow,
            EmberPalette.Ivory, EmberPalette.IvoryMuted, EmberGeometry.GROOVE_ALPHA
        ),
        Theme(
            "Abyss", AbyssPalette.PlateTop, AbyssPalette.PlateBottom, AbyssInk.shadow,
            AbyssPalette.Foam, AbyssPalette.FoamMuted, AbyssGeometry.GROOVE_ALPHA
        ),
        Theme(
            "Desert", DesertPalette.PlateTop, DesertPalette.PlateBottom, DesertInk.shadow,
            DesertPalette.Ivory, DesertPalette.IvoryMuted, DesertGeometry.GROOVE_ALPHA
        ),
        Theme(
            "Forest", ForestPalette.PlateTop, ForestPalette.PlateBottom, ForestInk.shadow,
            ForestPalette.Mist, ForestPalette.MistMuted, ForestGeometry.GROOVE_ALPHA
        )
    )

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
    fun groove_isVisibleOnBothEndsOfEveryPlate() {
        for (t in themes) {
            for (plate in listOf(t.plateTop, t.plateBottom)) {
                val ratio = contrast(over(t.shadow, t.groove, plate), plate)
                assertTrue("${t.name}: guratan vs pelat $ratio", ratio >= 1.45)
            }
        }
    }

    @Test
    fun groove_neverHurtsLightText() {
        for (t in themes) {
            for (plate in listOf(t.plateTop, t.plateBottom)) {
                val groove = over(t.shadow, t.groove, plate)
                for (ink in listOf(t.text, t.muted)) {
                    assertTrue("${t.name}: teks di guratan", contrast(ink, groove) >= contrast(ink, plate))
                    assertTrue("${t.name}: AA di guratan", contrast(ink, groove) >= 4.5)
                }
            }
        }
    }

    @Test
    fun groove_isOneSharedStrength() {
        for (t in themes) {
            assertEquals(t.name, 0.70f, t.groove, 0.0001f)
            assertTrue(luminance(t.shadow) < luminance(t.plateBottom) * 0.2)
        }
    }
}
