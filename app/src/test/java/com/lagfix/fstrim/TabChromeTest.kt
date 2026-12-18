package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Batch 1.3.7: kerangka 3 tab (pudar tepi, konstanta); 1.3.8-1.3.9: tinggi bilah, slider; 1.4.0: kapsul. Murni. */
class TabChromeTest {
    @Test
    fun tabConstants_areConsistent() {
        assertEquals(4, TAB_COUNT)
        assertEquals(TAB_COUNT - 1, TAB_PERMISSION) // Batch 1.4.41: tab baru selalu di belakang
        assertEquals(2, TAB_UPDATE) // indeks lama tak bergeser
        assertEquals("Pembaruan", tabTitle(TAB_UPDATE))
        assertEquals("Pemantau izin", tabTitle(TAB_PERMISSION))
        // indeks 0/1 tetap = halaman pager yg tersimpan (dulu nilai `rememberSaveable`): Utama, Pengaturan
        assertEquals("LagFix (fstrim)", tabTitle(0))
        assertEquals("Pengaturan", tabTitle(1))
        // Batch 1.4.1: `TAB_TITLES.size == TAB_COUNT` (daftar kini privat) dijaga dua arah: indeks terakhir ada
        // (`tabTitle(TAB_PERMISSION)` di atas), indeks `TAB_COUNT` = galat -> judul tak bisa lebih dari `TAB_COUNT`.
        assertThrows(IndexOutOfBoundsException::class.java) { tabTitle(TAB_COUNT) }
    }

    @Test
    fun restoredTab_keepsValidIndex_andFallsBackToMainOtherwise() {
        assertEquals(0, restoredTab(0))
        assertEquals(1, restoredTab(1))
        assertEquals(TAB_PERMISSION, restoredTab(TAB_PERMISSION)) // tab terakhir tetap sah
        assertEquals(TAB_UPDATE, restoredTab(TAB_UPDATE))
        assertEquals(0, restoredTab(TAB_COUNT)) // di luar rentang (jumlah tab pernah berubah): tab Utama
        assertEquals(0, restoredTab(-1)) // data rusak
        assertEquals(0, restoredTab(Int.MAX_VALUE))
    }

    @Test
    fun restoredTab_followsGivenCount() {
        assertEquals(1, restoredTab(1, count = 2))
        assertEquals(0, restoredTab(2, count = 2))
        assertEquals(0, restoredTab(0, count = 0)) // tanpa tab: tetap 0, tak melempar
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
    fun navIconAndLabel_fitInsideIndicator() {
        // Batch 1.4.0: indikator mengelilingi ikon + satu baris label `labelSmall` (16 sp pada skala font 1,0) dan
        // = tinggi kapsul - 2 x inset; kapsul sendiri tak boleh lebih tebal dari 1.3.9.
        assertEquals(NAV_BAR_HEIGHT.value - 2f * NAV_INDICATOR_INSET.value, NAV_INDICATOR_HEIGHT.value, 0f)
        assertTrue(NAV_ICON_SIZE.value + NAV_LABEL_LINE_DP <= NAV_INDICATOR_HEIGHT.value)
        assertTrue(NAV_INDICATOR_HEIGHT.value < NAV_BAR_HEIGHT.value)
    }

    @Test
    fun navPress_staysSubtleAndWithinMotionBudget() {
        // Contoh video: kapsul membesar sedikit saat disentuh (~4%), tween pendek (aturan animasi app <= 300 ms).
        assertTrue(NAV_PRESS_SCALE > 1f && NAV_PRESS_SCALE <= 1.1f)
        assertTrue(NAV_PRESS_MS in 1..300)
    }

    @Test
    fun tabOverlap_isOneAtTab_andFadesToZeroOneTabAway() {
        assertEquals(1f, tabOverlap(1f, 1), 0f)
        assertEquals(0.5f, tabOverlap(1.5f, 1), 0f)
        assertEquals(0.5f, tabOverlap(1.5f, 2), 0f)
        assertEquals(0f, tabOverlap(0f, 2), 0f) // dua tab jauhnya: tak ada warna aksen
        assertEquals(0f, tabOverlap(3f, 1), 0f) // jauh di luar: dijepit 0, tak negatif
    }

    @Test
    fun indicatorStretch_isOneAtTab_peaksBetweenTabs_andIsSymmetric() {
        assertEquals(1f, indicatorStretch(0f), 0f)
        assertEquals(1f, indicatorStretch(2f), 0f)
        assertEquals(1f + NAV_STRETCH, indicatorStretch(0.5f), 1e-6f)
        assertEquals(1f + NAV_STRETCH, indicatorStretch(1.5f), 1e-6f)
        assertEquals(indicatorStretch(0.25f), indicatorStretch(0.75f), 1e-6f)
        assertTrue(indicatorStretch(0.25f) in 1f..(1f + NAV_STRETCH))
    }

    @Test
    fun pointerPosition_centersIndicatorUnderFinger_andClamps() {
        // lebar 400 px, 4 tab -> 100 px per tab; pusat tab ke-i = i*100 + 50
        assertEquals(0f, NavPointerMath.position(50f, 400f, 4), 1e-4f)
        assertEquals(1f, NavPointerMath.position(150f, 400f, 4), 1e-4f)
        assertEquals(1.5f, NavPointerMath.position(200f, 400f, 4), 1e-4f) // tepat di antara tab 1 dan 2
        assertEquals(3f, NavPointerMath.position(350f, 400f, 4), 1e-4f)
        assertEquals(0f, NavPointerMath.position(-40f, 400f, 4), 1e-4f) // jari keluar kiri: dijepit
        assertEquals(3f, NavPointerMath.position(900f, 400f, 4), 1e-4f) // jari keluar kanan: dijepit
        assertEquals(0f, NavPointerMath.position(50f, 0f, 4), 1e-4f) // belum diukur: aman
        assertEquals(0f, NavPointerMath.position(50f, 400f, 0), 1e-4f)
    }

    @Test
    fun pointerPosition_isContinuous() {
        var last = NavPointerMath.position(0f, 400f, 4)
        for (x in 1..400) {
            val p = NavPointerMath.position(x.toFloat(), 400f, 4)
            assertTrue("loncatan di x=$x", p - last in 0f..0.011f)
            last = p
        }
    }

    @Test
    fun tabFade_durationsFollowAnimationRule() {
        // Batch 1.4.43: aturan animasi app = tween <= 300 ms; keluar + masuk tak lebih dari satu geseran lama (300).
        assertTrue(TAB_FADE_OUT_MS in 1..300)
        assertTrue(TAB_FADE_IN_MS in 1..300)
        assertTrue(TAB_FADE_OUT_MS + TAB_FADE_IN_MS <= 300)
        assertTrue(TAB_FADE_IN_MS >= TAB_FADE_OUT_MS) // masuk sedikit lebih lembut dari keluar
    }

    @Test
    fun settleTab_picksNearestTab() {
        assertEquals(0, NavPointerMath.settleTab(0f, 4))
        assertEquals(1, NavPointerMath.settleTab(1.49f, 4))
        assertEquals(2, NavPointerMath.settleTab(1.5f, 4))
        assertEquals(3, NavPointerMath.settleTab(2.9f, 4))
        assertEquals(0, NavPointerMath.settleTab(-0.3f, 4))
        assertEquals(3, NavPointerMath.settleTab(7f, 4))
        assertEquals(0, NavPointerMath.settleTab(1f, 0)) // tanpa tab: tetap 0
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
