package com.lagfix.fstrim

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * Batch 1.3.0 (perintah user: "jangan macam-macam jenis logcat, satukan jadi paket lengkap"): bukti diagnostik
 * non-crash (frame metrics, process catch, kill context, tile, toggle, servis persisten) dulu masing-masing ditulis
 * sbg berkas `LagFix_diag_*.txt` baru di Documents/LagFix tiap kejadian (MediaStore insert + pemangkasan FIFO tiap
 * start). Kini semuanya DITUMPUK di SATU berkas jurnal privat app (`filesDir/diag_journal.txt`, tanpa MediaStore, tanpa
 * izin) dan ikut masuk paket `LagFix_paket_*_info.txt` (bagian `jurnal_diag`) saat user menekan tombol paket log.
 * Isi tiap entri = teks mentah dari pemanggil; penanda `=== waktu | tag ===` hanya pembatas, bukan tafsiran.
 */
private const val JOURNAL_FILE = "diag_journal.txt"
private const val JOURNAL_MAX_BYTES = 512L * 1024L
private const val JOURNAL_KEEP_CHARS = 256 * 1024
private const val ENTRY_MARK = "\n=== "
private const val JOURNAL_VIEW_CHARS = 60_000
private const val JOURNAL_LABEL = "Jurnal diagnostik"
private const val JOURNAL_SOURCE = "Di dalam app (ikut berkas info paket log)"

/** Satu entri jurnal: penanda `=== [stamp] | [tag] ===`, isi mentah [body], baris kosong penutup. Murni. */
internal fun formatJournalEntry(stamp: String, tag: String, body: String): String =
    "=== $stamp | $tag ===\n${body.trimEnd()}\n\n"

/**
 * Pangkas jurnal ke sekitar [keepChars] karakter TERAKHIR, dimulai di awal entri utuh pertama sesudah titik potong
 * (entri tak terpotong di tengah). Tanpa penanda entri sesudah titik potong -> `takeLast`. Murni.
 */
internal fun trimJournal(text: String, keepChars: Int): String {
    if (text.length <= keepChars) return text
    val cut = text.indexOf(ENTRY_MARK, text.length - keepChars)
    return if (cut < 0) text.takeLast(keepChars) else text.substring(cut + 1)
}

/** Jurnal diagnostik privat app; IO ringan, panggil dari luar Main thread. Tak pernah melempar ke pemanggil. */
internal object DiagJournal {
    private val lock = Any()

    private fun file(ctx: Context) = File(ctx.filesDir, JOURNAL_FILE)

    /** Tambah entri [body] bertanda [tag]; jurnal dipangkas bila melewati batas ukuran. */
    fun append(ctx: Context, tag: String, body: String) {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val entry = formatJournalEntry(stamp, tag, body)
        synchronized(lock) {
            val f = file(ctx)
            f.appendText(entry)
            if (f.length() > JOURNAL_MAX_BYTES) f.writeText(trimJournal(f.readText(), JOURNAL_KEEP_CHARS))
        }
    }

    /** Seluruh isi jurnal (kosong bila belum ada / gagal baca). */
    fun read(ctx: Context): String = synchronized(lock) { runCatching { file(ctx).readText() }.getOrDefault("") }

    /** Baris daftar log di app: jurnal sbg berkas semu (null bila kosong); dialog hanya memuat ekornya. */
    fun logFile(ctx: Context): CrashLogger.LogFile? =
        if (file(ctx).length() > 0L) {
            CrashLogger.LogFile(JOURNAL_LABEL, JOURNAL_SOURCE) { capTail(read(ctx), JOURNAL_VIEW_CHARS) }
        } else {
            null
        }
}
