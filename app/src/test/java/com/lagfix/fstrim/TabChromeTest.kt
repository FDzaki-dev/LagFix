package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Batch 1.3.7: kerangka 3 tab (aturan geser, pudar tepi gulir, konstanta tab); 1.3.8: tinggi bilah. Semua murni. */
class TabChromeTest {
    private val threshold = 100f

    @Test
    fun tabConstants_areConsistent() {
        assertEquals(3, TAB_COUNT)
        assertEquals(TAB_COUNT, TAB_TITLES.size)
        assertEquals(TAB_COUNT - 1, TAB_UPDATE)
        assertEquals("Pembaruan", TAB_TITLES[TAB_UPDATE])
        // indeks 0/1 tetap = nilai `rememberSaveable` versi lama (Utama, Pengaturan)
        assertEquals("LagFix (fstrim)", TAB_TITLES[0])
        assertEquals("Pengaturan", TAB_TITLES[1])
    }

    @Test
    fun swipeLeft_goesToNextTab_untilLast() {
        assertEquals(1, swipeTargetTab(0, -threshold, threshold))
        assertEquals(2, swipeTargetTab(1, -150f, threshold))
        assertEquals(2, swipeTargetTab(2, -150f, threshold)) // tab terakhir: tetap
    }

    @Test
    fun swipeRight_goesToPreviousTab_untilFirst() {
        assertEquals(1, swipeTargetTab(2, threshold, threshold))
        assertEquals(0, swipeTargetTab(1, 150f, threshold))
        assertEquals(0, swipeTargetTab(0, 150f, threshold)) // tab pertama: tetap
    }

    @Test
    fun swipeBelowThreshold_staysPut() {
        for (tab in 0 until TAB_COUNT) {
            assertEquals(tab, swipeTargetTab(tab, -99.9f, threshold))
            assertEquals(tab, swipeTargetTab(tab, 99.9f, threshold))
            assertEquals(tab, swipeTargetTab(tab, 0f, threshold))
        }
    }

    @Test
    fun swipe_neverLeavesTabRange() {
        for (tab in 0 until TAB_COUNT) {
            for (drag in listOf(-1000f, -100f, -1f, 0f, 1f, 100f, 1000f)) {
                assertTrue(swipeTargetTab(tab, drag, threshold) in 0 until TAB_COUNT)
            }
        }
    }

    @Test
    fun barHeights_areSlimmerThanM3Defaults_butKeepTouchTarget() {
        // Batch 1.3.8 (laporan user: bilah navigasi dan header terlalu tebal): bawaan M3 = NavigationBar 80 dp,
        // TopAppBar 64 dp. Batas bawah menjaga area sentuh item (tinggi bilah) >= 48 dp dan judul tak terpotong.
        assertTrue(NAV_BAR_HEIGHT.value < 80f)
        assertTrue(TOP_BAR_HEIGHT.value < 64f)
        assertTrue(NAV_BAR_HEIGHT.value >= 48f)
        assertTrue(TOP_BAR_HEIGHT.value >= 40f)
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
