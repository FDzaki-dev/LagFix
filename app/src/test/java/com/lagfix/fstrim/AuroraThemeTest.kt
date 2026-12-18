package com.lagfix.fstrim

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnitType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow
import kotlin.math.sqrt

// Batch 1.4.56: tema Aurora Borealis (adopsi penuh aurora-borealis-dark-theme-config.txt): token persis, kontras teks,
// relief 3D, geometri latar/kartu. Batch 1.4.58: ornamen statis fase 1 (bintang, kisi, siku HUD, strip aksen).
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

    @Test
    fun lattice_followsTileCentersAndStaysInsideCanvas() {
        // 100 x 100, langkah 22, mulai (11, 11): x/y = 11, 33, 55, 77, 99 -> 25 titik urut baris.
        val dots = AuroraGeometry.lattice(100f, 100f, 22f, 11f, 11f)
        assertEquals(25, dots.size)
        assertEquals(Offset(11f, 11f), dots.first())
        assertEquals(Offset(33f, 11f), dots[1])
        assertEquals(Offset(99f, 99f), dots.last())
        assertTrue(dots.all { it.x in 0f..100f && it.y in 0f..100f })
        assertTrue(AuroraGeometry.lattice(100f, 100f, 0f, 0f, 0f).isEmpty())
        assertTrue(AuroraGeometry.lattice(100f, 100f, -22f, 0f, 0f).isEmpty())
        assertTrue(AuroraGeometry.lattice(100f, 100f, 22f, 100f, 100f).isEmpty())
    }

    @Test
    fun gridLines_areVerticalThenHorizontalPairsWithoutEdgeLine() {
        // 100 x 100, langkah 44: garis di 44 dan 88 -> 2 tegak + 2 mendatar = 4 garis = 8 titik.
        val lines = AuroraGeometry.gridLines(100f, 100f, 44f)
        assertEquals(8, lines.size)
        assertEquals(listOf(Offset(44f, 0f), Offset(44f, 100f)), lines.subList(0, 2))
        assertEquals(listOf(Offset(88f, 0f), Offset(88f, 100f)), lines.subList(2, 4))
        assertEquals(listOf(Offset(0f, 44f), Offset(100f, 44f)), lines.subList(4, 6))
        assertEquals(listOf(Offset(0f, 88f), Offset(100f, 88f)), lines.subList(6, 8))
        assertTrue(AuroraGeometry.gridLines(100f, 100f, 0f).isEmpty())
    }

    @Test
    fun starfieldAndGrid_matchSpecDimensions() {
        val g = AuroraGeometry
        assertEquals(22f, g.MICRO_STAR_STEP_DP, 0f)
        assertEquals(58f, g.CYAN_STAR_STEP_DP, 0f)
        assertEquals(44f, g.GRID_STEP_DP, 0f)
        // Titik radial-gradient berpusat di tengah ubin: 22 -> 11; 58 -> 29, digeser background-position 11, 17.
        assertEquals(g.MICRO_STAR_STEP_DP / 2f, g.MICRO_STAR_ORIGIN_DP, 0f)
        assertEquals(g.CYAN_STAR_STEP_DP / 2f + 11f, g.CYAN_STAR_ORIGIN_X_DP, 0f)
        assertEquals(g.CYAN_STAR_STEP_DP / 2f + 17f, g.CYAN_STAR_ORIGIN_Y_DP, 0f)
        assertEquals(0.11f, g.MICRO_STAR_ALPHA, 0f)
        assertEquals(0.15f, g.CYAN_STAR_ALPHA, 0f)
        assertEquals(0.36f, g.GRID_ALPHA, 0f)
        // Warna lapisan = token spesifikasi persis (rgba(230,241,255) = text-primary, rgba(30,41,59) = border-subtle).
        assertEquals(Color(230, 241, 255), AuroraPalette.TextPrimary)
        assertEquals(Color(30, 41, 59), AuroraPalette.BorderSubtle)
        assertEquals(Color(0, 217, 245), AuroraPalette.Cyan)
    }

    @Test
    fun backdropPatterns_keepTextReadableOnCanvas() {
        // Teks di luar kartu (judul, keterangan, label bilah) bisa jatuh tepat di titik bintang / garis kisi terkuat.
        val patterns = listOf(
            AuroraPalette.TextPrimary.copy(alpha = AuroraGeometry.MICRO_STAR_ALPHA),
            AuroraPalette.Cyan.copy(alpha = AuroraGeometry.CYAN_STAR_ALPHA),
            AuroraPalette.BorderSubtle.copy(alpha = AuroraGeometry.GRID_ALPHA)
        )
        for (pattern in patterns) {
            val canvas = pattern.compositeOver(AuroraPalette.Primary)
            assertTrue(contrast(AuroraPalette.TextPrimary, canvas) >= 4.5)
            assertTrue(contrast(AuroraPalette.TextSecondary, canvas) >= 4.5)
        }
    }

    @Test
    fun bracketPoints_formTwoCornersInsideCardPadding() {
        val points = AuroraGeometry.bracketPoints(300f, 200f, 6f, 8f)
        assertEquals(6, points.size)
        // Kiri-atas: ujung tegak, sudut, ujung mendatar.
        assertEquals(listOf(Offset(6f, 14f), Offset(6f, 6f), Offset(14f, 6f)), points.subList(0, 3))
        // Kanan-bawah: simetris terhadap pusat kartu.
        assertEquals(listOf(Offset(294f, 186f), Offset(294f, 194f), Offset(286f, 194f)), points.subList(3, 6))
        assertTrue(points.all { it.x in 0f..300f && it.y in 0f..200f })
    }

    @Test
    fun cardOrnaments_stayInsideCardPadding() {
        val g = AuroraGeometry
        val padding = LagSpacing.lg.value // padding isi kiri/kanan/bawah terkecil = 16 dp
        // Ujung luar siku (inset + lengan) harus menyisakan >= 2 dp sebelum teks mulai.
        assertTrue(g.BRACKET_INSET_DP + g.BRACKET_ARM_DP <= padding - 2f)
        assertTrue(g.BRACKET_STROKE_DP <= g.BRACKET_INSET_DP)
        // Strip puncak 2 dp harus muat di padding atas terkecil (baris lipat: 4 dp).
        assertTrue(g.STRIP_DP <= 4f)
        // Siku dan strip tak pernah di bawah teks, jadi tak terikat alpha 0,20; tetap di bawah penuh.
        assertTrue(g.BRACKET_ALPHA in 0f..1f && g.STRIP_ALPHA in 0f..1f)
    }

    @Test
    fun auroraPhases_matchSpecExactly() {
        val expected = listOf(
            listOf(Color(0xFF00F5A0), Color(0xFF00D9F5), Color(0xFF0ABFBC)),
            listOf(Color(0xFF00D9F5), Color(0xFF38BDF8), Color(0xFF818CF8)),
            listOf(Color(0xFFA855F7), Color(0xFF00D9F5), Color(0xFFEC4899)),
            listOf(Color(0xFFF472B6), Color(0xFF00F5A0), Color(0xFF8B5CF6))
        )
        assertEquals(expected.size, AuroraPhases.COUNT)
        expected.forEachIndexed { i, colors ->
            val phase = AuroraPhases.at(i)
            assertEquals(colors, listOf(phase.primary, phase.secondary, phase.tertiary))
        }
        assertEquals(20_000L, AuroraPhases.CYCLE_MS)
    }

    @Test
    fun auroraPhases_cycleWrapsAndLocksToFirstPhase() {
        assertEquals(1, AuroraPhases.next(0, false))
        assertEquals(0, AuroraPhases.next(3, false))
        assertEquals(0, AuroraPhases.next(2, true))
        assertEquals(0, AuroraPhases.next(0, true))
        assertSame(AuroraPhases.at(0), AuroraPhases.at(4))
        assertSame(AuroraPhases.at(3), AuroraPhases.at(-1))
    }

    @Test
    fun phaseCurtain_keepsTextReadableInEveryPhase() {
        for (i in 0 until AuroraPhases.COUNT) {
            val tint = AuroraPhases.at(i).primary.copy(alpha = AuroraGeometry.CURTAIN_ALPHA)
            val plate = tint.compositeOver(AuroraPalette.Elevated)
            assertTrue(contrast(AuroraPalette.TextPrimary, plate) >= 4.5)
            assertTrue(contrast(AuroraPalette.TextSecondary, plate) >= 4.5)
        }
    }

    @Test
    fun divider_staysThinAndAsVisibleAsTheOldOne() {
        val g = AuroraGeometry
        assertTrue(g.DIVIDER_DIAMOND_DP <= g.DIVIDER_HEIGHT_DP)
        assertTrue(g.DIVIDER_HEIGHT_DP <= 8f) // layar fixed: tiap sekat hanya menambah <= 7 dp dari 1 dp lama
        assertEquals(0.18f, g.DIVIDER_ALPHA, 0f) // = DIVIDER_ALPHA sekat lama (Design.kt)
        assertTrue(g.DIVIDER_CENTER_ALPHA >= g.DIVIDER_ALPHA)
    }
}
