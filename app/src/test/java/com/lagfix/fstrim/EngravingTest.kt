package com.lagfix.fstrim

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.math.pow

/**
 * Batch 1.4.6: relief punggungan diperkuat (badan + tepi terang diangkat sedikit, bayangan lebih tegas) dan dipakai
 * juga oleh NEO dan GLASS; tes di bawah menjaga kontras teks redup di atas badan/tepi terang di ENAM tema, geometri
 * murni ornamen NEO (kipas art-deco) dan GLASS (kisi etsa), serta anggaran GPU sprite (satu bitmap, satu `drawImage`).
 *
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

    /** Teks redup Glass (`onSurfaceVariant`) dan teks utama (`onSurface`), serta kaca terterang dekat sudut ornamen. */
    private val glassMuted = Color(0xFFC3CBEC)
    private val glassText = Color(0xFFEDF0FF)
    private val glassPlate = Color(0xFF1E3860)

    @Test
    fun ridgeLift_keepsMutedTextReadableOnAllSixThemes() {
        val tops = themes.map { Triple(it.name, it.plateTop, it.muted) } +
            Triple("Neo", NeoRidgeTop, NeoPalette.Muted) + Triple("Glass", GlassEtch, glassMuted)
        for ((name, top, muted) in tops) {
            val body = ridgeBodyColor(top)
            val rim = ridgeRimColor(top)
            assertTrue("$name: badan vs teks redup ${contrast(muted, body)}", contrast(muted, body) >= 4.5)
            assertTrue("$name: tepi vs teks redup ${contrast(muted, rim)}", contrast(muted, rim) >= 4.5)
            assertTrue("$name: tepi lebih terang dari badan", luminance(rim) > luminance(body))
            assertTrue("$name: badan lebih terang dari dasar", luminance(body) > luminance(top))
        }
    }

    @Test
    fun ridgeLift_isCappedSoRimStaysSubtle() {
        assertTrue(RIDGE_BODY_LIFT < RIDGE_RIM_LIFT)
        assertTrue("angkatan tepi <= 0,09 (Desert pada 0,10 = kontras 4,40 < AA)", RIDGE_RIM_LIFT <= 0.09f)
    }

    @Test
    fun neoRidge_standsOutByLightSideBecausePlatesAreDark() {
        // Pelat NEO sangat gelap: bayangan pekat hanya 1,22-1,39x lebih gelap, jadi timbul bertumpu pada badan terang.
        val body = ridgeBodyColor(NeoRidgeTop)
        val vsBottom = contrast(body, NeoPalette.PlateBottom)
        val vsTop = contrast(body, NeoPalette.PlateTop)
        assertTrue("badan vs pelat bawah $vsBottom", vsBottom >= 1.5)
        assertTrue("badan vs pelat atas $vsTop", vsTop >= 1.3)
        assertTrue("teks utama di tepi terang", contrast(NeoPalette.Ivory, ridgeRimColor(NeoRidgeTop)) >= 7.0)
        val shaded = over(NeoPalette.Shadow, ReliefGeometry.NEO_GROOVE_ALPHA, NeoPalette.PlateTop)
        val mutedOnShade = contrast(NeoPalette.Muted, shaded)
        assertTrue("bayangan NEO tak merusak teks", mutedOnShade >= contrast(NeoPalette.Muted, NeoPalette.PlateTop))
    }

    @Test
    fun glassEtch_isVisibleAndNeverHurtsText() {
        val body = ridgeBodyColor(GlassEtch)
        assertTrue("etsa Glass vs kaca ${contrast(body, glassPlate)}", contrast(body, glassPlate) >= 1.2)
        for (ink in listOf(glassText, glassMuted)) {
            val shaded = over(GlassEtchShadow, GLASS_ETCH_SHADOW_ALPHA, glassPlate)
            assertTrue("teks di bayangan etsa", contrast(ink, shaded) >= contrast(ink, glassPlate))
            assertTrue("AA di bayangan etsa", contrast(ink, shaded) >= 4.5)
        }
        assertTrue(luminance(GlassEtchShadow) < luminance(glassPlate) * 0.2)
    }

    private val eps = 1e-4f

    private fun inUnit(v: Float) = v >= -eps && v <= 1f + eps

    private fun radius(x: Float, y: Float): Float = hypot(1f - x, y)

    @Test
    fun fanRays_startAtInnerRadiusAndAlternateLongShort() {
        val rays = ReliefGeometry.fanRays()
        assertEquals(ReliefGeometry.FAN_RAYS * 4, rays.size)
        for (i in 0 until ReliefGeometry.FAN_RAYS) {
            val inner = radius(rays[i * 4], rays[i * 4 + 1])
            val outer = radius(rays[i * 4 + 2], rays[i * 4 + 3])
            assertEquals("sinar $i: jari-jari dalam", ReliefGeometry.FAN_INNER, inner, eps)
            val expected = if (i % 2 == 0) ReliefGeometry.FAN_LONG else ReliefGeometry.FAN_SHORT
            assertEquals("sinar $i: jari-jari luar", expected, outer, eps)
        }
        for (v in rays) assertTrue("titik sinar di dalam sprite: $v", inUnit(v))
    }

    @Test
    fun fanRays_spreadEvenlyAcrossTheQuarterPlane() {
        val n = ReliefGeometry.FAN_RAYS
        val from = ReliefGeometry.FAN_FROM_DEG
        val to = ReliefGeometry.FAN_TO_DEG
        assertEquals(from, ReliefGeometry.rayAngle(0, n, from, to), eps)
        assertEquals(to, ReliefGeometry.rayAngle(n - 1, n, from, to), eps)
        val step = ReliefGeometry.rayAngle(1, n, from, to) - from
        assertTrue("jarak sudut antar sinar > 8 derajat (relief tak menyatu)", step > 8f)
        assertEquals(5f, ReliefGeometry.rayAngle(0, 1, 5f, 80f), eps)
    }

    @Test
    fun fanArcs_sitExactlyOnTheirRadiusInsideTheSprite() {
        for (r in ReliefGeometry.FAN_ARC_RADII) {
            val arc = ReliefGeometry.fanArc(r)
            assertEquals((ReliefGeometry.FAN_ARC_STEPS + 1) * 2, arc.size)
            for (i in arc.indices step 2) {
                assertEquals("busur $r", r, radius(arc[i], arc[i + 1]), eps)
                assertTrue(inUnit(arc[i]) && inUnit(arc[i + 1]))
            }
        }
    }

    @Test
    fun fanArcs_crossRaysSoTheFanReadsAsDeco() {
        val shortest = ReliefGeometry.FAN_SHORT
        val innermost = ReliefGeometry.FAN_INNER
        for (r in ReliefGeometry.FAN_ARC_RADII) {
            assertTrue("busur $r memotong sinar pendek dan panjang", r > innermost && r < shortest)
        }
    }

    @Test
    fun lattice_hasBothFamiliesAndStaysInsideTheCornerTriangle() {
        val seg = ReliefGeometry.latticeSegments()
        assertEquals(0, seg.size % 4)
        val expected = ReliefGeometry.LATTICE_SUMS.size + ReliefGeometry.LATTICE_DIFFS.size
        assertEquals(expected, seg.size / 4)
        for (i in seg.indices step 4) {
            for (k in 0..2 step 2) {
                val p = 1f - seg[i + k]
                val q = seg[i + k + 1]
                assertTrue("p >= 0 ($p)", p >= -eps)
                assertTrue("q >= 0 ($q)", q >= -eps)
                assertTrue("p + q <= 0,90 (${p + q})", p + q <= 0.90f + eps)
            }
            val length = hypot(seg[i + 2] - seg[i], seg[i + 3] - seg[i + 1])
            assertTrue("segmen kisi cukup panjang ($length)", length > 0.05f)
        }
    }

    @Test
    fun lattice_isDeterministic() {
        assertArrayEquals(ReliefGeometry.latticeSegments(), ReliefGeometry.latticeSegments(), 0f)
        assertArrayEquals(ReliefGeometry.fanRays(), ReliefGeometry.fanRays(), 0f)
    }

    @Test
    fun latticeSpacing_keepsParallelRidgesApart() {
        val sums = ReliefGeometry.LATTICE_SUMS
        for (i in 1 until sums.size) assertTrue("jarak keluarga silang", sums[i] - sums[i - 1] >= 0.15f)
        val diffs = ReliefGeometry.LATTICE_DIFFS
        for (i in 1 until diffs.size) assertTrue("jarak keluarga sejajar", diffs[i] - diffs[i - 1] >= 0.15f)
    }

    @Test
    fun reliefSprites_stayWithinGpuBudget() {
        // Satu `drawImage` per kartu (anggaran GPU 1.4.3): holder memegang tepat SATU ImageBitmap.
        val bitmaps = ReliefSprites::class.java.declaredFields.count { it.type == ImageBitmap::class.java }
        assertEquals(1, bitmaps)
    }

    @Test
    fun otherThemesGetNoReliefSprite() {
        // Hanya NEO dan GLASS memakai berkas ini; keempat tema berornamen punya sprite sendiri (tak ganda).
        listOf(AppTheme.FOREST, AppTheme.DESERT, AppTheme.ABYSS, AppTheme.EMBER).forEach { theme ->
            assertNull(theme.name, bakeReliefSprites(theme, Density(1f)))
        }
    }
}
