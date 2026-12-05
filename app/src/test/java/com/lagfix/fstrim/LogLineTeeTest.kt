package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

/** Batch 1.0.3: saringan satu-pass `LogLineTee` (pengganti dua pass `logcat | grep` yang kena batas waktu). */
class LogLineTeeTest {

    private fun feed(
        text: String,
        chunk: Int = Int.MAX_VALUE,
        fstrimMax: Int = 80,
        appMax: Int = 300
    ): Pair<LogLineTee, ByteArrayOutputStream> {
        val sink = ByteArrayOutputStream()
        val tee = LogLineTee(sink, fstrimMax, appMax)
        val bytes = text.toByteArray(Charsets.UTF_8)
        var i = 0
        while (i < bytes.size) {
            val n = minOf(chunk, bytes.size - i)
            tee.write(bytes, i, n)
            i += n
        }
        tee.result()
        return tee to sink
    }

    @Test
    fun forwardsEveryByteUnchanged() {
        val text = "12-01 16:00:00.000 1 1 I Foo: bar\n12-01 16:00:01.000 1 1 I fstrim: x\nsisa tanpa newline"
        val (_, sink) = feed(text, chunk = 7)
        assertEquals(text, sink.toString("UTF-8"))
    }

    @Test
    fun fstrimLines_matchPattern_andExcludePackageName() {
        val text = "A fstrim idle maintenance start\n" +
            "B com.lagfix.fstrim noise lagfix\n" +
            "C disk maintenance done\n" +
            "D unrelated\n"
        val (tee, _) = feed(text)
        assertEquals(listOf("A fstrim idle maintenance start", "C disk maintenance done"), tee.fstrimLines)
    }

    @Test
    fun fstrimLines_dropWindowTitleAndOtherFstrimPackages_keepSystemTraces() {
        val vri = "12-06 05:07:19.827  2817  3276 I viewroot_draw_event: [VRI[fstrim],Not drawing due to not visible]"
        val artd = "12-06 00:44:00.684 13221 13226 I artd    : GetBestInfo: /data/app/com.draco.mfstrim-Kf/base.odex"
        val vold = "12-06 03:03:59.760   484 15544 I vold    : idle maintenance completed"
        val am = "12-06 03:00:39.568  2037  2037 I ActivityManager: Idle maintenance over +19h20m55s254ms"
        val (tee, _) = feed(listOf(vri, artd, vold, am).joinToString("\n") + "\n")
        assertEquals(listOf(vold, am), tee.fstrimLines)
    }

    @Test
    fun appLines_needScopeAndEvent() {
        val text = "1 lagfix PersistentTrimService start\n" +
            "2 lagfix cuma nama tanpa peristiwa\n" +
            "3 ActivityManager am_kill foo tanpa nama paket\n" +
            "4 FGS stop dan TranManualCleanMgr\n" +
            "5 LAGFIX lifecycle huruf besar\n"
        val (tee, _) = feed(text)
        val expected = listOf(
            "1 lagfix PersistentTrimService start",
            "4 FGS stop dan TranManualCleanMgr",
            "5 LAGFIX lifecycle huruf besar"
        )
        assertEquals(expected, tee.appLines)
    }

    @Test
    fun keepsOnlyLastMatches_inOrder() {
        val text = (1..10).joinToString("") { "fstrim line $it\n" }
        val (tee, _) = feed(text, fstrimMax = 3)
        assertEquals(listOf("fstrim line 8", "fstrim line 9", "fstrim line 10"), tee.fstrimLines)
    }

    @Test
    fun lineSplitAcrossChunks_stillMatches() {
        val text = "x lagfix PersistentTrimService mulai\nfstrim idle maint sisa"
        val (tee, _) = feed(text, chunk = 1)
        assertEquals(listOf("x lagfix PersistentTrimService mulai"), tee.appLines)
        assertEquals(listOf("fstrim idle maint sisa"), tee.fstrimLines)
    }

    @Test
    fun lastLineWithoutNewline_isProcessedOnFinish() {
        val (tee, _) = feed("ujung fstrim tanpa newline")
        assertEquals(listOf("ujung fstrim tanpa newline"), tee.fstrimLines)
    }

    @Test
    fun overlongLine_isTruncatedNotCrashing() {
        val long = "fstrim " + "x".repeat(40_000)
        val (tee, sink) = feed(long + "\nfstrim ok\n")
        assertEquals(2, tee.fstrimLines.size)
        assertTrue(tee.fstrimLines[0].length <= 16 * 1024)
        assertEquals("fstrim ok", tee.fstrimLines[1])
        assertEquals(long.length + 1 + "fstrim ok\n".length, sink.size())
    }
}
