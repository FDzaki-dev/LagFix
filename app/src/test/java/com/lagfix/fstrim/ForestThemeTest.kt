package com.lagfix.fstrim

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/** Batch 1.2.0: tema Midnight Forest: pilihan tema, kontras, dan geometri ornamen (murni, tanpa Compose). */
class ForestThemeTest {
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
    fun appTheme_forestIsListedAndRoundTrips() {
        assertTrue(AppTheme.entries.contains(AppTheme.FOREST))
        assertEquals("Midnight Forest", AppTheme.FOREST.label)
        assertEquals(AppTheme.FOREST, parseAppTheme("FOREST"))
        assertEquals(AppTheme.GLASS, parseAppTheme("forest"))
    }

    @Test
    fun forestText_meetsWcagAaOnBrightestPlate() {
        val plate = ForestPalette.PlateTop
        listOf(
            ForestPalette.Mist, ForestPalette.MistMuted, ForestPalette.Emerald, forestScheme.secondary,
            forestScheme.tertiary, forestScheme.error, ForestPalette.Success, ForestPalette.Warning
        ).forEach { fg -> assertTrue("kontras $fg di atas pelat < 4.5", contrast(fg, plate) >= 4.5) }
        assertTrue(contrast(forestScheme.onPrimary, forestScheme.primary) >= 4.5)
        assertTrue(contrast(forestScheme.onSecondaryContainer, forestScheme.secondaryContainer) >= 4.5)
        assertTrue(contrast(forestScheme.onPrimaryContainer, forestScheme.primaryContainer) >= 4.5)
        assertTrue(contrast(forestScheme.inverseOnSurface, forestScheme.inverseSurface) >= 4.5)
        assertTrue(contrast(forestScheme.inversePrimary, forestScheme.inverseSurface) >= 4.5)
        assertTrue(contrast(forestScheme.outline, ForestPalette.PlateTop) >= 3.0)
    }

    @Test
    fun forestPlate_isDistinctFromBackdrop() {
        // Neumorphism: pelat timbul HARUS lebih terang dari latar supaya relief (bayangan + bevel) terbaca.
        assertTrue(contrast(ForestPalette.PlateTop, ForestPalette.SkyMid) >= 1.25)
        assertTrue(contrast(ForestPalette.PlateBottom, ForestPalette.GroundBottom) >= 1.25)
        assertTrue(luminance(ForestPalette.PlateTop) > luminance(ForestPalette.PlateBottom))
    }

    @Test
    fun forestInk_isDarkGreenShadowWithCoolLight() {
        assertTrue(luminance(ForestInk.shadow) < 0.01)
        assertTrue(luminance(ForestInk.inset) < 0.01)
        assertTrue(luminance(ForestInk.light) > 0.7)
        assertNotEquals(WineInk.shadow, ForestInk.shadow)
        assertNotEquals(WineInk.light, ForestInk.light)
    }

    @Test
    fun neoFill_defaultInkIsWine_forestSkinCarriesForestInk() {
        assertSame(WineInk, NeoFill(Color.Red, Color.Blue).ink)
        val k = ForestSkin
        listOf(k.primary.raised, k.primary.sunk, k.tonal.raised, k.tonal.sunk, k.chip.raised, k.chip.sunk, k.disabled)
            .plus(listOf(k.switch.trackOn, k.switch.trackOff, k.switch.knobOn, k.switch.knobOff))
            .forEach { assertSame(ForestInk, it.ink) }
    }

    @Test
    fun forestSkin_buttonAndChipTextMeetAa() {
        val k = ForestSkin
        assertTrue(contrast(k.primary.text, k.primary.raised.top) >= 4.5)
        assertTrue(contrast(k.primary.text, k.primary.sunk.bottom) >= 4.5)
        assertTrue(contrast(k.tonal.text, k.tonal.raised.top) >= 4.5)
        assertTrue(contrast(k.tonal.text, k.tonal.sunk.bottom) >= 4.5)
        assertTrue(contrast(k.chip.text, k.chip.raised.top) >= 4.5)
        assertTrue(contrast(k.chip.accent, k.chip.sunk.top) >= 4.5)
    }

    @Test
    fun forestSkin_switchKnobStandsOutFromTrack() {
        val sw = ForestSkin.switch
        assertTrue(contrast(sw.knobOn.bottom, sw.trackOn.top) >= 3.0)
        assertTrue(contrast(sw.knobOff.bottom, sw.trackOff.bottom) >= 3.0)
    }

    @Test
    fun wineSkin_keepsNeoColors() {
        assertEquals(NeoPalette.Ivory, WineSkin.primary.text)
        assertEquals(NeoPalette.BurgundyTop, WineSkin.primary.raised.top)
        assertEquals(NeoPalette.SageText, WineSkin.tonal.text)
        assertEquals(NeoPalette.Rose, WineSkin.chip.accent)
        assertEquals(NeoPalette.Muted, WineSkin.chip.text)
        assertEquals(NeoPalette.KnobOnTop, WineSkin.switch.knobOn.top)
        assertSame(WineInk, WineSkin.disabled.ink)
    }

    @Test
    fun fernWorstCase_keepsBodyTextReadable() {
        // halo + dua kelompok daun terkuat bertumpuk di atas pelat terterang
        val a = ForestGeometry.FERN_GROUP_ALPHAS
        var worst = over(ForestPalette.EmeraldLeaf, ForestGeometry.FERN_HALO_ALPHA, ForestPalette.PlateTop)
        worst = over(ForestPalette.EmeraldLeaf, a[0], worst)
        worst = over(ForestPalette.EmeraldLeaf, a[1], worst)
        assertTrue(contrast(ForestPalette.Mist, worst) >= 4.5)
        assertTrue(contrast(ForestPalette.MistMuted, worst) >= 4.5)
        assertTrue(a[0] >= a[1] && a[1] >= a[2])
    }

    @Test
    fun constellationNode_keepsPrimaryTextReadable() {
        val halo = over(ForestPalette.UltramarineSpark, ForestGeometry.NODE_HALO_ALPHA, ForestPalette.PlateTop)
        val worst = over(ForestPalette.UltramarineSpark, ForestGeometry.NODE_ALPHA, halo)
        assertTrue(contrast(ForestPalette.Mist, worst) >= 4.5)
    }

    @Test
    fun scatter_isDeterministicAndWithinRange() {
        val a = ForestGeometry.scatter(46, 7, 0.015f, 0.36f)
        val b = ForestGeometry.scatter(46, 7, 0.015f, 0.36f)
        assertEquals(46 * 3, a.size)
        assertTrue(a.contentEquals(b))
        assertTrue(!a.contentEquals(ForestGeometry.scatter(46, 8, 0.015f, 0.36f)))
        for (i in a.indices step 3) {
            assertTrue(a[i] in 0f..1f)
            assertTrue(a[i + 1] in 0.015f..0.36f)
            assertTrue(a[i + 2] in 0f..1f)
        }
    }

    @Test
    fun trees_coverWidthWithinHeightRange() {
        val width = 400f
        val t = ForestGeometry.trees(width, 29f, 66f, 108f, 23)
        assertTrue(t.size >= 3 && t.size % 3 == 0)
        assertTrue(t[0] <= 0f)
        assertTrue(t[t.size - 3] >= width)
        for (i in t.indices step 3) {
            assertTrue(t[i + 1] in 66f..108f)
            assertEquals(t[i + 1] * 0.24f, t[i + 2], 0.001f)
            if (i >= 3) assertTrue("urutan x naik", t[i] > t[i - 3])
        }
    }

    @Test
    fun fernLeaves_comeInPairsInsideSpriteReach() {
        val leaves = ForestGeometry.fernLeaves()
        assertEquals(16, leaves.size)
        leaves.forEach {
            assertTrue(it.length in 0.05f..0.31f)
            assertTrue(it.group in 0..2)
            assertTrue(it.baseX in 0f..1.1f && it.baseY in -0.1f..1f)
        }
        assertEquals(setOf(0, 1, 2), leaves.map { it.group }.toSet())
        for (i in leaves.indices step 2) assertNotEquals(leaves[i].angleDeg, leaves[i + 1].angleDeg, 0.01f)
    }

    @Test
    fun spine_startsAtCornerAndEndsAtTip() {
        val s = ForestGeometry.SPINE
        val start = ForestGeometry.spinePoint(0f)
        val end = ForestGeometry.spinePoint(1f)
        assertEquals(s[0], start[0], 1e-5f)
        assertEquals(s[1], start[1], 1e-5f)
        assertEquals(s[6], end[0], 1e-5f)
        assertEquals(s[7], end[1], 1e-5f)
    }

    @Test
    fun leafControls_tipLiesAlongLeafDirectionAndReturnsToBase() {
        val leaf = FernLeaf(0.5f, 0.2f, 30f, 0.2f, 0)
        val c = ForestGeometry.leafControls(leaf)
        assertEquals(12, c.size)
        assertEquals(0.5f, c[0], 1e-5f)
        assertEquals(0.2f, c[1], 1e-5f)
        val rad = Math.toRadians(30.0)
        assertEquals(0.5f + 0.2f * cos(rad).toFloat(), c[6], 1e-4f)
        assertEquals(0.2f + 0.2f * sin(rad).toFloat(), c[7], 1e-4f)
        assertEquals(0.2f, hypot(c[6] - c[0], c[7] - c[1]), 1e-4f)
    }

    @Test
    fun sparkle_isSymmetricAroundCenter() {
        val p = ForestGeometry.sparkle(10f, 20f, 4f)
        assertEquals(16, p.size)
        for (i in 0 until 4) {
            assertEquals(20f, p[i * 2] + p[(i + 4) * 2], 1e-4f)
            assertEquals(40f, p[i * 2 + 1] + p[(i + 4) * 2 + 1], 1e-4f)
        }
    }

    @Test
    fun constellation_edgesReferenceExistingNodes() {
        val nodes = ForestGeometry.CONSTELLATION_NODES.size / 3
        assertEquals(0, ForestGeometry.CONSTELLATION_NODES.size % 3)
        assertEquals(0, ForestGeometry.CONSTELLATION_EDGES.size % 2)
        assertTrue(ForestGeometry.CONSTELLATION_EDGES.all { it in 0 until nodes })
    }

    @Test
    fun spruceProfile_isClockwiseFromLeftBaseToRightBase() {
        val p = ForestGeometry.SPRUCE
        assertEquals(0, p.size % 2)
        assertEquals(-1f, p[0], 0f)
        assertEquals(1f, p[p.size - 2], 0f)
        assertEquals(1f, p[1], 0f)
        assertEquals(1f, p[p.size - 1], 0f)
        val tip = (0 until p.size / 2).minByOrNull { p[it * 2 + 1] }!!
        assertEquals(0f, p[tip * 2], 0f)
    }
}
