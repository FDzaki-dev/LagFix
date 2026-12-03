package com.lagfix.fstrim

import java.io.File
import java.io.OutputStream
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

private const val SPOOL_IO_BUFFER = 64 * 1024
private const val SPOOL_BYTES_PER_MIB = 1024L * 1024L
private const val SPOOL_NEWLINE: Byte = 10
private const val SPOOL_FILE_PREFIX = "seg_"

/** Byte mentah per segmen spool = granularitas pembuangan data tertua (satu segmen dibuang utuh). */
internal const val SPOOL_SEGMENT_BYTES = 8L * SPOOL_BYTES_PER_MIB

/** Indeks newline pertama di `b[0 until n]`, atau -1. */
private fun newlineIndex(b: ByteArray, n: Int): Int {
    var i = 0
    while (i < n && b[i] != SPOOL_NEWLINE) i++
    return if (i < n) i else -1
}

/**
 * Batch 1.3.1 (laporan user: zip paket log ~38 MiB TIDAK bisa dilampirkan karena batas unggahan 30 MB): penampung
 * EKOR aliran dgn anggaran ukuran TERKOMPRES. Byte yang masuk dipecah per [segmentBytes] mentah, tiap segmen langsung
 * di-gzip ke berkas sementara di [dir]; begitu jumlah byte terkompres segmen tersimpan melewati [budgetBytes],
 * segmen TERTUA dibuang (yg terbaru paling penting). Disk sementara <= [budgetBytes] + 1 segmen terkompres, memori
 * tetap (buffer saja), tanpa pass `logcat` tambahan. [copyTo] menulis ulang bagian terbaru ke tujuan (zip) dan
 * melewati sisa baris terpotong di awal bila ada yg dibuang, jadi `logcat_all.txt` hanya berisi baris utuh.
 * Kompresi segmen = tingkat bawaan, sama dgn `ZipOutputStream`, sehingga zip akhir ~ sama dgn [keptPackedBytes]
 * (tiap segmen satu aliran gzip: kehilangan rasio hanya di batas segmen, jendela deflate 32 KiB).
 * Pemanggil WAJIB memanggil [close] (menghapus berkas sementara) — juga bila dump galat.
 */
internal class LogTailSpool(
    private val dir: File,
    private val budgetBytes: Long,
    private val segmentBytes: Long = SPOOL_SEGMENT_BYTES
) : OutputStream() {
    private class Segment(val file: File, val rawBytes: Long, val packedBytes: Long)

    private val segments = ArrayDeque<Segment>()
    private var sink: GZIPOutputStream? = null
    private var sinkFile: File? = null
    private var sinkRaw = 0L
    private var serial = 0

    /** Total byte yang pernah masuk (termasuk yang tertua dan sudah dibuang). */
    var totalBytes = 0L
        private set

    /** Byte mentah tertua yang TIDAK ikut hasil [copyTo] (segmen dibuang + sisa baris terpotong di awal). */
    var droppedBytes = 0L
        private set

    /** Jumlah byte terkompres segmen yang masih tersimpan. */
    var keptPackedBytes = 0L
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
        var skipPartialLine = droppedBytes > 0L
        for (seg in segments) skipPartialLine = copySegment(seg.file, out, skipPartialLine)
    }

    /** Hapus semua berkas sementara. Aman dipanggil berulang; tak pernah melempar. */
    override fun close() {
        runCatching { sink?.close() }
        sink = null
        sinkFile = null
        segments.clear()
        keptPackedBytes = 0L
        runCatching {
            wipe()
            dir.delete()
        }
    }

    private fun wipe() {
        dir.listFiles()?.forEach { if (it.name.startsWith(SPOOL_FILE_PREFIX)) it.delete() }
    }

    private fun openSegment(): GZIPOutputStream {
        dir.mkdirs()
        val file = File(dir, "%s%05d.gz".format(Locale.US, SPOOL_FILE_PREFIX, serial++))
        val out = GZIPOutputStream(file.outputStream(), SPOOL_IO_BUFFER)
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
        val packed = file.length()
        segments.addLast(Segment(file, raw, packed))
        keptPackedBytes += packed
        while (segments.size > 1 && keptPackedBytes > budgetBytes) {
            val old = segments.removeFirst()
            keptPackedBytes -= old.packedBytes
            droppedBytes += old.rawBytes
            old.file.delete()
        }
    }

    /** Salin satu segmen ke [out]; [skipStart] = lewati sampai newline pertama. Hasil true = newline belum ketemu. */
    private fun copySegment(file: File, out: OutputStream, skipStart: Boolean): Boolean {
        var skipping = skipStart
        val buf = ByteArray(SPOOL_IO_BUFFER)
        GZIPInputStream(file.inputStream(), SPOOL_IO_BUFFER).use { input ->
            var n = input.read(buf)
            while (n >= 0) {
                var from = 0
                if (skipping) {
                    val nl = newlineIndex(buf, n)
                    from = if (nl < 0) n else nl + 1
                    skipping = nl < 0
                    droppedBytes += from
                }
                if (from < n) out.write(buf, from, n - from)
                n = input.read(buf)
            }
        }
        return skipping
    }
}
