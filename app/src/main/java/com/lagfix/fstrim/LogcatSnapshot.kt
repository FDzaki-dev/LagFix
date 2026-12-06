package com.lagfix.fstrim

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.app.NotificationManager
import android.app.usage.UsageStatsManager
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.SystemClock
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.pm.PackageInfoCompat
import rikka.shizuku.Shizuku
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicBoolean

private const val TRUNC_MARK = "(…terpotong, hanya bagian akhir)\n"
private const val COPY_BUFFER = 64 * 1024
private const val MS_PER_MINUTE = 60_000
private const val MINUTES_PER_HOUR = 60
private const val MS_PER_SECOND = 1000L
private const val BYTES_PER_KIB = 1024L
private const val BYTES_PER_MIB = BYTES_PER_KIB * BYTES_PER_KIB

// Nilai `UsageStatsManager.STANDBY_BUCKET_*` (sebagian @SystemApi) disalin sbg konstanta lokal supaya
// tetap terkompilasi di SDK publik; angka mentah ikut dicetak pemanggil.
private const val BUCKET_EXEMPTED = 5
private const val BUCKET_ACTIVE = 10
private const val BUCKET_WORKING_SET = 20
private const val BUCKET_FREQUENT = 30
private const val BUCKET_RARE = 40
private const val BUCKET_RESTRICTED = 45
private const val BUCKET_NEVER = 50

/** Ambil [max] karakter TERAKHIR (yang terbaru paling penting); tandai bila terpotong. */
internal fun capTail(s: String, max: Int): String =
    if (s.length <= max) s else TRUNC_MARK + s.takeLast(max)

internal fun countNonBlankLines(s: String): Int = s.lineSequence().count { it.isNotBlank() }

private const val TEE_FSTRIM_MAX = 80 // sama dgn `tail -n 80` ringkasan lama
private const val TEE_APP_MAX = 300 // sama dgn `tail -n 300` ringkasan lama
private const val TEE_MAX_LINE_BYTES = 16 * 1024 // baris > batas dipotong (baris logcat normal <= 5 KiB)
private const val NEWLINE: Byte = 10

/** Hasil saringan satu-pass [LogLineTee]: baris fstrim & peristiwa app (urut lama -> baru). */
internal class TeeLines(val fstrim: List<String>, val app: List<String>)

/** Hasil saringan [LogLineTee] -> (teks, jumlah baris) seperti `section()`. */
private fun teeSection(lines: List<String>): Pair<String, Int> =
    if (lines.isEmpty()) {
        "(kosong; disaring dari dump mentah yang sama)" to 0
    } else {
        ("[disaring dari dump mentah yang sama]\n" + lines.joinToString("\n")) to lines.size
    }

/**
 * Batch 1.0.3 (snapshot perangkat 18:46: buffer penuh -> dump 100,9 MiB; bagian "Jejak fstrim" & "Logcat terkait
 * LagFix" kosong karena `logcat -d | grep` MEMBACA ULANG seluruh buffer dua kali dan melewati batas 40 dtk, selain
 * membebani perangkat): penerus [OutputStream] yang meneruskan SEMUA byte ke [inner] (berkas dump mentah, tak
 * berubah) sambil menyaring baris yang lewat — pola sama dgn `grep -Ei` ringkasan lama — dan menyimpan [fstrimMax]
 * / [appMax] baris COCOK terakhir. Satu kali baca buffer, nol pass logcat tambahan. Baris > [TEE_MAX_LINE_BYTES]
 * dipotong. Panggil [result] sesudah byte terakhir (baris tanpa newline di ujung).
 */
internal class LogLineTee(
    private val inner: OutputStream,
    private val fstrimMax: Int = TEE_FSTRIM_MAX,
    private val appMax: Int = TEE_APP_MAX
) : OutputStream() {
    private val fstrimRe = Regex(LogcatSnapshot.PATTERN_FSTRIM, RegexOption.IGNORE_CASE)
    private val fstrimNoiseRe = Regex(LogcatSnapshot.PATTERN_FSTRIM_NOISE, RegexOption.IGNORE_CASE)
    private val appScopeRe = Regex(LogcatSnapshot.PATTERN_APP_SCOPE, RegexOption.IGNORE_CASE)
    private val appEventRe = Regex(LogcatSnapshot.PATTERN_APP_EVENT, RegexOption.IGNORE_CASE)
    private val buf = ByteArray(TEE_MAX_LINE_BYTES)
    private var used = 0
    private val fstrim = ArrayDeque<String>()
    private val app = ArrayDeque<String>()

    /** Baris cocok pola fstrim (tanpa nama paket), urut lama -> baru. */
    val fstrimLines: List<String> get() = fstrim.toList()

    /** Baris peristiwa terkait LagFix, urut lama -> baru. */
    val appLines: List<String> get() = app.toList()

    override fun write(b: Int) {
        inner.write(b)
        feed(byteArrayOf(b.toByte()), 0, 1)
    }

    override fun write(b: ByteArray, off: Int, len: Int) {
        inner.write(b, off, len)
        feed(b, off, len)
    }

    override fun flush() = inner.flush()

    override fun close() = inner.close()

    /** Proses sisa baris terakhir (tanpa newline) lalu serahkan hasil saringan. Panggil sesudah byte terakhir. */
    fun result(): TeeLines {
        endLine()
        return TeeLines(fstrimLines, appLines)
    }

    private fun feed(b: ByteArray, off: Int, count: Int) {
        var start = off
        val end = off + count
        while (start < end) {
            var nl = start
            while (nl < end && b[nl] != NEWLINE) nl++
            append(b, start, nl - start)
            if (nl < end) endLine()
            start = nl + 1
        }
    }

    private fun append(b: ByteArray, from: Int, count: Int) {
        val room = minOf(count, buf.size - used)
        if (room > 0) {
            System.arraycopy(b, from, buf, used, room)
            used += room
        }
    }

    private fun endLine() {
        if (used > 0) {
            consider(String(buf, 0, used, Charsets.UTF_8))
            used = 0
        }
    }

    private fun consider(line: String) {
        val excluded = line.contains(LogcatSnapshot.PATTERN_FSTRIM_EXCLUDE, ignoreCase = true) ||
            fstrimNoiseRe.containsMatchIn(line)
        if (fstrimRe.containsMatchIn(line) && !excluded) keepLast(fstrim, fstrimMax, line)
        if (appScopeRe.containsMatchIn(line) && appEventRe.containsMatchIn(line)) keepLast(app, appMax, line)
    }

    private fun keepLast(q: ArrayDeque<String>, max: Int, line: String) {
        q.addLast(line)
        if (q.size > max) q.removeFirst()
    }
}

/** Offset zona waktu sbg "UTC+08:00" / "UTC-03:30" / "UTC+00:00" dari milidetik (pembanding jam `dumpsys mount`). */
internal fun formatUtcOffset(offsetMs: Int): String {
    val totalMin = offsetMs / MS_PER_MINUTE
    val sign = if (totalMin < 0) '-' else '+'
    val abs = if (totalMin < 0) -totalMin else totalMin
    return "UTC%c%02d:%02d".format(Locale.US, sign, abs / MINUTES_PER_HOUR, abs % MINUTES_PER_HOUR)
}

/** Ukuran byte yg mudah dibaca: "512 B", "1.5 KiB", "3.2 MiB". */
internal fun formatBytes(b: Long): String = when {
    b < BYTES_PER_KIB -> "$b B"
    b < BYTES_PER_MIB -> "%.1f KiB".format(Locale.US, b / BYTES_PER_KIB.toDouble())
    else -> "%.1f MiB".format(Locale.US, b / BYTES_PER_MIB.toDouble())
}

/** Nama bucket App Standby (nilai `UsageStatsManager.STANDBY_BUCKET_*`); angka mentah ikut dicetak pemanggil. */
internal fun standbyBucketName(b: Int): String = when (b) {
    BUCKET_EXEMPTED -> "EXEMPTED"
    BUCKET_ACTIVE -> "ACTIVE"
    BUCKET_WORKING_SET -> "WORKING_SET"
    BUCKET_FREQUENT -> "FREQUENT"
    BUCKET_RARE -> "RARE"
    BUCKET_RESTRICTED -> "RESTRICTED"
    BUCKET_NEVER -> "NEVER"
    else -> "bucket#$b"
}

private fun stamp(ms: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(ms))

/** Nilai `ApplicationExitInfo.REASON_*` API 33/34 sbg literal (minSdk 26: konstanta inline memicu InlinedApi). */
private const val EXIT_FREEZER = 14
private const val EXIT_PACKAGE_STATE_CHANGE = 15
private const val EXIT_PACKAGE_UPDATED = 16

/** Nama alasan; angka mentah selalu ikut dicetak di pemanggil, jadi nama tak dikenal aman. */
internal fun exitReasonName(r: Int): String = when (r) {
    ApplicationExitInfo.REASON_EXIT_SELF -> "EXIT_SELF"
    ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED"
    ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY"
    ApplicationExitInfo.REASON_CRASH -> "CRASH"
    ApplicationExitInfo.REASON_CRASH_NATIVE -> "CRASH_NATIVE"
    ApplicationExitInfo.REASON_ANR -> "ANR"
    ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "INITIALIZATION_FAILURE"
    ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "PERMISSION_CHANGE"
    ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE_RESOURCE_USAGE"
    ApplicationExitInfo.REASON_USER_REQUESTED -> "USER_REQUESTED"
    ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "DEPENDENCY_DIED"
    ApplicationExitInfo.REASON_OTHER -> "OTHER"
    ApplicationExitInfo.REASON_UNKNOWN -> "UNKNOWN"
    EXIT_FREEZER -> "FREEZER"
    EXIT_PACKAGE_STATE_CHANGE -> "PACKAGE_STATE_CHANGE"
    EXIT_PACKAGE_UPDATED -> "PACKAGE_UPDATED"
    else -> "reason#$r"
}

/** [dropped] = byte logcat TERTUA yg dibuang agar berkas muat anggaran ukuran (Batch 1.3.1); 0 = utuh. */
internal data class CopyResult(
    val bytes: Long,
    val truncated: Boolean,
    val filtered: TeeLines? = null,
    val dropped: Long = 0L
)

/**
 * Salin [input] ke [output] secara streaming (buffer tetap, TIDAK memuat seluruh isi ke memori)
 * dgn batas [maxBytes]. Bila data lebih besar, byte berlebih dibuang & `truncated=true`.
 * Tak menutup stream apa pun (tanggung jawab pemanggil).
 */
internal fun copyCapped(input: InputStream, output: OutputStream, maxBytes: Long): CopyResult {
    val buf = ByteArray(COPY_BUFFER)
    var total = 0L
    while (true) {
        val n = input.read(buf)
        if (n < 0) return CopyResult(total, false)
        val room = maxBytes - total
        if (n > room) {
            val keep = if (room > 0) room.toInt() else 0
            if (keep > 0) output.write(buf, 0, keep)
            return CopyResult(total + keep, true)
        }
        output.write(buf, 0, n)
        total += n
    }
}

// Batch 1.4.11: nama tahap pengambilan paket (ditampilkan UI lewat `SnapshotRunner`).
internal const val SNAPSHOT_STAGE_START = "0/3 memulai"
internal const val SNAPSHOT_STAGE_DUMP = "1/3 mengumpulkan logcat (terlama)"
internal const val SNAPSHOT_STAGE_SUMMARY = "2/3 menyusun ringkasan dan diagnosis"
internal const val SNAPSHOT_STAGE_WRITE = "3/3 menulis berkas ke Documents/LagFix"

/** Ringkasan hasil [LogcatSnapshot.capture] untuk umpan balik UI. */
data class SnapshotSummary(
    val shizukuReady: Boolean,
    val fstrimLines: Int,
    val appLines: Int,
    val exitRecords: Int,
    val rawName: String? = null,
    val rawBytes: Long = 0L,
    val rawLogBytes: Long = 0L,
    val rawTruncated: Boolean = false,
    val rawError: String? = null,
    val rawDroppedBytes: Long = 0L,
    val verdict: String = "",
    val diagnosis: String = "",
    val shareUri: String? = null
)

/** Kalimat umpan balik utk UI (murni -> bisa dites). Kegagalan dump mentah SELALU disebut, tak disembunyikan. */
internal fun SnapshotSummary.feedback(): String {
    val note = if (verdict.isNotEmpty()) " $verdict (rincian: bagian diagnosis di awal berkas)." else ""
    if (!shizukuReady) {
        val saved = rawName?.let { ": $it (${formatBytes(rawBytes)} txt)" }.orEmpty()
        return "Paket log tersimpan TANPA logcat sistem (Shizuku belum siap)$saved; " +
            "$exitRecords catatan proses mati.$note"
    }
    val base = "Paket log tersimpan: $appLines baris LagFix, $fstrimLines baris fstrim sistem, " +
        "$exitRecords catatan proses mati."
    val raw = when {
        rawError != null && rawName != null ->
            " Paket: $rawName (${formatBytes(rawBytes)} txt) tersimpan, tapi ada galat: $rawError"
        rawError != null -> " Dump mentah GAGAL: $rawError"
        rawName != null ->
            " Paket: $rawName (${formatBytes(rawBytes)} txt, ${formatBytes(rawLogBytes)} logcat" +
                (if (rawTruncated) ", TERPOTONG batas ukuran" else "") +
                (if (rawDroppedBytes > 0L) ", ${formatBytes(rawDroppedBytes)} tertua DIBUANG (anggaran)" else "") +
                ")."
        else -> ""
    }
    return base + raw + note
}

/**
 * v84 (perintah user: "perluas catch logcat aplikasi" supaya bukti investigasi yg mandek tak lagi
 * bergantung pada adb/PC) + v86 (perintah user: logcat harus TOTALITAS, jangan setengah-setengah dan
 * hasil tangkapan jangan terhalang bug). Batch 1.3.0 (perintah user: "jangan macam-macam jenis logcat, satukan jadi
 * paket lengkap"): satu pengambilan. Batch 1.3.2 (perintah user: "ekspor logcat wajib raw text, tanpa dibungkus
 * zip sama sekali"): TANPA zip. Batch 1.3.3 (laporan user: "kenapa output logcat kembali jadi 2??"; 1.3.2 menulis
 * `_logcat.txt` + `_info.txt` terpisah, bertentangan dgn "satukan" 1.3.0): SATU berkas teks mentah di
 * Documents/LagFix, `LagFix_paket_<waktu>.txt`, berurutan:
 *  - `=== meta ===` (perintah, byte, exit, galat dump; hanya bila Shizuku READY), `=== ringkasan ===` (alasan proses
 *    mati `ApplicationExitInfo`, status sisi-app, status sistem, tampilan terfilter), `=== jurnal_diag ===` (isi
 *    `DiagJournal`: frame metrics, process catch, kill context, tile, toggle, servis);
 *  - satu baris penanda [LOG_SECTION] (`=== logcat ===`), lalu DUMP MENTAH logcat (main+system+events+crash, TANPA
 *    filter apa pun) sampai AKHIR berkas, tanpa marker/kalimat tambahan: bagian ini = ekor dump yg dialirkan
 *    (streaming) lewat [LogTailSpool] -> tak ada filter/grep yg bisa menyembunyikan bukti, tak memuat log besar ke
 *    memori. Hanya bagian TERBARU yg muat [LOG_BUDGET_BYTES] (batas unggah 30 MB user; segmen tertua dibuang, baris
 *    terpotong di awal dilewati); byte dibuang dicatat di `meta` & umpan balik UI. Tanpa Shizuku atau dump kosong:
 *    tak ada bagian logcat.
 * Karena `meta` memuat byte dibuang, ringkasan dibangun SEBELUM berkas ditulis (spool tetap di `cacheDir` sampai
 * berkas selesai; `RawDump.collect` mengukur byte dibuang lewat satu salinan ke [DiscardStream]).
 * Berkas berawalan `LagFix_paket_` sengaja DIKECUALIKAN dari daftar pembaca log di app (`isReadableLogName`;
 * membuka berkas besar di dialog bisa merusak state); jurnal dibaca di app lewat baris "Jurnal diagnostik".
 * Prinsip isolasi: tiap bagian punya try/catch sendiri; gagalnya satu bagian (mis. dumpsys) tak
 * membatalkan bagian lain; kegagalan dump mentah dicatat & dilaporkan, bukan membuat snapshot gagal.
 * Setelah dump, buffer logcat DIPERBESAR ke 16M (sementara, kembali normal saat reboot) supaya
 * pengambilan berikutnya mencakup puluhan menit, bukan ~30 detik seperti pada snapshot v84.
 * Bagian Shizuku butuh READY (shell UID boleh baca logcat — TERBUKTI di snapshot v84). Semua perintah =
 * konstanta, 0 input user. BLOCKING — panggil hanya dari Dispatchers.IO.
 * Snapshot HANYA dibuat saat user menekan tombol (bukan otomatis) -> tak membanjiri Documents.
 */
object LogcatSnapshot {
    private const val BUFFERS = "-b main -b system -b events -b crash"
    private const val RAW_CMD = "logcat -d -v threadtime $BUFFERS"
    internal const val BUFFER_RESIZE_CMD = "logcat $BUFFERS -G 16M" // v132: internal agar dipakai `LogBuffer.kt`
    // Batch 1.0.4 (snapshot perangkat 05:11, buffer penuh: main 107 + system 88 + crash 31 MiB terbaca): dump > 192 MiB
    // terpotong, BARIS TERBARU hilang & ringkasan kembali kosong. Pagar 192 -> 512 MiB (streaming; berkas akhir
    // dibatasi `LOG_BUDGET_BYTES`).
    private const val RAW_CAP_BYTES = 512L * 1024L * 1024L

    // v189 (audit statis): dump mentah dulu dibaca tanpa batas waktu (bagian lain sudah berbatas sejak v98) -> `logcat`
    // yg macet menahan snapshot & kunci `running` selamanya. Pengawas menghentikan proses lewat batas ini.
    private const val RAW_TIMEOUT_MS = 120_000L

    // Batch 1.3.1 (laporan user: paket ~38 MiB tak bisa dilampirkan, batas unggahan 30 MB) + Batch 1.3.2 (tanpa zip):
    // anggaran byte MENTAH bagian logcat -> ~24 MB. Batch 1.3.3: meta + ringkasan + jurnal (<= ~0,7 MB) ikut di berkas
    // yang sama -> total <= ~24,7 MB, margin >= 5 MB di bawah 30 MB.
    internal const val LOG_BUDGET_BYTES = 24_000_000L
    private const val LOG_SECTION = "=== logcat ===\n" // penanda awal bagian logcat mentah (bagian TERAKHIR berkas)
    private const val SPOOL_DIR = "lagfix_log_spool" // di `cacheDir`; dihapus sesudah dump
    private const val NO_FILE = "-" // `RawOutcome.where` / `RawWrite.where` bila tak ada berkas tertulis
    private const val DIAG_COPY_CAP = 20_000 // batas teks diagnosis utk tombol salin di UI
    private const val RESCUE_NOTE =
        "\n=== galat_tulis ===\nBagian logcat GAGAL ditulis; berkas ini hanya kepala. Galat: "

    // v98 (laporan user: "Mengambil…" tak kunjung selesai): tiap perintah shell ringkasan dibatasi waktu, dan
    // seluruh bagian ringkasan punya anggaran total. Dump mentah TIDAK dibatasi ini & selalu lebih dulu.
    private const val SECTION_TIMEOUT_MS = 40_000L
    private const val SYSTEM_BUDGET_MS = 150_000L

    // Satu snapshot dalam satu waktu (proses-lebar): ketuk ulang saat yg lama belum selesai ditolak, bukan ditumpuk.
    private val running = AtomicBoolean(false)

    @Volatile
    private var deadlineAt = Long.MAX_VALUE

    // Batas karakter tiap bagian ringkasan (capTail) & panjang pesan galat; angka sama dgn v86.
    private const val CAP_FINGERPRINT = 600
    private const val CAP_STANDBY = 400
    private const val CAP_BATTERY = 1_500
    private const val CAP_POWER = 2_000
    private const val CAP_DEVICEIDLE = 2_500
    private const val CAP_PACKAGE = 2_000
    private const val CAP_APPOPS = 6_000
    private const val CAP_SERVICES = 8_000
    private const val CAP_NOTIFICATION = 10_000
    private const val CAP_JOBS = 12_000
    private const val CAP_APP_SIDE = 6_000
    private const val CAP_FSTRIM_LOG = 12_000
    private const val CAP_FSTRIM_MARKER = 2_000
    private const val CAP_MOUNT = 4_000
    private const val CAP_APP_LOG = 40_000
    private const val ERR_MAX_SHELL = 300
    private const val ERR_MAX_ITEM = 160
    private const val ERR_MAX_SECTION = 200
    private const val MAX_RUNNING_SERVICES = 100
    private const val MAX_EXIT_RECORDS = 30

    // v85 (akar masalah dari snapshot v84): "fstrim" ikut cocok dgn NAMA PAKET `com.lagfix.fstrim`, jadi
    // 80 baris hasil grep terisi derau modul OEM; "lagfix" juga memenuhi 500 baris. Perbaikan: tahap 1
    // = cakupan, tahap 2 = buang baris yg mengandung nama paket (fstrim) / hanya simpan baris peristiwa (app).
    internal const val PATTERN_FSTRIM = "fstrim|idle maint|disk maintenance"
    internal const val PATTERN_FSTRIM_EXCLUDE = "lagfix"

    /**
     * Derau TAMBAHAN utk jalur Tee (Regex; jalur cadangan `grep` tak memakainya). Bukti paket log nyata 2026-12-06:
     * `viewroot_draw_event: [VRI[fstrim],...]` (judul jendela app sendiri) menjadi "jejak fstrim terakhir" palsu, dan
     * paket LAIN ber-akhiran fstrim (`com.draco.mfstrim`, artd) ikut cocok. Jejak sistem asli di perangkat itu =
     * `vold: idle maintenance`, `StorageManagerService`, `ActivityManager: Idle maintenance over`.
     */
    internal const val PATTERN_FSTRIM_NOISE = "VRI\\[|\\.\\w*fstrim"

    internal const val PATTERN_APP_SCOPE = "lagfix|PersistentTrimService|TranManualCleanMgr|FGS stop"
    internal const val PATTERN_APP_EVENT =
        "PersistentTrimService|LIFECYCLE|TranManualCleanMgr|FGS stop|Killing|am_kill|kill proc|SIGKILL|died|" +
            "am_proc|Start proc|ForegroundService|JobScheduler|SystemJobService|WorkManager"

    /** Teks `ringkasan.txt` + angka untuk umpan balik UI. */
    private class SummaryParts(
        val text: String,
        val fstrimLines: Int,
        val appLines: Int,
        val exitRecords: Int,
        val report: DiagnosisReport
    )

    private class StateCmd(val title: String, val cmd: String, val cap: Int)

    // Status SISTEM saat ini (tak berputar seperti logcat). Format keluaran tiap ROM bisa beda: filter
    // yg tak cocok hanya menghasilkan "(kosong)", bukan error — dan tak menghalangi bagian lain.
    private fun stateCommands(pkg: String): List<StateCmd> = listOf(
        StateCmd("Build fingerprint", "getprop ro.build.fingerprint", CAP_FINGERPRINT),
        StateCmd("Standby bucket (am get-standby-bucket)", "am get-standby-bucket $pkg", CAP_STANDBY),
        StateCmd("Baterai (dumpsys battery)", "dumpsys battery | head -n 20", CAP_BATTERY),
        StateCmd(
            "Power (wakefulness/charging/hemat daya; format belum terbukti)",
            "dumpsys power | grep -Ei 'mWakefulness=|mIsPowered=|mPlugType|BatterySaver|Low Power' | head -n 20",
            CAP_POWER
        ),
        StateCmd(
            "Doze/deviceidle (format belum terbukti)",
            "dumpsys deviceidle | grep -Ei 'mState=|mLightState=|mCharging=|mScreenOn=|$pkg' | head -n 20",
            CAP_DEVICEIDLE
        ),
        StateCmd(
            "Paket (versi & waktu pasang)",
            "dumpsys package $pkg | grep -Ei 'versionName|versionCode|firstInstallTime|lastUpdateTime|" +
                "installerPackageName|stopped=' | head -n 12",
            CAP_PACKAGE
        ),
        StateCmd("AppOps (cmd appops get)", "cmd appops get $pkg | head -n 80", CAP_APPOPS),
        StateCmd("Servis (dumpsys activity services)", "dumpsys activity services $pkg | head -n 120", CAP_SERVICES),
        StateCmd(
            "Notifikasi (dumpsys notification)",
            "dumpsys notification --noredact | grep -i -B2 -A14 'pkg=$pkg' | head -n 160",
            CAP_NOTIFICATION
        ),
        StateCmd(
            "JobScheduler / WorkManager (dumpsys jobscheduler)",
            "dumpsys jobscheduler $pkg | head -n 150",
            CAP_JOBS
        )
    )

    fun capture(ctx: Context, onStage: (String) -> Unit = {}): Result<SnapshotSummary> = runCatching {
        // v98: satu snapshot dalam satu waktu; ketukan kedua saat yg pertama berjalan -> galat jelas di UI.
        check(running.compareAndSet(false, true)) { "Snapshot sebelumnya masih berjalan — tunggu sampai selesai." }
        try {
            val app = ctx.applicationContext
            val ready = FstrimExecutor.state(app) == ShizukuState.READY
            val now = System.currentTimeMillis()
            val name = "LagFix_paket_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(now)) + ".txt"
            val dump = RawDump(ready, File(app.cacheDir, SPOOL_DIR))
            try {
                // Urutan (Batch 1.3.3, SATU berkas): (1) dump -> spool, (2) ringkasan (saringan dump itu), (3) tulis
                // kepala (meta/ringkasan/jurnal) lalu ekor logcat mentah ke berkas yang sama.
                onStage(SNAPSHOT_STAGE_DUMP) // Batch 1.4.11: tahap utk UI (SnapshotRunner)
                dump.collect()
                onStage(SNAPSHOT_STAGE_SUMMARY)
                // Batch 1.4.7: galat tak terduga di ringkasan TIDAK menggagalkan berkas (dump + jurnal tetap ditulis).
                val built = runCatching { buildSummary(app, ready, now, name, dump) }.getOrElse {
                    val why = "${it.javaClass.simpleName}: ${it.message ?: "null"}".take(ERR_MAX_SHELL)
                    SummaryParts("(ringkasan GAGAL: $why)", 0, 0, 0, DiagnosisReport("", ""))
                }
                onStage(SNAPSHOT_STAGE_WRITE)
                val head = dump.headText(built.report.text, built.text, DiagJournal.read(app), now)
                val raw = writePackage(app, name, dump, head)
                pruneOldLogs(app) // paket tak lewat `CrashLogger.writeToFile`, jadi FIFO 50 dijalankan di sini
                SnapshotSummary(
                    shizukuReady = ready,
                    fstrimLines = built.fstrimLines,
                    appLines = built.appLines,
                    exitRecords = built.exitRecords,
                    rawName = raw.name.takeIf { raw.where != NO_FILE },
                    rawBytes = raw.fileBytes,
                    rawLogBytes = raw.log.bytes,
                    rawTruncated = raw.log.truncated,
                    rawError = raw.error,
                    rawDroppedBytes = raw.log.dropped,
                    verdict = built.report.verdict,
                    diagnosis = built.report.text.take(DIAG_COPY_CAP),
                    shareUri = raw.uri
                )
            } finally {
                dump.release() // berkas sementara spool SELALU dihapus (normal, galat, terpotong)
            }
        } finally {
            running.set(false)
        }
    }

    /**
     * Isi ringkasan (dulu berkas `diag_logcat` tersendiri). Dipanggil SESUDAH dump mentah ([dump]) karena bagian
     * "Jejak fstrim"/"Logcat terkait LagFix" disaring dari dump yang sama (Batch 1.0.3), tanpa pass `logcat` baru.
     */
    private fun buildSummary(app: Context, ready: Boolean, now: Long, name: String, dump: RawDump): SummaryParts {
        val sb = StringBuilder()
        sb.append("Paket log LagFix (Batch 1.3.3)\n")
        sb.append("Waktu: ${stamp(now)} (zona app ${formatUtcOffset(TimeZone.getDefault().getOffset(now))})\n")
        sb.append("Perangkat: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})\n")
        sb.append("Perkiraan boot terakhir: ${stamp(now - SystemClock.elapsedRealtime())}\n")
        sb.append("Shizuku: ${if (ready) "READY" else "BELUM SIAP (bagian logcat sistem dilewati)"}\n")
        if (ready) {
            val bootTrim = runCatching { describeBootTrim(BootTrimSetting.read()) }
                .getOrElse { "(gagal: ${it.javaClass.simpleName})" }
            sb.append("fstrim_mandatory_interval (sistem): $bootTrim\n")
        }

        sb.append("\n== Dump mentah logcat (bagian \"=== logcat ===\" di akhir berkas ini, TANPA filter) ==\n")
        sb.append(dump.describe(name)).append('\n')

        sb.append("\n== Status sisi-app (tanpa Shizuku) ==\n")
        val appSide = appSideState(app)
        sb.append(capTail(appSide, CAP_APP_SIDE)).append('\n')

        sb.append("\n== Alasan proses LagFix terakhir mati (ApplicationExitInfo) ==\n")
        val exits = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) exitReasons(app)
        else ExitReport("(butuh Android 11+)", emptyList())
        sb.append(exits.text).append('\n')

        val (fstrimLines, appLines) = if (ready) appendSystemSections(app, sb, dump.filtered) else 0 to 0
        val input = DiagnosisInput(
            nowStamp = stamp(now),
            device = "${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})",
            shizukuReady = ready,
            appSide = appSide,
            exits = exits.entries,
            dump = dump.facts(),
            whole = dump.scan,
            kept = dump.kept,
            fstrimLines = dump.filtered?.fstrim.orEmpty(),
            appEvents = dump.filtered?.app.orEmpty()
        )
        return SummaryParts(sb.toString(), fstrimLines, appLines, exits.entries.size, DiagnosisRender.build(input))
    }

    /** Bagian yg butuh Shizuku READY. Mengembalikan (jumlah baris fstrim, jumlah baris app) utk ringkasan UI. */
    private fun appendSystemSections(app: Context, sb: StringBuilder, filtered: TeeLines?): Pair<Int, Int> {
        deadlineAt = SystemClock.elapsedRealtime() + SYSTEM_BUDGET_MS // v98: anggaran waktu bagian ringkasan
        sb.append("\n== Ukuran buffer logcat & entri tertua buffer system (SEBELUM diperbesar) ==\n")
        sb.append(section("logcat -g 2>&1 | head -n 8").first).append('\n')
        sb.append(section("logcat -d -v threadtime -b system 2>&1 | head -n 3").first).append('\n')

        sb.append("\n== Jejak fstrim oleh sistem (logcat; boot = 'Running fstrim idle maintenance') ==\n")
        val f = filtered?.fstrim?.let(::teeSection) ?: section(
            "logcat -d -v threadtime $BUFFERS 2>&1 | grep -Ei '$PATTERN_FSTRIM' | " +
                "grep -vi '$PATTERN_FSTRIM_EXCLUDE' | tail -n 80"
        )
        sb.append(capTail(f.first, CAP_FSTRIM_LOG)).append('\n')

        sb.append("\n== Berkas penanda fstrim terakhir (ls = presisi menit; stat = presisi detik) ==\n")
        sb.append(capTail(section("ls -l /data/system/last-fstrim 2>&1").first, CAP_FSTRIM_MARKER)).append('\n')
        sb.append(capTail(section("stat /data/system/last-fstrim 2>&1").first, CAP_FSTRIM_MARKER)).append('\n')

        sb.append(
            "\n== dumpsys mount (baris maint/trim; jam kemungkinan UTC — bandingkan dgn zona app di atas) ==\n"
        )
        val mount = section("dumpsys mount 2>&1 | grep -Ei 'maint|trim' | head -n 10").first
        sb.append(capTail(mount, CAP_MOUNT)).append('\n')

        for (c in stateCommands(app.packageName)) {
            sb.append("\n== ${c.title} ==\n")
            sb.append(capTail(section(c.cmd).first, c.cap)).append('\n')
        }

        sb.append(
            "\n== Logcat terkait LagFix, hanya baris peristiwa (300 baris terakhir; " +
                "versi lengkap ada di bagian logcat berkas ini) ==\n"
        )
        val a = filtered?.app?.let(::teeSection) ?: section(
            "logcat -d -v threadtime $BUFFERS 2>&1 | grep -Ei '$PATTERN_APP_SCOPE' | " +
                "grep -Ei '$PATTERN_APP_EVENT' | tail -n 300"
        )
        sb.append(capTail(a.first, CAP_APP_LOG)).append('\n')

        // Perbesar buffer SETELAH semua pengambilan (tak mengubah data yg sedang ditangkap).
        sb.append("\n== Perbesar buffer logcat ke 16M (sementara, kembali normal saat reboot) ==\n")
        sb.append("perintah: ").append(BUFFER_RESIZE_CMD).append('\n')
        sb.append("hasil: ").append(section("$BUFFER_RESIZE_CMD 2>&1").first).append('\n')
        sb.append(section("logcat -g 2>&1 | head -n 8").first).append('\n')
        return f.second to a.second
    }

    // ---------------------------------------------------------------- dump mentah (streaming -> berkas teks)

    private class RawOutcome(
        val name: String,
        val where: String,
        val fileBytes: Long,
        val log: CopyResult,
        val uri: String?,
        val error: String?
    )

    /**
     * Keadaan satu percobaan dump mentah (dulu variabel lokal `captureRaw`, dipindah ke kelas agar fungsi tak melewati
     * batas detekt). Batch 1.3.2: [collect] membaca logcat SEKALI ke [LogTailSpool]; [writeLog] menyalin ekor
     * terbaru ke berkas dan boleh dijalankan ulang (fallback MediaStore -> app files dir) tanpa mengulang dump.
     */
    private class RawDump(private val ready: Boolean, spoolDir: File) {
        private val spool = LogTailSpool(spoolDir, LOG_BUDGET_BYTES)
        var logBytes = 0L
            private set
        var truncated = false
            private set
        var exit: Int? = null
            private set
        var shellError: String? = null
            private set
        var filtered: TeeLines? = null // Batch 1.0.3: saringan ringkasan dlm SATU pass dump; null = pakai shell
            private set
        var droppedBytes = 0L // Batch 1.3.1: byte logcat tertua yg dibuang agar berkas muat anggaran
            private set
        var scan: LogScan? = null // Batch 1.4.7: pindai satu-pass SELURUH dump (jendela, blok FATAL/ANR LagFix)
            private set
        var kept: LogScan? = null // Batch 1.4.7: jendela waktu bagian yang BENAR-BENAR masuk berkas
            private set

        /** Ada isi logcat untuk ditulis (Shizuku READY dan minimal 1 byte terbaca). */
        val hasLog: Boolean get() = ready && spool.totalBytes > 0L

        /**
         * Baca logcat penuh ke spool (hanya bila Shizuku READY), lalu ukur byte tertua yg dibuang. Tak melempar untuk
         * galat shell (dicatat). Batch 1.3.3: `meta` (memuat [droppedBytes]) ditulis SEBELUM ekor logcat, jadi
         * ukurannya diambil dulu lewat salinan ke [DiscardStream] (hasil sama dgn [writeLog]; `copyTo` idempoten).
         */
        fun collect() {
            if (!ready) return
            stream(spool)
            val probe = LogEventScanner(null, captureEvents = false) // sekaligus mengukur jendela waktu isi berkas
            // galat baca spool muncul lagi (dan dicatat) di [writeLog]
            runCatching { spool.copyTo(probe) }
            kept = probe.result()
            droppedBytes = spool.droppedBytes
        }

        /** Tulis ekor logcat MENTAH ke [out] (tanpa marker apa pun). Idempoten. */
        fun writeLog(out: OutputStream) {
            spool.copyTo(out)
            droppedBytes = spool.droppedBytes
        }

        /** Hapus berkas sementara spool. Aman dipanggil berulang. */
        fun release() = spool.close()

        fun copyResult() = CopyResult(logBytes, truncated, filtered, droppedBytes)

        fun facts() = DumpFacts(logBytes, droppedBytes, truncated, shellError)

        /** Satu baris untuk bagian ringkasan. */
        fun describe(name: String): String {
            val failure = shellError // salinan lokal: `var` tak bisa di-smart-cast (detekt NullableToStringCall)
            return when {
                !ready -> "(dilewati: butuh Shizuku READY)"
                failure != null -> "GAGAL: $failure"
                else -> "$name; logcat dibaca ${formatBytes(logBytes)}, exit=${exit ?: "?"}, " +
                    "terpotong=$truncated, dibuang_tertua=${formatBytes(droppedBytes)}"
            }
        }

        /**
         * Kepala berkas (selalu berakhir newline): `=== meta ===` (hanya bila READY), `=== ringkasan ===`,
         * `=== jurnal_diag ===`. Bagian logcat ([LOG_SECTION] + ekor mentah) ditulis SESUDAHNYA oleh [writePackage].
         */
        fun headText(diagnosis: String, summary: String, journal: String, now: Long): String {
            val text = (if (diagnosis.isNotEmpty()) diagnosis.trimEnd() + "\n" else "") +
                (if (ready) "=== meta ===\n" + meta(now) + "\n" else "") +
                "=== ringkasan ===\n" + summary + "\n=== jurnal_diag ===\n" + journal
            return if (text.endsWith('\n')) text else text + "\n"
        }

        private fun meta(now: Long): String = "Dump mentah LagFix (Batch 1.3.3)\nWaktu: ${stamp(now)} (zona app " +
            "${formatUtcOffset(TimeZone.getDefault().getOffset(now))})\nPerintah: $RAW_CMD\n" +
            "Byte logcat dibaca: $logBytes\nTerpotong batas $RAW_CAP_BYTES byte: $truncated\n" +
            "Byte tertua dibuang (anggaran bagian logcat $LOG_BUDGET_BYTES byte mentah): $droppedBytes\n" +
            "Exit: ${exit ?: "null"}\n" +
            "Galat shell: ${shellError ?: "-"}\nFormat baris: logcat -v threadtime (tanpa tahun/zona).\n"

        // Batas shell/I-O: logcat HARUS selalu menghasilkan bukti (prinsip v86) — Throwable apa pun (termasuk galat
        // refleksi Shizuku) dicatat ke berkas info/laporan, bukan dilempar & membatalkan seluruh snapshot.
        @Suppress("TooGenericExceptionCaught")
        private fun stream(spool: LogTailSpool) {
            var proc: Process? = null // v170: SELALU dibereskan di `finally` (normal, terpotong, galat spool)
            var dog: ProcessWatchdog? = null // v189: batas waktu dump
            val lineTee = LogLineTee(spool)
            val scanner = LogEventScanner(lineTee, captureEvents = true) // Batch 1.4.7: satu pass, byte tak berubah
            // v189: byte logcat yg SUDAH terbaca walau dump galat/dihentikan
            val counted = CountingStream(scanner)
            try {
                val p = shizukuProcess(RAW_CMD)
                proc = p
                dog = ProcessWatchdog(p, RAW_TIMEOUT_MS)
                val r = p.inputStream.use { copyCapped(it, counted, RAW_CAP_BYTES) }
                truncated = r.truncated
                if (r.truncated) {
                    runCatching { p.destroy() }
                } else {
                    exit = runCatching { p.waitFor() }.getOrNull()
                }
            } catch (e: Throwable) {
                // Galat dicatat di `shellError` -> bagian `meta`; bagian logcat TETAP data mentah (tanpa marker).
                shellError = "${e.javaClass.simpleName}: ${e.message ?: "null"}".take(ERR_MAX_SHELL)
            } finally {
                dog?.cancel()
                if (dog?.timedOut == true) {
                    val earlier = shellError?.let { "; $it" }.orEmpty()
                    shellError = "Waktu habis $RAW_TIMEOUT_MS ms (dump dihentikan)$earlier"
                }
                logBytes = counted.count
                proc?.let { BoundedShell.release(it) } // sesudah kode keluar dibaca (urutan penting, v135)
            }
            // Saringan HANYA dari dump utuh (tak galat/terpotong/habis waktu); selain itu ringkasan memakai shell.
            filtered = lineTee.takeIf { shellError == null && !truncated && logBytes > 0L }?.result()
            scan = runCatching { scanner.result() }.getOrNull() // valid utk byte yg terbaca walau dump galat
        }
    }

    // Batas I/O: Throwable apa pun dicatat sbg galat paket (RawOutcome.error), bukan dilempar ke UI.
    @Suppress("TooGenericExceptionCaught")
    private fun writePackage(app: Context, name: String, dump: RawDump, head: String): RawOutcome = try {
        val headBytes = head.toByteArray(Charsets.UTF_8)
        val written = writeRawText(app, name) { out ->
            out.write(headBytes)
            if (dump.hasLog) {
                out.write(LOG_SECTION.toByteArray(Charsets.UTF_8))
                dump.writeLog(out) // ekor mentah, bagian TERAKHIR berkas (idempoten: aman bila fill diulang)
            }
        }
        RawOutcome(name, written.where, written.fileBytes, dump.copyResult(), written.uri, dump.shellError)
    } catch (e: Throwable) {
        val err = "${e.javaClass.simpleName}: ${e.message ?: "null"}".take(ERR_MAX_SHELL)
        val partial = CopyResult(dump.logBytes, dump.truncated, null, dump.droppedBytes)
        // Batch 1.4.7: diagnosis + ringkasan + jurnal TIDAK ikut hilang hanya karena ekor logcat gagal ditulis.
        val rescue = runCatching {
            writeRawText(app, name) { out -> out.write((head + RESCUE_NOTE + err + "\n").toByteArray(Charsets.UTF_8)) }
        }.getOrNull()
        if (rescue != null) {
            RawOutcome(name, rescue.where, rescue.fileBytes, partial, rescue.uri, "$err (berkas hanya kepala)")
        } else {
            RawOutcome(name, NO_FILE, 0L, partial, null, err)
        }
    }

    private class RawWrite(val where: String, val fileBytes: Long, val uri: String?)

    private class CountingStream(private val inner: OutputStream) : OutputStream() {
        var count = 0L
            private set

        override fun write(b: Int) {
            inner.write(b)
            count++
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            inner.write(b, off, len)
            count += len
        }

        override fun flush() = inner.flush()
        override fun close() = inner.close()
    }

    /**
     * Tulis berkas TEKS MENTAH (tanpa zip) ke Documents/LagFix (MediaStore API 29+, siklus IS_PENDING resmi seperti
     * CrashLogger); gagal -> baris MediaStore dihapus & fallback ke app files dir. [fill] boleh dijalankan 2x bila
     * jalur pertama gagal di tengah — karena itu [fill] harus idempoten (spool boleh disalin ulang).
     */
    private fun writeRawText(ctx: Context, name: String, fill: (OutputStream) -> Unit): RawWrite {
        var mediaError: Throwable? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = ctx.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/LagFix/")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = runCatching {
                resolver.insert(MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values)
            }.getOrElse {
                mediaError = it
                null
            }
            if (uri != null) {
                val attempt = runCatching {
                    val os = resolver.openOutputStream(uri)
                        ?: throw IOException("openOutputStream() return null untuk uri: $uri")
                    val counting = CountingStream(os)
                    counting.buffered().use(fill)
                    counting.count
                }
                if (attempt.isSuccess) {
                    runCatching {
                        val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                        resolver.update(uri, done, null, null)
                    }
                    return RawWrite("Documents/LagFix/$name", attempt.getOrDefault(0L), uri.toString())
                }
                mediaError = attempt.exceptionOrNull()
                runCatching { resolver.delete(uri, null, null) } // jangan tinggalkan baris pending 0 byte
            } else if (mediaError == null) {
                mediaError = IOException("contentResolver.insert() return null (MediaStore menolak buat row)")
            }
        }
        val dir = ctx.getExternalFilesDir(null) ?: ctx.filesDir
        val file = File(dir, name)
        file.outputStream().buffered().use(fill)
        val note = mediaError?.let { " [MediaStore gagal: ${it.message ?: "null"}]" }.orEmpty()
        return RawWrite("App files (cadangan): ${file.absolutePath}$note", file.length(), null)
    }

    /** Proses shell via Shizuku (refleksi, pola sama dgn `FstrimExecutor.sh`) — stdout+stderr digabung. */
    internal fun shizukuProcess(cmd: String): Process { // v124: internal agar dipakai `KillCatcher`
        val m = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        m.isAccessible = true
        return m.invoke(null, arrayOf("sh", "-c", "$cmd 2>&1"), null, null) as Process
    }

    // ---------------------------------------------------------------- status sisi-app (tanpa Shizuku)

    private fun appSideState(ctx: Context): String {
        val lines = mutableListOf<String>()
        fun item(label: String, block: () -> Any?) {
            lines += "$label: " + runCatching { block()?.toString() ?: "null" }
                .getOrElse { "(gagal: ${it.javaClass.simpleName}: ${it.message ?: "null"})".take(ERR_MAX_ITEM) }
        }
        item(AppSideLabels.VERSION) {
            @Suppress("DEPRECATION") // PackageInfoFlags baru hanya API 33+; minSdk 26 -> overload lama cukup.
            val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
            "${info.versionName ?: "?"} (${PackageInfoCompat.getLongVersionCode(info)})"
        }
        item(AppSideLabels.TOGGLE) { Prefs(ctx).persistentServiceEnabled }
        item("Umur proses app") {
            val ageMs = SystemClock.elapsedRealtime() - android.os.Process.getStartElapsedRealtime()
            "${ageMs / MS_PER_SECOND} dtk"
        }
        item(AppSideLabels.NOTIF_ALLOWED) {
            ctx.getSystemService(NotificationManager::class.java)?.areNotificationsEnabled()
        }
        item("Notifikasi aktif milik app") {
            val list = ctx.getSystemService(NotificationManager::class.java)?.activeNotifications.orEmpty()
            if (list.isEmpty()) "(tidak ada)" else list.joinToString(" | ") {
                "id=${it.id} channel=${it.notification.channelId} " +
                    "flags=0x${Integer.toHexString(it.notification.flags)} " +
                    // Batch 1.4.9: jam SAAT DIBACA (bukan awal pengambilan): paket 1.4.8 mencetak umur=8dtk padahal
                    // dibaca ~67 dtk sesudah dump mulai (umur proses di baris atasnya 75 dtk).
                    "umur=${(System.currentTimeMillis() - it.postTime) / MS_PER_SECOND}dtk"
            }
        }
        item(AppSideLabels.SERVICE) {
            val am = ctx.getSystemService(ActivityManager::class.java)
            @Suppress("DEPRECATION") // sejak API 26 hanya mengembalikan servis milik app sendiri — cukup.
            val svc = am?.getRunningServices(MAX_RUNNING_SERVICES).orEmpty()
                .firstOrNull { it.service.className == PersistentTrimService::class.java.name }
            if (svc == null) "tidak" else "ya (foreground=${svc.foreground})"
        }
        item(AppSideLabels.BATTERY) {
            ctx.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(ctx.packageName)
        }
        item("Recents (baca balik flag task app)") { recentsReadBack(ctx) } // v134
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            item(AppSideLabels.RESTRICTED) {
                ctx.getSystemService(ActivityManager::class.java)?.isBackgroundRestricted
            }
            item(AppSideLabels.BUCKET) {
                val b = ctx.getSystemService(UsageStatsManager::class.java)?.appStandbyBucket
                if (b == null) "(tidak tersedia)" else "${standbyBucketName(b)} ($b)"
            }
        }
        return lines.joinToString("\n")
    }

    // ---------------------------------------------------------------- helper

    /**
     * Jalankan [cmd] lewat Shizuku; (teks, jumlah baris non-kosong). Tak pernah melempar: batas shell/I-O,
     * galat apa pun (Throwable) dicatat sbg teks bagian itu supaya bagian lain tetap terambil (prinsip v86).
     * v98: dibatasi [SECTION_TIMEOUT_MS] per perintah & [SYSTEM_BUDGET_MS] total ([BoundedShell]); lewat batas ->
     * keluaran parsial + penanda, bukan menahan seluruh snapshot.
     */
    @Suppress("TooGenericExceptionCaught")
    private fun section(cmd: String): Pair<String, Int> = try {
        val left = deadlineAt - SystemClock.elapsedRealtime()
        if (left <= 0L) {
            "(dilewati: anggaran waktu ringkasan habis; data lengkap ada di bagian logcat berkas ini)" to 0
        } else {
            val r = BoundedShell.run(minOf(SECTION_TIMEOUT_MS, left)) { shizukuProcess(cmd) }
            val t = r.output.trim()
            val note = if (r.timedOut) "\n[dihentikan: melewati batas waktu]" else ""
            if (t.isEmpty()) "(kosong, exit=${r.exit ?: "null"}$note)" to 0 else (t + note) to countNonBlankLines(t)
        }
    } catch (e: Throwable) {
        "(gagal: ${e.javaClass.simpleName}: ${e.message ?: "null"})".take(ERR_MAX_SECTION) to 0
    }

    // Batas sistem (ActivityManager): galat apa pun dicatat sbg teks, tak membatalkan snapshot (prinsip v86).
    @Suppress("TooGenericExceptionCaught")
    @RequiresApi(Build.VERSION_CODES.R)
    private fun exitReasons(ctx: Context): ExitReport {
        return try {
            val am = ctx.getSystemService(ActivityManager::class.java)
                ?: return ExitReport("(ActivityManager tidak tersedia)", emptyList())
            val list = am.getHistoricalProcessExitReasons(null, 0, MAX_EXIT_RECORDS)
            if (list.isEmpty()) {
                ExitReport("(kosong)", emptyList())
            } else {
                val text = list.joinToString("\n") { i ->
                    "${stamp(i.timestamp)} pid=${i.pid} reason=${exitReasonName(i.reason)}(${i.reason}) " +
                        "status=${i.status} importance=${i.importance} desc=${i.description ?: "-"}"
                }
                ExitReport(text, list.map { ExitEntry(it.timestamp, exitReasonName(it.reason)) })
            }
        } catch (e: Throwable) {
            ExitReport("(gagal: ${e.javaClass.simpleName}: ${e.message ?: "null"})".take(ERR_MAX_SECTION), emptyList())
        }
    }
}
