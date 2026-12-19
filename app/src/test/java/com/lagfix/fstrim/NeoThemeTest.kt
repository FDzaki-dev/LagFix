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
        NeoFill(DesertPalette.PlateTop, DesertPalette.PlateBottom, DesertInk),
        PhosphorPlate,
        PhosphorSkin.primary.raised,
        PhosphorSkin.tonal.raised,
        PhosphorSkin.chip.raised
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

    // Batch 1.4.95 (fase 1 upgrade): spesifikasi baru = `agnostic-retro-hardware-skin.md` (bagian 1). Nilai token sasis
    // & 5 profil layar dikunci persis; `PhosphorPalette` hanyalah pemetaan nama-lama -> token baru.
    @Test
    fun chassisTokens_matchSpecExactly() {
        val c = AgnosticChassisPalette
        assertEquals(Color(0xFF101111), c.canvasBg)
        assertEquals(Color(0xFF191B1A), c.chassisBody)
        assertEquals(Color(0xFF202322), c.panelSurface)
        assertEquals(Color(0xFF111312), c.recessedSlot)
        assertEquals(Color(0x14FFFFFF), c.bevelLight)
        assertEquals(Color(0xB8000000), c.bevelDark)
        assertEquals(Color(0xFFD8D5CD), c.inkPrimary)
        assertEquals(Color(0xFF90948E), c.inkSecondary)
        assertEquals(Color(0xFF626661), c.inkEngraved)
        assertEquals(Color(0xFFE09F5A), c.ledAmber)
        assertEquals(Color(0xFFCC6B5A), c.ledTerracotta)
        assertEquals(Color(0xFF85B59B), c.ledSage)
        assertEquals(Color(0xFF76B5C5), c.ledCyan)
        assertEquals(Color(0xFFC98D55), c.stickerOchre)
    }

    @Test
    fun phosphorPalette_mapsFromChassisTokens() {
        val c = AgnosticChassisPalette
        assertEquals(c.canvasBg, PhosphorPalette.Canvas)
        assertEquals(c.chassisBody, PhosphorPalette.Surface)
        assertEquals(c.panelSurface, PhosphorPalette.Elevated)
        assertEquals(c.recessedSlot, PhosphorPalette.Recessed)
        assertEquals(c.inkPrimary, PhosphorPalette.InkBright)
        assertEquals(c.ledSage, PhosphorPalette.InkPrimary)
        assertEquals(c.ledAmber, PhosphorPalette.Amber)
        assertEquals(c.inkSecondary, PhosphorPalette.InkSecondaryText)
        assertEquals(c.inkEngraved, PhosphorPalette.InkSecondary)
    }

    @Test
    fun screenPresets_matchSpecExactly() {
        fun check(p: RetroScreenPreset, phosphor: Boolean, bg: Long, ink: Long, ink2: Long, scan: Float) {
            assertEquals(phosphor, p.phosphor)
            assertEquals(Color(bg), p.screenBg)
            assertEquals(Color(ink), p.primaryInk)
            assertEquals(Color(ink2), p.secondaryInk)
            assertEquals(scan, p.scanlineAlpha, 1e-6f)
        }
        assertEquals(5, RetroScreenPreset.values().size)
        check(RetroScreenPreset.WALNUT_HIFI, false, 0xFF1C1613, 0xFFE6D5C3, 0xFFD98A54, 0.04f)
        check(RetroScreenPreset.EINK_PAPER, false, 0xFF1D1D1B, 0xFFD2CEC2, 0xFFB8705C, 0.03f)
        check(RetroScreenPreset.SMOKED_OLED, false, 0xFF0C0E10, 0xFFCFD8DC, 0xFF76B5C5, 0.03f)
        check(RetroScreenPreset.P31_SAGE, true, 0xFF0F1512, 0xFF8FB89E, 0xFFE09F5A, 0.20f)
        check(RetroScreenPreset.P3_AMBER, true, 0xFF16110C, 0xFFDCA268, 0xFF85B59B, 0.20f)
        assertEquals(RetroScreenPreset.P31_SAGE, RetroScreenPreset.DEFAULT)
    }

    @Test
    fun screenPresets_inkIsReadableOnScreen() {
        RetroScreenPreset.values().forEach { p ->
            assertTrue("$p tinta utama < 4,5", contrast(p.primaryInk, p.screenBg) >= 4.5)
            // 4,3 (bukan 4,5): nilai spesifikasi E-Ink Paper sendiri = 4,43; teks kecil WAJIB tinta utama (fase 2).
            assertTrue("$p tinta sekunder < 4,3", contrast(p.secondaryInk, p.screenBg) >= 4.3)
        }
    }

    @Test
    fun chassisLadder_isOrderedAndScreensAreNotBrighterThanTheBody() {
        // spesifikasi: canvas < slot cekung < sasis < pelat timbul (slot sedikit LEBIH terang dari kanvas, disengaja).
        val ladder = listOf(
            PhosphorPalette.Canvas, PhosphorPalette.Recessed, PhosphorPalette.Surface, PhosphorPalette.Elevated
        ).map { luminance(it) }
        assertTrue("tangga luminansi kanvas < slot < sasis < pelat", ladder == ladder.sorted())
        assertEquals(4, ladder.toSet().size)
        RetroScreenPreset.values().forEach { assertTrue(luminance(it.screenBg) < luminance(PhosphorPalette.Elevated)) }
    }

    @Test
    fun phosphorPlate_isDistinctFromBackdrop() {
        // Tangga spesifikasi sengaja low-glare: ambang = angka terukur (pelat/kanvas 1,19; sasis/kanvas 1,09).
        assertTrue(contrast(PhosphorPalette.Elevated, PhosphorPalette.Canvas) >= 1.15)
        assertTrue(contrast(PhosphorPalette.Surface, PhosphorPalette.Canvas) >= 1.07)
    }

    @Test
    fun phosphorText_meetsWcagAaOnBrightestPlate() {
        val plate = PhosphorPlate.top
        listOf(
            PhosphorPalette.InkBright, PhosphorPalette.InkPrimary, PhosphorPalette.InkSecondaryText,
            PhosphorPalette.Amber, phosphorStatusColors.success, phosphorStatusColors.warning, phosphorScheme.error
        ).forEach { fg ->
            assertTrue("kontras $fg di atas pelat < 4.5", contrast(fg, plate) >= 4.5)
        }
        assertTrue(contrast(phosphorScheme.onSurfaceVariant, phosphorScheme.surfaceVariant) >= 4.5)
        assertTrue(contrast(PhosphorSkin.primary.text, PhosphorSkin.primary.raised.top) >= 4.5)
        assertTrue(contrast(PhosphorSkin.primary.text, PhosphorSkin.primary.sunk.top) >= 4.5)
        assertTrue(contrast(PhosphorSkin.tonal.text, PhosphorSkin.tonal.raised.top) >= 4.5)
        assertTrue(contrast(PhosphorSkin.chip.text, PhosphorSkin.chip.raised.top) >= 4.5)
        assertTrue(contrast(phosphorScheme.onPrimaryContainer, phosphorScheme.primaryContainer) >= 4.5)
        assertTrue(contrast(phosphorScheme.onSecondaryContainer, phosphorScheme.secondaryContainer) >= 4.5)
        assertTrue(contrast(phosphorScheme.onError, phosphorScheme.error) >= 4.5)
    }

    @Test
    fun phosphorSnackbar_isReadable() {
        val bg = phosphorScheme.inverseSurface
        assertTrue(contrast(phosphorScheme.inverseOnSurface, bg) >= 4.5)
        assertTrue(contrast(phosphorScheme.inversePrimary, bg) >= 4.5)
    }

    @Test
    fun phosphorSwitchKnob_hasNonTextContrastAgainstTrack() {
        val sw = PhosphorSkin.switch
        assertTrue(contrast(sw.knobOn.bottom, sw.trackOn.bottom) >= 3.0)
        assertTrue(contrast(sw.knobOff.bottom, sw.trackOff.bottom) >= 3.0)
    }

    @Test
    fun screenPreset_parse_fallsBackToDefaultAndRoundTripsNames() {
        assertEquals(RetroScreenPreset.DEFAULT, RetroScreenPreset.parse(null))
        assertEquals(RetroScreenPreset.DEFAULT, RetroScreenPreset.parse("tak_dikenal"))
        RetroScreenPreset.values().forEach { assertEquals(it, RetroScreenPreset.parse(it.name)) }
    }

    @Test
    fun screenPresets_labelsAreUniqueAndFitHalfWidthChip() {
        val labels = RetroScreenPreset.values().map { it.label }
        assertEquals(labels.size, labels.toSet().size)
        labels.forEach { assertTrue("$it terlalu panjang utk chip separuh lebar", it.length <= 14) }
    }

    @Test
    fun screenPresets_statusColorsAreReadableOnEveryScreen() {
        // baris status hero tetap berwarna status (sage/amber spesifikasi) di atas layar profil mana pun.
        RetroScreenPreset.values().forEach { p ->
            assertTrue("$p sage < 4,5", contrast(AgnosticChassisPalette.ledSage, p.screenBg) >= 4.5)
            assertTrue("$p amber < 4,5", contrast(AgnosticChassisPalette.ledAmber, p.screenBg) >= 4.5)
        }
    }

    @Test
    fun screenPresets_scanlineAlphaFollowsCategory() {
        RetroScreenPreset.values().forEach { p ->
            if (p.phosphor) assertEquals(0.20f, p.scanlineAlpha, 0f) else assertTrue("$p", p.scanlineAlpha <= 0.04f)
        }
    }
}
