package com.lagfix.fstrim

import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.Locale

private const val SPOOL_IO_BUFFER = 64 * 1024
private const val SPOOL_BYTES_PER_MIB = 1024L * 1024L
private const val SPOOL_NEWLINE: Byte = 10
private const val SPOOL_FILE_PREFIX = "seg_"

/** Byte mentah per segmen spool = granularitas pembuangan data tertua (satu segmen dibuang utuh). */
internal const val SPOOL_SEGMENT_BYTES = 2L * SPOOL_BYTES_PER_MIB

/** Indeks newline pertama di `b[0 until n]`, atau -1. */
private fun newlineIndex(b: ByteArray, n: Int): Int {
    var i = 0
    while (i < n && b[i] != SPOOL_NEWLINE) i++
    return if (i < n) i else -1
}

/**
 * Batch 1.3.1 (laporan user: paket log ~38 MiB TIDAK bisa dilampirkan karena batas unggahan 30 MB) + Batch 1.3.2
 * (perintah user: ekspor logcat WAJIB teks mentah, tanpa zip sama sekali): penampung EKOR aliran dgn anggaran ukuran
 * MENTAH ([budgetBytes] = ukuran berkas `.txt` akhir). Byte yang masuk dipecah per [segmentBytes] ke berkas sementara
 * di [dir] (tanpa kompresi); begitu jumlah byte segmen tersimpan melewati [budgetBytes], segmen TERTUA dibuang (yg
 * terbaru paling penting). Disk sementara <= [budgetBytes] + 1 segmen, memori tetap (buffer saja), tanpa pass `logcat`
 * tambahan. [copyTo] menulis ulang bagian terbaru ke tujuan dan melewati sisa baris terpotong di awal bila ada yg
 * dibuang, jadi hasilnya hanya berisi baris utuh. [copyTo] boleh dipanggil berulang (hasil & [droppedBytes] sama).
 * Pemanggil WAJIB memanggil [close] (menghapus berkas sementara) — juga bila dump galat.
 *
 * Batch 1.3.4 (SpotBugs `RV_RETURN_VALUE_IGNORED_BAD_PRACTICE` x3, CI run 53/54, direproduksi lokal): hasil `delete()`
 * dan `mkdirs()` tak lagi diabaikan. Berkas sementara yg GAGAL dihapus dihitung di [deleteFailures] (bukan diam-diam
 * tertinggal di `cacheDir`), dan direktori spool yg tak bisa dibuat menghasilkan [IOException] yg menyebut path-nya.
 */
internal class LogTailSpool(
    private val dir: File,
    private val budgetBytes: Long,
    private val segmentBytes: Long = SPOOL_SEGMENT_BYTES
) : OutputStream() {
    private class Segment(val file: File, val rawBytes: Long)

    private val segments = ArrayDeque<Segment>()
    private var sink: OutputStream? = null
    private var sinkFile: File? = null
    private var sinkRaw = 0L
    private var serial = 0
    private var droppedSegmentBytes = 0L
    private var partialLineBytes = 0L

    /** Total byte yang pernah masuk (termasuk yang tertua dan sudah dibuang). */
    var totalBytes = 0L
        private set

    /** Byte mentah tertua yang TIDAK ikut hasil [copyTo] (segmen dibuang + sisa baris terpotong di awal). */
    val droppedBytes: Long get() = droppedSegmentBytes + partialLineBytes

    /** Jumlah byte segmen yang masih tersimpan (sebelum sisa baris terpotong di awal dibuang oleh [copyTo]). */
    var keptBytes = 0L
        private set

    /** Jumlah berkas sementara yang GAGAL dihapus (masih ada di disk) selama spool ini hidup; 0 = bersih. */
    var deleteFailures = 0
        private set

    init {
        wipe() // sisa proses sebelumnya yang mati di tengah dump
    }

    override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)

    override fun write(b: ByteArray, off: Int, len: Int) {
        var pos = off
        var left = len
        while (left > 0) {
            val out = sink ?: openSegment()
            val n = minOf(left.toLong(), segmentBytes - sinkRaw).toInt()
            out.write(b, pos, n)
            sinkRaw += n
            totalBytes += n
            pos += n
            left -= n
            if (sinkRaw >= segmentBytes) seal()
        }
    }

    /** Tutup segmen terbuka, lalu tulis semua segmen tersimpan (urut lama -> baru) ke [out]. Tak menutup [out]. */
    fun copyTo(out: OutputStream) {
        seal()
        partialLineBytes = 0L
        var skipPartialLine = droppedSegmentBytes > 0L
        for (seg in segments) skipPartialLine = copySegment(seg.file, out, skipPartialLine)
    }

    /** Hapus semua berkas sementara. Aman dipanggil berulang; tak pernah melempar. */
    override fun close() {
        runCatching { sink?.close() }
        sink = null
        sinkFile = null
        segments.clear()
        keptBytes = 0L
        runCatching {
            wipe()
            dir.delete()
        }
    }

    private fun wipe() {
        dir.listFiles()?.forEach { if (it.name.startsWith(SPOOL_FILE_PREFIX)) removeFile(it) }
    }

    /** Hapus [file]; bila berkas MASIH ada sesudahnya, dihitung di [deleteFailures] (tak dibiarkan diam). */
    private fun removeFile(file: File) {
        if (!file.delete() && file.exists()) deleteFailures++
    }

    private fun openSegment(): OutputStream {
        if (!dir.isDirectory && !dir.mkdirs() && !dir.isDirectory) {
            throw IOException("Direktori spool tak bisa dibuat: ${dir.path}")
        }
        val file = File(dir, "%s%05d.log".format(Locale.US, SPOOL_FILE_PREFIX, serial++))
        val out = file.outputStream().buffered(SPOOL_IO_BUFFER)
        sink = out
        sinkFile = file
        return out
    }

    /** Selesaikan segmen terbuka (bila ada), lalu buang segmen tertua selama anggaran terlewati (min. 1 tersisa). */
    private fun seal() {
        val out = sink ?: return
        val file = sinkFile ?: return
        val raw = sinkRaw
        sink = null
        sinkFile = null
        sinkRaw = 0L
        out.close()
        segments.addLast(Segment(file, raw))
        keptBytes += raw
        while (segments.size > 1 && keptBytes > budgetBytes) {
            val old = segments.removeFirst()
            keptBytes -= old.rawBytes
            droppedSegmentBytes += old.rawBytes
            removeFile(old.file)
        }
    }

    /** Salin satu segmen ke [out]; [skipStart] = lewati sampai newline pertama. Hasil true = newline belum ketemu. */
    private fun copySegment(file: File, out: OutputStream, skipStart: Boolean): Boolean {
        var skipping = skipStart
        val buf = ByteArray(SPOOL_IO_BUFFER)
        file.inputStream().use { input ->
            var n = input.read(buf)
            while (n >= 0) {
                var from = 0
                if (skipping) {
                    val nl = newlineIndex(buf, n)
                    from = if (nl < 0) n else nl + 1
                    skipping = nl < 0
                    partialLineBytes += from
                }
                if (from < n) out.write(buf, from, n - from)
                n = input.read(buf)
            }
        }
        return skipping
    }
}
