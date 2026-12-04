package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v190: FIFO 50 berkas log (`fifoSurplus`) & pola nama berkas yang boleh dihapus (`isLagFixLogName`). */
class CrashLoggerFifoTest {

    @Test
    fun fifoSurplus_keepsNewestAndReturnsOldest() {
        val times = (1L..55L).toList()
        val surplus = fifoSurplus(times, LOG_FIFO_MAX) { it }
        assertEquals(LOG_FIFO_MAX, 50)
        assertEquals(listOf(5L, 4L, 3L, 2L, 1L), surplus)
    }

    @Test
    fun fifoSurplus_atOrBelowLimit_isEmpty() {
        assertTrue(fifoSurplus((1L..50L).toList(), LOG_FIFO_MAX) { it }.isEmpty())
        assertTrue(fifoSurplus(emptyList<Long>(), LOG_FIFO_MAX) { it }.isEmpty())
    }

    @Test
    fun fifoSurplus_equalTimes_keepsInputOrderAsNewestFirst() {
        val items = listOf("a" to 10L, "b" to 10L, "c" to 10L)
        assertEquals(listOf("c" to 10L), fifoSurplus(items, 2) { it.second })
    }

    @Test
    fun fifoSurplus_mixedSources_sortByTimeNotByInputOrder() {
        val items = listOf("media-old" to 100L, "file-new" to 900L, "media-mid" to 500L)
        assertEquals(listOf("media-old" to 100L), fifoSurplus(items, 2) { it.second })
    }

    @Test
    fun fifoSurplus_zeroOrNegativeMax_returnsEverything() {
        val items = listOf(3L, 1L, 2L)
        assertEquals(listOf(3L, 2L, 1L), fifoSurplus(items, 0) { it })
        assertEquals(listOf(3L, 2L, 1L), fifoSurplus(items, -4) { it })
    }

    @Test
    fun isLagFixLogName_acceptsLogTextAndLegacyZip() {
        assertTrue(isLagFixLogName("LagFix_diag_logcat_20261121_163248.txt"))
        assertTrue(isLagFixLogName("LagFix_crash_20261121_163248.txt"))
        assertTrue(isLagFixLogName("LagFix_diag_logcatraw_20261121_163248.zip"))
    }

    @Test
    fun isReadableLogName_hidesPackageFilesButKeepsOrdinaryLogs() {
        assertTrue(isReadableLogName("LagFix_crash_20261121_163248.txt"))
        assertTrue(isReadableLogName("LagFix_test_20261121_163248.txt"))
        assertFalse(isReadableLogName("LagFix_paket_20261203_212626_logcat.txt"))
        assertFalse(isReadableLogName("LagFix_paket_20261203_212626_info.txt"))
        assertFalse(isReadableLogName("LagFix_paket_20261204_035400.txt")) // Batch 1.3.3: SATU berkas
        assertFalse(isReadableLogName("LagFix_paket_20261203_212626.zip"))
        assertFalse(isReadableLogName(null))
        assertFalse(isReadableLogName("Other_crash.txt"))
    }

    @Test
    fun packageTextFiles_stillCountAsLogFilesForFifo() {
        assertTrue(isLagFixLogName("LagFix_paket_20261203_212626_logcat.txt"))
        assertTrue(isLagFixLogName("LagFix_paket_20261203_212626_info.txt"))
        assertTrue(isLagFixLogName("LagFix_paket_20261204_035400.txt")) // Batch 1.3.3: SATU berkas
    }

    @Test
    fun isLagFixLogName_rejectsOtherFiles() {
        assertFalse(isLagFixLogName(null))
        assertFalse(isLagFixLogName("LagFix.txt"))
        assertFalse(isLagFixLogName("lagfix_diag_x.txt"))
        assertFalse(isLagFixLogName("Other_LagFix_diag_x.txt"))
        assertFalse(isLagFixLogName("LagFix_update.apk"))
        assertFalse(isLagFixLogName("LagFix_diag_x.txt.bak"))
    }
}
