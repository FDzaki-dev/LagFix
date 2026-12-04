package com.lagfix.fstrim

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Menangkap force close → Documents/LagFix/ (MediaStore API 29+, fallback app files dir).
 * v51 (permintaan user: log jangan menuhin folder Download): folder tujuan dipindah dari
 * Download/LagFix/ ke Documents/LagFix/ (koleksi `MediaStore.Files`, RELATIVE_PATH Documents/).
 * File lama di Download/LagFix/ TIDAK dipindah/dihapus, tetap terbaca di `listLogs()`.
 * v30 (fix laporan user: "crash logger tidak mencatat apa-apa, foldernya sendiri gak nampak"):
 * root cause PALING MUNGKIN dari review kode (P0 NO HALLUCINATION — dugaan terkuat, BUKAN
 * kepastian 100% krn 0 device di sandbox ini) = versi lama bisa "sukses" (0 exception, ketangkep
 * `runCatching` luar) padahal 0 byte tertulis & folder TIDAK PERNAH benar2 dibuat:
 * (a) `contentResolver.openOutputStream(uri)?.use { }` diam2 SKIP nulis kalau return null (bisa
 *     terjadi di sejumlah ROM/kondisi) — tanpa exception apapun, jadi tak pernah ketahuan.
 * (b) file diinsert TANPA siklus `IS_PENDING` resmi (insert pending → tulis → clear pending) —
 *     pola resmi Android utk Downloads collection; tanpa ini sejumlah OEM (mis. Infinix XOS,
 *     sudah terbukti agresif/berbeda di riwayat v22-v25) bisa menahan file/folder dari file-
 *     manager/MediaStore query sampai tak pernah kelihatan "nampak".
 * FIX (0 perubahan titik panggil — signature `install()`/`logDiagnostic()` tetap identik):
 * (1) siklus IS_PENDING resmi ditambahkan. (2) null/gagal kini MELEMPAR exception eksplisit
 * (bukan diam2 no-op). (3) kalau jalur MediaStore gagal total, fallback ke app-specific external
 * files dir (0 permission dibutuhkan, dijamin ada) + pesan error MediaStore asli ikut ditulis —
 * jadi SELALU ada bukti di suatu tempat, bukan diam total. (4) `Log.e` ditambah sbg lapis
 * observability terakhir (logcat), konsisten tujuan ANDROID VITAL GUARDS: bug jadi observable &
 * diagnosable, bukan menghilang tanpa jejak.
 */
object CrashLogger {
    private const val TAG = "LagFixCrashLogger"

    // v190: tulisan "crash" di handler tak menjalankan pemangkasan FIFO (proses sedang mati; harus cepat).
    private const val CRASH_PREFIX = "crash"

    fun install(ctx: Context) {
        val app = ctx.applicationContext
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching {
                val body = "Thread: ${t.name}\nSDK: ${Build.VERSION.SDK_INT}\n" +
                    "Device: ${Build.MANUFACTURER} ${Build.MODEL}\n\n" + Log.getStackTraceString(e)
                writeToFile(app, CRASH_PREFIX, body)
            }.onFailure { Log.e(TAG, "Gagal tulis crash log", it) }
            prev?.uncaughtException(t, e)
        }
    }

    /** v29: log evidence non-crash dari titik yg diinvestigasi (bukan tiap event). Batch 1.3.0 (perintah user: satukan
     * jadi paket lengkap): TIDAK lagi menulis berkas `LagFix_diag_*.txt` per kejadian ke Documents/LagFix; entri
     * ditumpuk di jurnal privat app ([DiagJournal]) dan ikut masuk `LagFix_paket_*.txt` (bagian jurnal_diag).
     * Tanda tangan tak berubah. */
    fun logDiagnostic(ctx: Context, tag: String, message: String) {
        runCatching { DiagJournal.append(ctx.applicationContext, tag, message) }
            .onFailure { Log.e(TAG, "Gagal tulis jurnal diagnostik ($tag)", it) }
    }

    /** v32 (laporan user: sudah pasang build v31 + spam "Muat ulang" di Log Diagnostik, 0 entri
     * sama sekali — beda dari sebelumnya krn kali ini BUKAN soal visibility file manager lagi,
     * app sendiri via ContentResolver pun 0 nemu apa-apa). Root cause paling mungkin (P0 NO
     * HALLUCINATION — dugaan, bukan pasti): `logDiagnostic()` CUMA dipanggil dari
     * `PersistentTrimService.onStartCommand()`, yg CUMA jalan kalau toggle "Layanan latar depan
     * persisten" di Pengaturan di-ON-kan; `install()` cuma jalan kalau app CRASH. Kalau user belum
     * pernah toggle ON fitur itu (atau app belum pernah crash) SEJAK pasang build ini, ya WAJAR 0
     * entri — bukan berarti penulisan filenya rusak, tapi jalur tulisnya memang belum pernah
     * dipanggil sama sekali. Fungsi ini MEMISAHKAN 2 kemungkinan itu: nulis 1 file tes LANGSUNG,
     * TANPA precondition apa pun (0 butuh toggle servis/crash) — hasilnya dilaporkan balik sbg
     * `Result` supaya UI bisa kasih tahu user LANGSUNG (bukan cuma Log.e/logcat yg tak kelihatan
     * tanpa ADB): sukses -> jalur tulis TERBUKTI berfungsi di HP ini (berarti 0 entri sebelumnya
     * krn toggle/crash memang belum pernah terjadi); gagal -> BARU itu bukti nyata jalur tulis
     * (MediaStore MAUPUN fallback app files dir) berdua bermasalah di HP ini, dgn pesan error
     * eksplisit dari keduanya (lihat `writeToFile()`). */
    fun testWrite(ctx: Context): Result<Unit> = runCatching {
        val body = "SDK: ${Build.VERSION.SDK_INT}\nDevice: ${Build.MANUFACTURER} ${Build.MODEL}\n\n" +
            "Ini file TES manual dari tombol \"Tes tulis log\" — kalau file ini kebaca, penulisan " +
            "log (MediaStore atau fallback) BERHASIL di HP ini."
        writeToFile(ctx.applicationContext, "test", body)
    }

    private fun writeToFile(ctx: Context, prefix: String, body: String) {
        val name = "LagFix_${prefix}_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".txt"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val mediaError = runCatching { writeViaMediaStore(ctx, name, body) }.exceptionOrNull()
            if (mediaError != null) {
                Log.e(TAG, "MediaStore write ke Documents/LagFix gagal, fallback ke app files dir", mediaError)
                val fallbackError = runCatching {
                    val note = "\n\n[MediaStore GAGAL, fallback ke app files dir: $mediaError]"
                    writeToAppFilesDir(ctx, name, body + note)
                }.exceptionOrNull()
                if (fallbackError != null) {
                    Log.e(TAG, "Fallback app files dir JUGA gagal", fallbackError)
                    throw IOException(
                        "MediaStore gagal ($mediaError) DAN fallback app files dir juga gagal ($fallbackError)"
                    )
                }
            }
        } else {
            writeToAppFilesDir(ctx, name, body)
        }
        // v190: batas FIFO 50 dulu HANYA memotong tampilan daftar -> berkas di disk menumpuk tanpa batas.
        if (prefix != CRASH_PREFIX) pruneOldLogs(ctx)
    }

    /** v51: koleksi Files volume utama — dipakai penulis (insert ke Documents/) & pembaca. API 29+. */
    internal fun filesCollection() = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

    /** Melempar exception eksplisit di tiap titik gagal (bukan diam2 no-op) supaya caller tahu
     * persis kenapa, dan siklus IS_PENDING resmi dipakai supaya file+folder pasti ter-finalize. */
    private fun writeViaMediaStore(ctx: Context, name: String, body: String) {
        val resolver = ctx.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/LagFix/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        // v51: `MediaStore.Downloads` hanya utk folder Download -> pakai koleksi Files (API 29+).
        val uri = resolver.insert(filesCollection(), values)
            ?: throw IOException("contentResolver.insert() return null (MediaStore menolak buat row)")
        val failure = runCatching {
            openForWrite(resolver, uri).use { it.write(body.toByteArray()) }
            val clearPending = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(uri, clearPending, null, null)
        }.exceptionOrNull()
        if (failure != null) {
            // v163: gagal sesudah insert -> baris IS_PENDING=1 (0 byte) dulu tertinggal yatim; kini dibuang.
            // Exception ASLI tetap dilempar ulang (diteruskan ke fallback app files dir seperti sebelumnya).
            runCatching { resolver.delete(uri, null, null) }
                .onFailure { Log.w(TAG, "Gagal membuang baris pending yatim: $uri", it) }
            throw failure
        }
    }

    // v163: dipisah dari writeViaMediaStore (detekt ThrowsCount maks 2); pesan galat identik dgn sebelumnya.
    private fun openForWrite(resolver: ContentResolver, uri: Uri): OutputStream =
        resolver.openOutputStream(uri) ?: throw IOException("openOutputStream() return null untuk uri: $uri")

    /** Fallback tanpa permission (selalu tersedia): app-specific external dir, atau internal
     * filesDir kalau external tak tersedia sama sekali — supaya tidak pernah diam total. */
    private fun writeToAppFilesDir(ctx: Context, name: String, body: String) {
        val dir = ctx.getExternalFilesDir(null) ?: ctx.filesDir
        File(dir, name).writeText(body)
    }

    /** v31 (laporan user: setelah fix v30 pun folder Download/LagFix/ TETAP tidak kelihatan sama
     * sekali — dipahami sbg minta pembaca log LANGSUNG di dalam aplikasi, supaya lepas total dari
     * ketergantungan file manager/OS yg mungkin tidak menampilkan folder baru di sebagian HP).
     * Baca lewat `ContentResolver` milik app sendiri (0 tergantung indexing/tampilan file manager
     * pihak lain) + app files dir. Kalau daftar ini tetap kosong, itu bukti kuat penulisannya
     * sendiri yg gagal (bukan cuma soal visibility) — beda diagnosis dari kalau daftar ini muncul
     * isi tapi file managernya yg tak menampilkan. IO — WAJIB dipanggil dari luar Main thread. */
    class LogFile(val displayName: String, val source: String, private val reader: () -> String) {
        fun readText(): String = reader()
    }

    fun listLogs(ctx: Context): List<LogFile> {
        val result = mutableListOf<LogFile>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val collection = filesCollection()
                val projection = arrayOf(
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.DISPLAY_NAME,
                    MediaStore.MediaColumns.RELATIVE_PATH
                )
                // Batch 1.3.3: berkas paket log (`LagFix_paket_*.txt`, hingga ~25 MB) tak ikut daftar pembaca.
                val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND " +
                    "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? AND " +
                    "${MediaStore.MediaColumns.DISPLAY_NAME} NOT LIKE ?"
                val args = arrayOf("%LagFix%", "LagFix_%.txt", "$PACKAGE_FILE_PREFIX%")
                ctx.contentResolver.query(
                    collection, projection, selection, args,
                    "${MediaStore.MediaColumns.DATE_ADDED} DESC"
                )?.use { c ->
                    val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                    val nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                    val pathCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
                    while (c.moveToNext() && result.size < LOG_FIFO_MAX) { // v190: tak membuat entri melebihi batas
                        val uri = ContentUris.withAppendedId(collection, c.getLong(idCol))
                        val name = c.getString(nameCol)
                        // v51: label = folder asli (Documents/LagFix baru, Download/LagFix lama).
                        val folder = c.getString(pathCol)?.trimEnd('/') ?: "Documents/LagFix"
                        result += LogFile(name, folder) {
                            ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { r -> r.readText() }
                                ?: "(gagal buka isi file — openInputStream() return null)"
                        }
                    }
                }
            }.onFailure { Log.e(TAG, "Gagal query log dari MediaStore", it) }
        }
        runCatching {
            val dir = ctx.getExternalFilesDir(null) ?: ctx.filesDir
            dir.listFiles { f -> f.isFile && isReadableLogName(f.name) }
                ?.sortedByDescending { it.lastModified() }
                ?.forEach { f -> result += LogFile(f.name, "App files (cadangan)") { f.readText() } }
        }.onFailure { Log.e(TAG, "Gagal baca app files dir", it) }
        return result.take(LOG_FIFO_MAX) // cegah daftar membengkak tanpa batas kalau ada banyak entri lama
    }
}

private const val FIFO_TAG = "LagFixLogFifo"
private const val LOG_FILE_PREFIX = "LagFix_"
private const val PACKAGE_FILE_PREFIX = "LagFix_paket_"
private const val PRUNE_CHUNK_SIZE = 50
private const val MS_PER_SECOND = 1_000L

/** Batas FIFO berkas log LagFix: daftar di app (`listLogs`) DAN jumlah berkas di disk (`pruneOldLogs`). */
internal const val LOG_FIFO_MAX = 50

// Satu pemangkasan pada satu waktu: penulis bersamaan (catcher, servis, jank) tak menumpuk query/hapus yang sama.
private val pruning = AtomicBoolean(false)

/** Satu berkas log di MediaStore ([mediaId]) atau app files dir ([file]) beserta waktu tambahnya. */
private class FifoEntry(val timeMs: Long, val mediaId: Long?, val file: File?)

/** Label ringkas baris daftar log di kartu: tanpa awalan `LagFix_` dan ekstensi (muat satu baris). Murni. */
internal fun logLabel(name: String): String =
    name.removePrefix(LOG_FILE_PREFIX).removeSuffix(".txt").removeSuffix(".zip")

/** Berkas log LagFix = `LagFix_*.txt` (crash/tes/paket log) atau `LagFix_*.zip` (paket <= 1.3.1). Murni. */
internal fun isLagFixLogName(name: String?): Boolean =
    name != null && name.startsWith(LOG_FILE_PREFIX) && (name.endsWith(".txt") || name.endsWith(".zip"))

/**
 * Batch 1.3.2/1.3.3: berkas log yang BOLEH dibuka di pembaca dalam app = `LagFix_*.txt` KECUALI paket log
 * (`LagFix_paket_<waktu>.txt` hingga ~25 MB; 1.3.2 menulis `_logcat.txt` + `_info.txt`; membaca seluruhnya ke dialog
 * merusak state). Murni.
 */
internal fun isReadableLogName(name: String?): Boolean =
    name != null && name.endsWith(".txt") && !name.startsWith(PACKAGE_FILE_PREFIX) && isLagFixLogName(name)

/**
 * FIFO: sisakan [max] entri TERBARU, kembalikan sisanya (yang tertua) untuk dihapus. Waktu sama -> urutan masukan
 * dipertahankan (yang lebih awal di [items] dianggap lebih baru). [max] negatif dihitung 0. Murni.
 */
internal fun <T> fifoSurplus(items: List<T>, max: Int, timeMs: (T) -> Long): List<T> =
    items.sortedByDescending(timeMs).drop(max.coerceAtLeast(0))

/**
 * v190 (laporan user: log menumpuk, perangkat lag; batas 50 hanya memotong TAMPILAN `listLogs`, berkas `.txt` DAN
 * `.zip` di Documents/LagFix & app files dir tak pernah dihapus): sesudah tiap tulis sukses, hapus berkas log
 * tertua hingga tersisa [LOG_FIFO_MAX] (MediaStore + app files dir dihitung bersama). Blocking — hanya dari thread
 * IO. Tak pernah melempar; baris pending (sedang ditulis) tak ikut terbaca MediaStore sehingga tak terhapus.
 */
internal fun pruneOldLogs(ctx: Context) {
    if (!pruning.compareAndSet(false, true)) return
    try {
        runCatching { pruneUnsafe(ctx.applicationContext) }
            .onFailure { Log.w(FIFO_TAG, "Pemangkasan log FIFO gagal", it) }
    } finally {
        pruning.set(false)
    }
}

private fun pruneUnsafe(ctx: Context) {
    val media = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) mediaEntries(ctx) else emptyList()
    val entries = media + fileEntries(ctx)
    val surplus = fifoSurplus(entries, LOG_FIFO_MAX) { it.timeMs }
    if (surplus.isEmpty()) return
    val ids = surplus.mapNotNull { it.mediaId }
    val files = surplus.mapNotNull { it.file }
    val removedRows = ids.chunked(PRUNE_CHUNK_SIZE).sumOf { deleteRows(ctx, it) }
    val removedFiles = files.count { runCatching { it.delete() }.getOrDefault(false) }
    Log.i(
        FIFO_TAG,
        "FIFO log: total=${entries.size} max=$LOG_FIFO_MAX surplus=${surplus.size} " +
            "deletedRows=$removedRows/${ids.size} deletedFiles=$removedFiles/${files.size}"
    )
}

// Terbaru dulu (tanggal tambah lalu _ID). Hanya nama berpola log LagFix yang masuk (berkas lain tak pernah dihapus).
private fun mediaEntries(ctx: Context): List<FifoEntry> {
    val projection = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.DATE_ADDED
    )
    val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
    val args = arrayOf("%LagFix%", "$LOG_FILE_PREFIX%")
    val order = "${MediaStore.MediaColumns.DATE_ADDED} DESC, ${MediaStore.MediaColumns._ID} DESC"
    val found = mutableListOf<FifoEntry>()
    ctx.contentResolver.query(CrashLogger.filesCollection(), projection, selection, args, order)?.use { c ->
        val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
        val nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
        val addedCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
        while (c.moveToNext()) {
            if (isLagFixLogName(c.getString(nameCol))) {
                found += FifoEntry(c.getLong(addedCol) * MS_PER_SECOND, c.getLong(idCol), null)
            }
        }
    }
    return found
}

private fun fileEntries(ctx: Context): List<FifoEntry> {
    val dir = ctx.getExternalFilesDir(null) ?: ctx.filesDir
    return dir.listFiles { f -> f.isFile && isLagFixLogName(f.name) }
        ?.map { FifoEntry(it.lastModified(), null, it) }
        .orEmpty()
}

// Hapus per kelompok (1 pernyataan SQL per [PRUNE_CHUNK_SIZE] baris) agar tumpukan lama tak butuh ribuan panggilan.
private fun deleteRows(ctx: Context, ids: List<Long>): Int = runCatching {
    val placeholders = ids.joinToString(",") { "?" }
    ctx.contentResolver.delete(
        CrashLogger.filesCollection(),
        "${MediaStore.MediaColumns._ID} IN ($placeholders)",
        ids.map { it.toString() }.toTypedArray()
    )
}.onFailure { Log.w(FIFO_TAG, "Hapus ${ids.size} baris log gagal", it) }.getOrDefault(0)
