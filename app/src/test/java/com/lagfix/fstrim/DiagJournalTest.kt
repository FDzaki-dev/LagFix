package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Batch 1.3.0: jurnal diagnostik tunggal (murni, tanpa Android): format entri, pemangkasan, label daftar. */
class DiagJournalTest {
    private fun journal(count: Int, bodyChars: Int): String =
        (1..count).joinToString("") { formatJournalEntry("2026-12-03 06:00:0$it", "tag$it", "x".repeat(bodyChars)) }

    @Test
    fun formatJournalEntry_hasMarkerRawBodyAndBlankLine() {
        val e = formatJournalEntry("2026-12-03 06:00:03", "process_catch", "baris1\nbaris2\n\n")
        assertEquals("=== 2026-12-03 06:00:03 | process_catch ===\nbaris1\nbaris2\n\n", e)
    }

    @Test
    fun trimJournal_belowOrAtLimit_isUnchanged() {
        val text = journal(3, 20)
        assertEquals(text, trimJournal(text, text.length))
        assertEquals(text, trimJournal(text, text.length + 100))
    }

    @Test
    fun trimJournal_cutsAtWholeEntryAndKeepsNewest() {
        val text = journal(6, 80)
        val keep = text.length / 2
        val out = trimJournal(text, keep)
        assertTrue(out.length <= keep)
        assertTrue(out.startsWith("=== "))
        assertTrue(text.endsWith(out))
        assertTrue(out.contains("| tag6 ==="))
        assertTrue(!out.contains("| tag1 ==="))
    }

    @Test
    fun trimJournal_withoutEntryMarkerAfterCut_keepsRawTail() {
        val text = "=== a | t ===\n" + "y".repeat(500)
        val out = trimJournal(text, 100)
        assertEquals(100, out.length)
        assertTrue(text.endsWith(out))
    }

    @Test
    fun trimJournal_zeroKeep_neverThrows() {
        assertEquals("", trimJournal(journal(2, 10), 0))
    }

    @Test
    fun logLabel_stripsPrefixAndExtensionOnly() {
        assertEquals("crash_20261203_060107", logLabel("LagFix_crash_20261203_060107.txt"))
        assertEquals("diag_frame_metrics_20261203_060107", logLabel("LagFix_diag_frame_metrics_20261203_060107.txt"))
        assertEquals("paket_20261203_060107", logLabel("LagFix_paket_20261203_060107.zip"))
        assertEquals("Jurnal diagnostik", logLabel("Jurnal diagnostik"))
    }

    @Test
    fun isLagFixLogName_acceptsPackageZip() {
        assertTrue(isLagFixLogName("LagFix_paket_20261203_060107.zip"))
    }
}
