package com.lagfix.fstrim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.Random

/** Batch 1.3.1/1.3.2: ekor logcat berbatas ukuran MENTAH (murni JVM): urutan, baris utuh, anggaran, pembersihan. */
class LogTailSpoolTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun spoolDir() = File(tmp.root, "spool")

    /** Baris bergaya logcat dgn isi acak supaya tiap baris unik (urutan & potongan awal bisa diverifikasi). */
    private fun lines(count: Int, seed: Long = 7L): String {
        val rnd = Random(seed)
        return (1..count).joinToString("") { i ->
            "12-03 06:%02d:%02d.%03d  100  200 I Tag$i: ".format(i % 60, i % 60, i % 1000) +
                (1..60).joinToString("") { "%x".format(rnd.nextInt(16)) } + "\n"
        }
    }

    private fun spoolOf(data: ByteArray, budget: Long, segment: Long, chunk: Int = 777): Pair<LogTailSpool, String> {
        val spool = LogTailSpool(spoolDir(), budget, segment)
        var pos = 0
        while (pos < data.size) {
            val n = minOf(chunk, data.size - pos)
            spool.write(data, pos, n)
            pos += n
        }
        val out = ByteArrayOutputStream()
        spool.copyTo(out)
        return spool to out.toString(Charsets.UTF_8.name())
    }

    @Test
    fun underBudget_keepsEverythingByteIdentical() {
        val text = lines(2_000)
        val (spool, copy) = spoolOf(text.toByteArray(), budget = 50L * 1024L * 1024L, segment = 64L * 1024L)
        assertEquals(text, copy)
        assertEquals(0L, spool.droppedBytes)
        assertEquals(text.toByteArray().size.toLong(), spool.totalBytes)
        spool.close()
    }

    @Test
    fun overBudget_keepsNewestWholeLinesOnly() {
        val text = lines(20_000)
        val (spool, copy) = spoolOf(text.toByteArray(), budget = 60L * 1024L, segment = 16L * 1024L)
        assertTrue(spool.droppedBytes > 0L)
        assertTrue(copy.isNotEmpty())
        assertTrue("hasil harus ekor dari aslinya", text.endsWith(copy))
        assertEquals("awal hasil harus awal baris", '\n', text[text.length - copy.length - 1])
        assertTrue(copy.endsWith(text.takeLast(80)))
        assertEquals(text.toByteArray().size.toLong(), spool.droppedBytes + copy.toByteArray().size)
        assertTrue(copy.length < text.length)
        spool.close()
    }

    @Test
    fun overBudget_keptSizeStaysWithinBudget() {
        val text = lines(20_000)
        val budget = 60L * 1024L
        val (spool, _) = spoolOf(text.toByteArray(), budget = budget, segment = 16L * 1024L)
        assertTrue(spool.keptBytes <= budget)
        assertTrue(spool.keptBytes > 0L)
        spool.close()
    }

    @Test
    fun tinyBudget_stillKeepsNewestSegment() {
        val text = "x".repeat(50_000) + "\n" + "tail\n"
        val (spool, copy) = spoolOf(text.toByteArray(), budget = 1L, segment = 1_000L)
        assertEquals("tail\n", copy)
        assertTrue(spool.droppedBytes > 0L)
        spool.close()
    }

    @Test
    fun emptyInput_copiesNothing() {
        val (spool, copy) = spoolOf(ByteArray(0), budget = 1_000L, segment = 100L)
        assertEquals("", copy)
        assertEquals(0L, spool.droppedBytes)
        assertEquals(0L, spool.totalBytes)
        spool.close()
    }

    @Test
    fun singleByteWrites_matchBulkWrites() {
        val text = lines(50)
        val spool = LogTailSpool(spoolDir(), 10L * 1024L * 1024L, 512L)
        for (b in text.toByteArray()) spool.write(b.toInt())
        val out = ByteArrayOutputStream()
        spool.copyTo(out)
        assertEquals(text, out.toString(Charsets.UTF_8.name()))
        spool.close()
    }

    @Test
    fun close_removesTemporaryFilesAndIsIdempotent() {
        val (spool, _) = spoolOf(lines(5_000).toByteArray(), budget = 10L * 1024L * 1024L, segment = 8L * 1024L)
        assertTrue(spoolDir().exists())
        spool.close()
        assertFalse(spoolDir().exists())
        spool.close()
        assertFalse(spoolDir().exists())
    }

    @Test
    fun create_wipesStaleSegmentsButNotOtherFiles() {
        spoolDir().mkdirs()
        val stale = File(spoolDir(), "seg_00001.log").apply { writeText("sisa") }
        val other = File(spoolDir(), "bukan_segmen.txt").apply { writeText("tetap") }
        val spool = LogTailSpool(spoolDir(), 1_000L, 100L)
        assertFalse(stale.exists())
        assertTrue(other.exists())
        spool.close()
    }

    @Test
    fun lineTee_overSpool_filtersWholeStreamEvenWhenHeadIsDropped() {
        val head = "12-03 05:00:00.000  1  2 I StorageManagerService: Running fstrim idle maintenance\n"
        val text = head + lines(20_000)
        val spool = LogTailSpool(spoolDir(), 60L * 1024L, 16L * 1024L)
        val tee = LogLineTee(spool)
        tee.write(text.toByteArray(), 0, text.toByteArray().size)
        val seen = tee.result().fstrim
        val out = ByteArrayOutputStream()
        spool.copyTo(out)
        assertEquals(1, seen.size)
        assertTrue(seen[0].contains("Running fstrim idle maintenance"))
        assertFalse(out.toString(Charsets.UTF_8.name()).contains("fstrim idle maintenance"))
        spool.close()
    }

    @Test
    fun copyTo_isRepeatable_sameBytesAndSameDroppedCount() {
        val text = lines(20_000)
        val spool = LogTailSpool(spoolDir(), 60L * 1024L, 16L * 1024L)
        spool.write(text.toByteArray(), 0, text.toByteArray().size)
        val first = ByteArrayOutputStream().also { spool.copyTo(it) }
        val droppedAfterFirst = spool.droppedBytes
        val second = ByteArrayOutputStream().also { spool.copyTo(it) }
        assertTrue(droppedAfterFirst > 0L)
        assertEquals(droppedAfterFirst, spool.droppedBytes)
        assertEquals(first.toString(Charsets.UTF_8.name()), second.toString(Charsets.UTF_8.name()))
        assertEquals(text.toByteArray().size.toLong(), spool.droppedBytes + second.size())
        spool.close()
    }

    @Test
    fun output_isPlainRawTail_noGzipNoMarkers() {
        val text = lines(20_000)
        val (spool, copy) = spoolOf(text.toByteArray(), budget = 60L * 1024L, segment = 16L * 1024L)
        assertTrue(text.endsWith(copy)) // persis ekor mentah: tak ada kompresi, tak ada marker tambahan
        assertTrue(copy.startsWith("12-03 06:")) // dimulai di awal baris utuh
        assertTrue(copy.toByteArray().size <= 60L * 1024L)
        spool.close()
    }

    // ---- Batch 1.3.4: hasil delete()/mkdirs() tak lagi diabaikan (SpotBugs RV_RETURN_VALUE_IGNORED_BAD_PRACTICE x3)

    /** Direktori TIDAK-KOSONG bernama [name] di dalam spool: `File.delete()` pasti gagal (juga bagi root). */
    private fun stuckEntry(name: String): File {
        val stuck = File(spoolDir(), name)
        File(stuck, "isi").apply { parentFile?.mkdirs() }.writeText("x")
        return stuck
    }

    @Test
    fun create_staleSegmentThatCannotBeDeleted_isCounted() {
        val stuck = stuckEntry("seg_00002.log")
        val spool = LogTailSpool(spoolDir(), 1_000L, 100L)
        assertEquals(1, spool.deleteFailures)
        assertTrue(stuck.exists())
        spool.close()
    }

    @Test
    fun create_staleSegmentThatDeletes_isNotCounted() {
        spoolDir().mkdirs()
        val stale = File(spoolDir(), "seg_00001.log").apply { writeText("sisa") }
        val spool = LogTailSpool(spoolDir(), 1_000L, 100L)
        assertEquals(0, spool.deleteFailures)
        assertFalse(stale.exists())
        spool.close()
    }

    @Test
    fun overBudget_evictedSegmentThatCannotBeDeleted_isCounted() {
        val spool = LogTailSpool(spoolDir(), 150L, 100L)
        spool.write(ByteArray(100) { 'a'.code.toByte() }, 0, 100) // segmen 0 tersegel (100 byte)
        val first = File(spoolDir(), "seg_00000.log")
        assertTrue(first.delete())
        File(first, "isi").apply { parentFile?.mkdirs() }.writeText("x") // kini direktori tak-kosong: delete() gagal
        spool.write(ByteArray(100) { 'b'.code.toByte() }, 0, 100) // segmen 1 tersegel: 200 > 150 -> segmen 0 dibuang
        assertEquals(1, spool.deleteFailures)
        assertEquals(100L, spool.droppedBytes)
        spool.close()
    }

    @Test
    fun write_whenSpoolDirCannotBeCreated_throwsIOExceptionNamingPath() {
        tmp.root.mkdirs()
        spoolDir().writeText("berkas biasa, bukan direktori") // mkdirs() pasti gagal: path sudah ada sbg berkas
        val spool = LogTailSpool(spoolDir(), 1_000L, 100L)
        val e = assertThrows(IOException::class.java) { spool.write(byteArrayOf(1, 2, 3), 0, 3) }
        assertTrue(e.message.orEmpty().startsWith("Direktori spool tak bisa dibuat"))
        assertTrue(e.message.orEmpty().contains(spoolDir().path))
        spool.close()
    }

    @Test
    fun copyTo_whenOutputFails_closesSegmentInputs() {
        val fdDir = File("/proc/self/fd")
        assumeTrue("butuh /proc/self/fd (Linux)", fdDir.isDirectory)
        val data = lines(2_000).toByteArray()
        val spool = LogTailSpool(spoolDir(), 10L * 1024L * 1024L, 8L * 1024L)
        spool.write(data, 0, data.size)
        val failing = object : OutputStream() {
            override fun write(b: Int) {
                throw IOException("tulis gagal")
            }

            override fun write(b: ByteArray, off: Int, len: Int) {
                throw IOException("tulis gagal")
            }
        }
        val before = fdDir.list()?.size ?: 0
        repeat(40) { assertThrows(IOException::class.java) { spool.copyTo(failing) } }
        val after = fdDir.list()?.size ?: 0
        // Kebocoran = +1 fd per panggilan (+40); sisa <20 menoleransi utas lain di JVM tes yg membuka/menutup fd.
        assertTrue("fd bocor: $before -> $after", after - before < 20)
        spool.close()
    }
}
