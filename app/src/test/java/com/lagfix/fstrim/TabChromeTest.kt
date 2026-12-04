package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Batch 1.3.7: kerangka 3 tab (pudar tepi gulir, konstanta tab); 1.3.8-1.3.9: tinggi bilah, slider. Semua murni. */
class TabChromeTest {
    @Test
    fun tabConstants_areConsistent() {
        assertEquals(3, TAB_COUNT)
        assertEquals(TAB_COUNT, TAB_TITLES.size)
        assertEquals(TAB_COUNT - 1, TAB_UPDATE)
        assertEquals("Pembaruan", TAB_TITLES[TAB_UPDATE])
        // indeks 0/1 tetap = halaman pager yg tersimpan (dulu nilai `rememberSaveable`): Utama, Pengaturan
        assertEquals("LagFix (fstrim)", TAB_TITLES[0])
        assertEquals("Pengaturan", TAB_TITLES[1])
    }

    @Test
    fun barHeights_areSlimmerThanPreviousBatch_butKeepTouchTarget() {
        // Bawaan M3 = NavigationBar 80 dp, TopAppBar 64 dp; Batch 1.3.8 = 56 / 48 dp (user 1.3.9: "masih bisa dibikin
        // lebih slim lagi"). Batas bawah menjaga area sentuh item (tinggi bilah) >= 48 dp dan judul tak terpotong.
        assertTrue(NAV_BAR_HEIGHT.value < 56f)
        assertTrue(TOP_BAR_HEIGHT.value < 48f)
        assertTrue(NAV_BAR_HEIGHT.value >= 48f)
        assertTrue(TOP_BAR_HEIGHT.value >= 40f)
    }

    @Test
    fun navPillIconAndLabel_fitInsideBar() {
        // Pil (berisi ikon) + satu baris label `labelSmall` (16 sp pada skala font 1,0) harus muat di tinggi bilah.
        assertTrue(NAV_ICON_SIZE.value <= NAV_PILL_HEIGHT.value)
        assertTrue(NAV_PILL_HEIGHT.value + NAV_LABEL_LINE_DP <= NAV_BAR_HEIGHT.value)
    }

    @Test
    fun tabSlide_staysWithinMotionBudget() {
        // Aturan animasi app (Design.kt): tween berdurasi tetap, <= 300 ms per animasi.
        assertTrue(LagMotion.TAB_SLIDE_MS in 1..300)
    }

    @Test
    fun edgeFadeTop_growsWithScroll_andIsCapped() {
        assertEquals(0f, edgeFadeTopPx(0, 60f), 0f) // di puncak: tak ada pudar
        assertEquals(25f, edgeFadeTopPx(25, 60f), 0f)
        assertEquals(60f, edgeFadeTopPx(500, 60f), 0f)
        assertEquals(0f, edgeFadeTopPx(-5, 60f), 0f) // overscroll negatif tak membalik tanda
    }

    @Test
    fun edgeFadeBottom_shrinksToZeroAtEnd_andIsCapped() {
        assertEquals(60f, edgeFadeBottomPx(0, 1000, 60f), 0f)
        assertEquals(40f, edgeFadeBottomPx(960, 1000, 60f), 0f)
        assertEquals(0f, edgeFadeBottomPx(1000, 1000, 60f), 0f) // di dasar: tak ada pudar
        assertEquals(0f, edgeFadeBottomPx(1010, 1000, 60f), 0f)
    }

    @Test
    fun edgeFade_isOff_whenContentFits_orNotMeasuredYet() {
        assertEquals(0f, edgeFadeTopPx(0, 60f), 0f)
        assertEquals(0f, edgeFadeBottomPx(0, 0, 60f), 0f) // isi muat: maxValue 0
        assertEquals(0f, edgeFadeBottomPx(0, Int.MAX_VALUE, 60f), 0f) // belum diukur
    }
}
