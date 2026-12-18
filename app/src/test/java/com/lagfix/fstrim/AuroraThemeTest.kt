package com.lagfix.fstrim

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnitType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow
import kotlin.math.sqrt

// Batch 1.4.56: tema Aurora Borealis (adopsi penuh aurora-borealis-dark-theme-config.txt): token persis, kontras teks,
// relief 3D, geometri latar/kartu.
class AuroraThemeTest {
    private fun channel(v: Float): Double = if (v <= 0.03928f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)

    private fun luminance(c: Color): Double =
        0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private val reliefFills = listOf(
        AuroraPlate,
        AuroraSkin.primary.raised,
        AuroraSkin.primary.sunk,
        AuroraSkin.tonal.raised,
        AuroraSkin.chip.raised
    )

    @Test
    fun auroraTheme_isRegisteredAndRaised() {
        assertTrue(AppTheme.entries.contains(AppTheme.AURORA))
        assertEquals("Aurora Borealis", AppTheme.AURORA.label)
        assertEquals(AppTheme.AURORA, parseAppTheme("AURORA"))
        assertTrue(AppTheme.AURORA.raisedControls)
        assertNull(bakeReliefSprites(AppTheme.AURORA, Density(1f)))
    }

    @Test
    fun auroraTokens_matchSpecExactly() {
        assertEquals(Color(0xFF050811), AuroraPalette.Void)
        assertEquals(Color(0xFF090E1A), AuroraPalette.Primary)
        assertEquals(Color(0xFF0F172A), AuroraPalette.Secondary)
        assertEquals(Color(0xFF16213A), AuroraPalette.Elevated)
        assertEquals(Color(0xFF1E2C4D), AuroraPalette.Hover)
        assertEquals(Color(0xFF00F5A0), AuroraPalette.Emerald)
        assertEquals(Color(0xFF00D9F5), AuroraPalette.Cyan)
        assertEquals(Color(0xFF0ABFBC), AuroraPalette.Teal)
        assertEquals(Color(0xFF8B5CF6), AuroraPalette.Violet)
        assertEquals(Color(0xFFEC4899), AuroraPalette.Magenta)
        assertEquals(Color(0xFFE6F1FF), AuroraPalette.TextPrimary)
        assertEquals(Color(0xFF94A3B8), AuroraPalette.TextSecondary)
        assertEquals(Color(0xFF64748B), AuroraPalette.TextMuted)
        assertEquals(Color(0xFF041019), AuroraPalette.TextOnAccent)
        assertEquals(Color(0xFF1E293B), AuroraPalette.BorderSubtle)
        assertEquals(Color(0xFF2D3B55), AuroraPalette.BorderDefault)
        assertEquals(Color(0xFF10B981), AuroraPalette.Success)
        assertEquals(Color(0xFFF59E0B), AuroraPalette.Warning)
        assertEquals(Color(0xFFF43F5E), AuroraPalette.Danger)
    }

    @Test
    fun auroraSpec_forbidsPureWhiteAndPureBlackOnMainSurfaces() {
        val surfaces = listOf(
            AuroraPalette.Void, AuroraPalette.Primary, AuroraPalette.Secondary, AuroraPalette.Elevated,
            auroraScheme.background, auroraScheme.surface
        )
        surfaces.forEach { assertTrue("hitam murni", it != Color(0xFF000000)) }
        assertTrue("teks utama bukan putih murni", auroraScheme.onSurface != Color(0xFFFFFFFF))
    }

    @Test
    fun auroraLadder_isStrictlyOrdered() {
        val ladder = listOf(
            AuroraPalette.Void, AuroraPalette.Primary, AuroraPalette.Secondary, AuroraPalette.Elevated,
            AuroraPalette.Hover
        ).map { luminance(it) }
        assertTrue("tangga luminansi void < primary < secondary < elevated < hover", ladder == ladder.sorted())
        assertEquals(5, ladder.toSet().size)
    }

    @Test
    fun auroraPlate_isDistinctFromBackdrop() {
        assertTrue(contrast(AuroraPalette.Elevated, AuroraPalette.Primary) >= 1.15)
        assertTrue(contrast(AuroraPalette.Secondary, AuroraPalette.Void) >= 1.1)
    }

    @Test
    fun auroraText_meetsWcagAaOnBrightestPlate() {
        val plate = AuroraPlate.top
        listOf(
            AuroraPalette.TextPrimary, AuroraPalette.TextSecondary, AuroraPalette.Emerald, AuroraPalette.Cyan,
            AuroraPalette.Teal, AuroraPalette.VioletText, auroraStatusColors.success, auroraStatusColors.warning,
            auroraScheme.error, auroraScheme.tertiary
        ).forEach { fg ->
            assertTrue("kontras $fg di atas pelat < 4.5", contrast(fg, plate) >= 4.5)
        }
        assertTrue(contrast(auroraScheme.onSurfaceVariant, auroraScheme.surfaceVariant) >= 4.5)
        assertTrue(contrast(auroraScheme.onPrimaryContainer, auroraScheme.primaryContainer) >= 4.5)
        assertTrue(contrast(auroraScheme.onSecondaryContainer, auroraScheme.secondaryContainer) >= 4.5)
        assertTrue(contrast(auroraScheme.onTertiaryContainer, auroraScheme.tertiaryContainer) >= 4.5)
        assertTrue(contrast(auroraScheme.onTertiary, auroraScheme.tertiary) >= 4.5)
        assertTrue(contrast(auroraScheme.onError, auroraScheme.error) >= 4.5)
        assertTrue(contrast(auroraScheme.onErrorContainer, auroraScheme.errorContainer) >= 4.5)
    }

    @Test
    fun auroraButtons_haveReadableTextOnBothGradientEnds() {
        val onAccent = AuroraPalette.TextOnAccent
        listOf(
            AuroraSkin.primary.raised.top, AuroraSkin.primary.raised.bottom,
            AuroraSkin.primary.sunk.top, AuroraSkin.primary.sunk.bottom
        ).forEach { bg -> assertTrue("text-on-accent di $bg < 4.5", contrast(onAccent, bg) >= 4.5) }
        assertEquals(onAccent, AuroraSkin.primary.text)
        assertTrue(contrast(AuroraSkin.tonal.text, AuroraSkin.tonal.raised.top) >= 4.5)
        assertTrue(contrast(AuroraSkin.chip.text, AuroraSkin.chip.raised.top) >= 4.5)
        assertTrue(contrast(AuroraSkin.chip.accent, AuroraSkin.chip.raised.top) >= 4.5)
        assertTrue(contrast(AuroraSkin.chip.accent, AuroraSkin.chip.sunk.top) >= 4.5)
    }

    @Test
    fun auroraSpec_warnsAgainstWhiteTextOnBrightAccents() {
        // Spesifikasi bagian 7: teks putih terang di atas emerald/cyan = kontras rendah (alasan text-on-accent).
        assertTrue(contrast(AuroraPalette.TextPrimary, AuroraPalette.Emerald) < 3.0)
        assertTrue(contrast(AuroraPalette.TextOnAccent, AuroraPalette.Emerald) >= 13.0)
    }

    @Test
    fun auroraSnackbar_isReadable() {
        val bg = auroraScheme.inverseSurface
        assertTrue(contrast(auroraScheme.inverseOnSurface, bg) >= 4.5)
        assertTrue(contrast(auroraScheme.inversePrimary, bg) >= 4.5)
    }

    @Test
    fun auroraSwitchKnob_hasNonTextContrastAgainstTrack() {
        val sw = AuroraSkin.switch
        assertTrue(contrast(sw.knobOn.bottom, sw.trackOn.bottom) >= 3.0)
        assertTrue(contrast(sw.knobOff.bottom, sw.trackOff.bottom) >= 3.0)
    }

    @Test
    fun auroraRelief_stepsLuminance_andEdgesAreVisible() {
        reliefFills.forEach { fill ->
            val t = reliefTokens(fill)
            assertTrue("rongga harus lebih gelap dari pelat", luminance(t.cavity) < luminance(fill.bottom))
            assertTrue("dinding harus lebih gelap dari pelat", luminance(t.wall) < luminance(fill.bottom))
            assertTrue("bevel harus lebih terang dari pelat", luminance(t.bevel) > luminance(fill.top))
            assertTrue("rim harus lebih terang dari dinding", luminance(t.rim) > luminance(t.wall))
            assertTrue("rim vs dinding < 1,3", contrast(t.rim, t.wall) >= 1.3)
            assertTrue("bevel vs pelat < 1,1", contrast(t.bevel, fill.top) >= 1.1)
        }
    }

    @Test
    fun auroraTypography_followsSpecSpacingAndLineHeight() {
        val t = auroraTypography
        assertEquals(-0.02f, t.titleMedium.letterSpacing.value / t.titleMedium.fontSize.value, 1e-4f)
        assertEquals(-0.02f, t.headlineSmall.letterSpacing.value / t.headlineSmall.fontSize.value, 1e-4f)
        assertEquals(1.2f, t.titleLarge.lineHeight.value / t.titleLarge.fontSize.value, 1e-4f)
        assertEquals(0f, t.bodyMedium.letterSpacing.value, 0f)
        assertEquals(1.5f, t.bodyMedium.lineHeight.value / t.bodyMedium.fontSize.value, 1e-4f)
        assertEquals(1.5f, t.bodyLarge.lineHeight.value / t.bodyLarge.fontSize.value, 1e-4f)
    }

    @Test
    fun auroraTypography_usesOnlySpUnits() {
        // Regresi crash 1.4.56: label OutlinedTextField meng-lerp bodyLarge <-> bodySmall;
        // satuan campuran (em/sp) pada lineHeight = crash.
        val t = auroraTypography
        listOf(
            t.displayLarge, t.displayMedium, t.displaySmall, t.headlineLarge, t.headlineMedium, t.headlineSmall,
            t.titleLarge, t.titleMedium, t.titleSmall, t.bodyLarge, t.bodyMedium, t.bodySmall,
            t.labelLarge, t.labelMedium, t.labelSmall
        ).forEach { style ->
            assertEquals(TextUnitType.Sp, style.fontSize.type)
            assertEquals(TextUnitType.Sp, style.lineHeight.type)
            assertEquals(TextUnitType.Sp, style.letterSpacing.type)
        }
        // Pasangan yang benar-benar di-lerp oleh TextField: harus bisa diinterpolasi tanpa galat.
        val mid = lerp(t.bodyLarge, t.bodySmall, 0.5f)
        assertEquals(TextUnitType.Sp, mid.lineHeight.type)
    }

    @Test
    fun glowRadius_followsCssFarthestCorner() {
        // Kanvas 1000 x 2000, pusat (200, 400): sudut terjauh = (1000, 2000), jarak = sqrt(800^2 + 1600^2).
        val expected = 0.4f * sqrt(800f * 800f + 1600f * 1600f)
        assertEquals(expected, AuroraGeometry.glowRadius(1000f, 2000f, 200f, 400f, 0.4f), 0.01f)
        assertEquals(0f, AuroraGeometry.glowRadius(1000f, 2000f, 200f, 400f, 0f), 0f)
        // Pusat di kanan: sudut terjauh ada di kiri.
        val right = 0.45f * sqrt(800f * 800f + 1800f * 1800f)
        assertEquals(right, AuroraGeometry.glowRadius(1000f, 2000f, 800f, 200f, 0.45f), 0.01f)
    }

    @Test
    fun curtainDepth_isCappedAndFollowsShortCards() {
        assertEquals(30f, AuroraGeometry.curtainDepth(400f, 30f), 0f)
        assertEquals(25f, AuroraGeometry.curtainDepth(100f, 30f), 0f)
        assertEquals(0f, AuroraGeometry.curtainDepth(0f, 30f), 0f)
        assertEquals(0f, AuroraGeometry.curtainDepth(-5f, 30f), 0f)
    }

    @Test
    fun curtain_staysInsideCardPadding_andKeepsTextReadable() {
        val padding = LagSpacing.lg.value // padding isi kartu terkecil di bagian atas = 16 dp (baris lipat: 4 dp)
        assertTrue(AuroraGeometry.CURTAIN_MAX_DP <= padding)
        assertTrue("ornamen terang di bawah teks <= 0,20", AuroraGeometry.CURTAIN_ALPHA <= 0.20f)
        // Kasus terburuk: teks di baris lipat (padding atas 4 dp) tepat di bawah tirai terkuat.
        val curtain = AuroraPalette.Emerald.copy(alpha = AuroraGeometry.CURTAIN_ALPHA)
        val tinted = curtain.compositeOver(AuroraPalette.Elevated)
        assertTrue(contrast(AuroraPalette.TextPrimary, tinted) >= 4.5)
        assertTrue(contrast(AuroraPalette.TextSecondary, tinted) >= 4.5)
    }
}
