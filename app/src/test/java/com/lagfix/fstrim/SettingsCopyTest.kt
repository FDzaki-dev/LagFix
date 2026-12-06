package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Batch 1.4.15: teks tab Pengaturan yang bergantung pada keadaan (murni, tanpa Android/Compose). */
class SettingsCopyTest {
    @Test
    fun bootTrimStatusLine_shizukuNotReady_beatsAnyReading() {
        val expected = "Status saat ini: belum bisa dibaca karena Shizuku belum siap."
        assertEquals(expected, bootTrimStatusLine(shizukuReady = false, reading = null))
        assertEquals(expected, bootTrimStatusLine(shizukuReady = false, reading = BootTrimReading.Unset))
    }

    @Test
    fun bootTrimStatusLine_readingNull_meansStillReading() {
        assertEquals("Status saat ini: membaca…", bootTrimStatusLine(shizukuReady = true, reading = null))
    }

    @Test
    fun bootTrimStatusLine_unsetAndEveryReboot_useEverydayWords() {
        val unset = bootTrimStatusLine(true, BootTrimReading.Unset)
        assertEquals("Status saat ini: bawaan Android (belum diubah).", unset)
        val every = bootTrimStatusLine(true, BootTrimReading.Value(BootTrimSetting.EVERY_REBOOT_MS))
        assertTrue(every, every.contains("tiap HP dinyalakan"))
        assertTrue(every, every.contains("1 ms")) // nilai mentah tetap terlihat
    }

    @Test
    fun bootTrimStatusLine_otherValues_keepRawDescription() {
        val threeDays = bootTrimStatusLine(true, BootTrimReading.Value(259_200_000L))
        assertEquals("Status saat ini: 3 hari (259200000 ms).", threeDays)
        val unreadable = bootTrimStatusLine(true, BootTrimReading.Unreadable("x"))
        assertEquals("Status saat ini: tidak terbaca (x).", unreadable)
    }

    @Test
    fun bootTrimActionLabel_overwriteOnlyWhenValueAlreadySet() {
        assertEquals("Ganti ke tiap HP dinyalakan", bootTrimActionLabel(BootTrimReading.Value(5L)))
        assertEquals("Aktifkan saat HP dinyalakan", bootTrimActionLabel(BootTrimReading.Unset))
        assertEquals("Aktifkan saat HP dinyalakan", bootTrimActionLabel(BootTrimReading.Unreadable("x")))
        assertEquals("Aktifkan saat HP dinyalakan", bootTrimActionLabel(null))
    }

    @Test
    fun intervalMinHint_mentionsSystemLimitOnlyOutsideRadicalMode() {
        assertEquals("Minimal 1 menit.", intervalMinHint(minInterval = 1L, radical = true))
        val normal = intervalMinHint(minInterval = 15L, radical = false)
        assertEquals("Minimal 15 menit (batas sistem Android).", normal)
        assertTrue(!normal.contains("WorkManager")) // istilah teknis tak lagi dibaca user awam
    }
}
