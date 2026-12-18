package com.lagfix.fstrim

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Ringkasan baris lipat tampil SATU baris di bawah judul (kolom kartu ~ 280 dp, bodySmall): batas karakter yang aman
// supaya tak membungkus/terpotong (permintaan user 1.4.16: "tidak ada teks yang terbungkus/ellipsis").
private const val SUMMARY_MAX_CHARS = 22

/**
 * Batch 1.4.15: teks tab Pengaturan yang bergantung pada keadaan (murni, tanpa Android/Compose).
 * Batch 1.4.17: + keputusan baris lipat (mana yang terbuka) dan ringkasan satu baris tiap baris.
 */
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

    @Test
    fun toggleSection_opensTappedAndClosesTheOthers() {
        assertEquals(SettingsSection.THEME, toggleSection(null, SettingsSection.THEME))
        assertNull(toggleSection(SettingsSection.THEME, SettingsSection.THEME)) // ketuk lagi = menutup
        // hanya satu terbuka: membuka bagian lain menutup yang sebelumnya
        assertEquals(SettingsSection.INFO, toggleSection(SettingsSection.THEME, SettingsSection.INFO))
        assertEquals(SettingsSection.KEEP_ALIVE, toggleSection(SettingsSection.BOOT_TRIM, SettingsSection.KEEP_ALIVE))
    }

    @Test
    fun keepAliveSummary_surfacesWhatNeedsAttentionFirst() {
        // dibatasi Android menang atas semuanya
        val restricted = keepAliveSummary(batteryUnrestricted = true, backgroundRestricted = true, guardOn = true)
        assertEquals(SectionSummary("Dibatasi Android", needsAttention = true), restricted)
        // baterai belum diizinkan menang atas penjaga menyala
        val battery = keepAliveSummary(batteryUnrestricted = false, backgroundRestricted = false, guardOn = true)
        assertEquals(SectionSummary("Perlu izin baterai", needsAttention = true), battery)
        // sisanya = kabar baik, tanpa warna peringatan
        val guard = keepAliveSummary(batteryUnrestricted = true, backgroundRestricted = false, guardOn = true)
        assertEquals(SectionSummary("Penjaga aktif"), guard)
        val free = keepAliveSummary(batteryUnrestricted = true, backgroundRestricted = false, guardOn = false)
        assertEquals(SectionSummary("Baterai sudah bebas"), free)
        assertFalse(guard.needsAttention || free.needsAttention)
    }

    @Test
    fun bootTrimSummary_followsTheSameOrderAsTheStatusLine() {
        assertEquals("Perlu Shizuku", bootTrimSummary(shizukuReady = false, reading = BootTrimReading.Unset))
        assertEquals("Membaca…", bootTrimSummary(shizukuReady = true, reading = null))
        assertEquals("Bawaan Android", bootTrimSummary(true, BootTrimReading.Unset))
        assertEquals("Aktif", bootTrimSummary(true, BootTrimReading.Value(BootTrimSetting.EVERY_REBOOT_MS)))
        assertEquals("Nilai lain", bootTrimSummary(true, BootTrimReading.Value(259_200_000L)))
        assertEquals("Tidak terbaca", bootTrimSummary(true, BootTrimReading.Unreadable("x")))
    }

    @Test
    fun historySummary_countsRecordedRunsAndShowsRetentionLimit() {
        assertEquals("Belum ada \u00B7 maks 30", historySummary(0))
        // jumlah tak masuk akal tak pernah tampil "-1 proses"
        assertEquals("Belum ada \u00B7 maks 30", historySummary(-1))
        assertEquals("1 proses \u00B7 maks 30", historySummary(1))
        assertEquals("30 proses \u00B7 maks 30", historySummary(30)) // batas Riwayat (Prefs)
    }

    @Test
    fun historyRetention_matchesPrefsLogLimit() {
        val prefs = File("src/main/java/com/lagfix/fstrim/Prefs.kt").readText()
        val limit = Regex("""LOG_MAX_LINES\s*=\s*(\d+)""").find(prefs)?.groupValues?.get(1)?.toInt()
        assertEquals(limit, HISTORY_RETENTION_MAX)
    }

    @Test
    fun showAdvancedSchedule_opensOnlyForCustomIntervalOrRadicalMode() {
        val presets = listOf(360L, 720L, 1_440L, 4_320L, 10_080L) // 6 jam .. 7 hari, dalam menit
        assertFalse(showAdvancedSchedule(1_440L, radical = false, presetMinutes = presets))
        assertTrue(showAdvancedSchedule(45L, radical = false, presetMinutes = presets)) // jarak sendiri terlihat
        assertTrue(showAdvancedSchedule(1_440L, radical = true, presetMinutes = presets)) // mode sangat sering menyala
    }

    @Test
    fun rowSummaries_stayShortSoTheyNeverWrap() {
        val flags = listOf(true, false)
        val all = buildList {
            for (battery in flags) for (restricted in flags) for (guardOn in flags) {
                add(keepAliveSummary(battery, restricted, guardOn).text)
            }
            for (ready in flags) {
                listOf(
                    null, BootTrimReading.Unset, BootTrimReading.Value(1L), BootTrimReading.Value(5L),
                    BootTrimReading.Unreadable("x")
                ).forEach { add(bootTrimSummary(ready, it)) }
            }
            listOf(0, 1, 30).forEach { add(historySummary(it)) }
            AppTheme.entries.forEach { add(it.label) } // nama tema = ringkasan baris Tampilan
        }
        all.forEach { assertTrue("\"$it\" > $SUMMARY_MAX_CHARS karakter", it.length <= SUMMARY_MAX_CHARS) }
    }

    // Batch 1.4.19 ---------------------------------------------------------------------------------------------

    @Test
    fun historyDetail_successRowDropsExitZeroAndEmptyBundle() {
        assertEquals("630 ms", historyDetail("630ms exit=0 PersistableBundle[{}]"))
        assertEquals("1,2 dtk", historyDetail("1250ms exit=0 PersistableBundle[{}]"))
        assertEquals("88 ms \u00B7 Trimmed: 3 GiB", historyDetail("88ms exit=0 Trimmed: 3 GiB"))
    }

    @Test
    fun historyDetail_keepsFailureCluesVerbatim() {
        assertEquals("1,2 dtk \u00B7 exit=1 fstrim gagal", historyDetail("1203ms exit=1 fstrim gagal"))
        assertEquals("5 ms \u00B7 exit=10 x", historyDetail("5ms exit=10 x")) // exit=10 BUKAN exit=0
        assertEquals("dilewati: Shizuku belum siap", historyDetail("dilewati: Shizuku belum siap"))
    }

    @Test
    fun historyDetail_neverReturnsBlankForNonBlankInput() {
        assertEquals("exit=0", historyDetail("exit=0"))
        assertEquals("", historyDetail(""))
        assertTrue(historyDetail("0ms exit=0").isNotBlank())
    }

    @Test
    fun cardSubtitles_endBeforeTheCornerOrnament() {
        for (s in listOf(SCHEDULE_SUBTITLE, UPDATE_SUBTITLE)) {
            assertTrue("$s (${s.length})", s.length <= CARD_SUBTITLE_MAX_CHARS)
        }
    }

    @Test
    fun shortenedLabels_stayShortButKeepTheirMeaning() {
        assertTrue(BATTERY_FREE_LABEL.length <= 26)
        assertTrue(GUIDE_FOLD_LABEL.length <= 26)
        assertTrue(BATTERY_FREE_LABEL.contains("Baterai"))
        assertTrue(GUIDE_FOLD_LABEL.startsWith("Tips"))
    }

    @Test
    fun keepAliveDescription_isShorterButStillDisclosesBothSideEffects() {
        assertTrue("${KEEP_ALIVE_DESCRIPTION.length} karakter", KEEP_ALIVE_DESCRIPTION.length <= 160)
        assertTrue(KEEP_ALIVE_DESCRIPTION.contains("notifikasi tetap"))
        assertTrue(KEEP_ALIVE_DESCRIPTION.contains("tak bisa disembunyikan"))
        assertTrue(KEEP_ALIVE_DESCRIPTION.contains("Recents"))
    }

    // Batch 1.4.20 ---------------------------------------------------------------------------------------------

    @Test
    fun runNowLabel_fitsOneLineInThePrimaryButton() {
        assertTrue("${RUN_NOW_LABEL.length} karakter", RUN_NOW_LABEL.length <= 20)
        assertTrue(RUNNING_LABEL.length <= 20)
        assertTrue(RUN_NOW_LABEL.startsWith("Rapikan"))
    }

    @Test
    fun textCardPadding_leavesRoomForTheBaseOrnament() {
        assertTrue(LagSpacing.xl > LagSpacing.lg)
        assertEquals(LagSpacing.xl, TextCardPadding.calculateBottomPadding())
        assertEquals(LagSpacing.lg, TextCardPadding.calculateTopPadding())
    }

    // Batch 1.4.21 ---------------------------------------------------------------------------------------------

    @Test
    fun recentsToggle_labelIsShortAndDescriptionDisclosesTheSideEffect() {
        assertTrue(RECENTS_TOGGLE_LABEL.length <= 26)
        assertTrue("${RECENTS_TOGGLE_DESCRIPTION.length} karakter", RECENTS_TOGGLE_DESCRIPTION.length <= 160)
        assertTrue(RECENTS_TOGGLE_DESCRIPTION.contains("Recents"))
        assertTrue(RECENTS_TOGGLE_DESCRIPTION.contains("ditutup")) // efek samping: layar ditutup saat ditinggalkan
        assertTrue(RECENTS_TOGGLE_DESCRIPTION.contains("dipulihkan"))
    }

    @Test
    fun keepAliveDescription_pointsToTheSeparateRecentsSwitch() {
        assertTrue(KEEP_ALIVE_DESCRIPTION.contains("atur di bawah"))
    }

    // Batch 1.4.22 ---------------------------------------------------------------------------------------------

    @Test
    fun layCopy_hasNoLeftoverJargon() {
        val all = listOf(RUN_CONFIRM_BODY, ABOUT_SUMMARY, TRIGGER_MANUAL_LABEL, TRIGGER_AUTO_LABEL, AUTOSTART_ROW_LABEL)
        for (s in all) {
            assertTrue("$s", !s.contains("fstrim", ignoreCase = true))
            assertTrue("$s", !s.contains("interval", ignoreCase = true))
        }
    }

    @Test
    fun runConfirmBody_stillDisclosesRootlessAndShizuku() {
        assertTrue(RUN_CONFIRM_BODY.contains("Tanpa root"))
        assertTrue(RUN_CONFIRM_BODY.contains("Shizuku"))
        assertTrue(RUN_CONFIRM_BODY.contains("TRIM")) // istilah teknis disebut sekali, utk yg mencari
        assertTrue(ABOUT_SUMMARY.contains("Shizuku"))
    }

    @Test
    fun triggerLabels_areDistinctAndFitOneLine() {
        assertTrue(TRIGGER_MANUAL_LABEL != TRIGGER_AUTO_LABEL)
        assertTrue(TRIGGER_MANUAL_LABEL.length <= 28)
        assertTrue(TRIGGER_AUTO_LABEL.length <= 28)
        assertTrue(AUTOSTART_ROW_LABEL.length <= 36)
    }

    // Batch 1.4.23 ---------------------------------------------------------------------------------------------

    @Test
    fun recentsBreakerNote_explainsWhatStillWorks() {
        assertTrue("${RECENTS_BREAKER_NOTE.length} karakter", RECENTS_BREAKER_NOTE.length <= 170)
        assertTrue(RECENTS_BREAKER_NOTE.contains("dimatikan"))
        assertTrue(RECENTS_BREAKER_NOTE.contains("tetap tersembunyi dari Recents"))
    }
}
