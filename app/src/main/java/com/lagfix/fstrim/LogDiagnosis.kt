@file:Suppress("MagicNumber") // file token: angka literal (kolom threadtime, batas baris/blok, hari per bulan)

package com.lagfix.fstrim

import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * Batch 1.4.7 (perintah user: "restrukturisasi mekanisme pengumpulan/diagnostik logcat, agar lebih actionable, easy to
 * use, dan lebih dapat diandalkan untuk sarana debugging"). Paket log lama = kepala panjang (puluhan bagian) + dump
 * mentah; pembaca harus menyisir sendiri. Kini bagian PERTAMA berkas = `=== diagnosis ===`: jendela waktu logcat,
 * temuan otomatis berperingkat (KRITIS / CEK / INFO) masing-masing dgn AKSI, dan bukti ringkas (blok FATAL/ANR LagFix,
 * error terakhir, alasan proses mati, jejak fstrim). Berkas ini murni JVM (tanpa Android/Compose): pemindai aliran
 * ([LogEventScanner]) disisipkan di rantai dump yang sama (nol pass logcat baru), aturan temuan ([DiagnosisRules]) dan
 * penyaji ([DiagnosisRender]) fungsi murni yang diuji unit. Aturan lama tetap: SATU berkas teks mentah, bagian logcat
 * mentah di AKHIR berkas tanpa marker/bagian sesudahnya, anggaran 24 MB.
 */

private const val SCAN_MAX_LINE_BYTES = 16 * 1024 // baris > batas dipotong utk analisis (byte tetap diteruskan utuh)
private const val SCAN_NEWLINE: Byte = 10
private const val STAMP_LEN = 18 // "MM-DD HH:MM:SS.mmm"
private const val MIN_THREADTIME_LEN = STAMP_LEN + 8
private const val FATAL_BODY_LINES = 24
private const val ANR_BODY_LINES = 6
private const val NATIVE_BODY_LINES = 2
private const val KEEP_BLOCKS = 5
private const val KEEP_ERRORS = 10
private const val LINE_CAP = 300
private const val FATAL_MARK = "FATAL EXCEPTION"
private const val ANR_MARK = "ANR in "
private const val NATIVE_MARK = "Fatal signal"
private const val LAGFIX_TAG = "lagfix"
private const val LEVELS = "VDIWEFA"
private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3600L
private const val SECONDS_PER_DAY = 86_400L
private const val SECONDS_PER_YEAR = 365L * SECONDS_PER_DAY
private const val SHORT_WINDOW_SECONDS = 300L
private const val BUCKET_RARE_MIN = 40
private const val EVIDENCE_EXITS = 8
private const val EVIDENCE_FSTRIM = 3
private const val EVIDENCE_BLOCKS = 2
private const val TITLE_CAP = 160

private val DAYS_BEFORE_MONTH = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
private val STAMP_FIELD_STARTS = intArrayOf(0, 3, 6, 9, 12) // offset MM, DD, HH, mm, ss pada "MM-DD HH:MM:SS.mmm"

/**
 * Penanda baris E/F yang menyebut LagFix tetapi BUKAN galat kode LagFix: derau tiap instal/ganti-proses dan vendor
 * (bukti: paket log nyata 2026-12-06, 19 dari 19 baris di jendela berkas = dex2oat hiddenapi, InputDispatcher
 * "Channel is unrecoverably broken", TABE install info, phonemaster, [perfctl]/legacy_receive_flag). Baris tetap ada
 * utuh di bagian logcat; penanda hanya mencegahnya dihitung sbg temuan.
 */
private val CHATTER_MARKS = listOf(
    " E dex2oat", " E TABE-", " E phonemaster_log:",
    "Channel is unrecoverably broken", "[perfctl]", "legacy_receive_flag"
)

/** Label baris "Status sisi-app" (`LogcatSnapshot.appSideState`); dipakai pembuat DAN pembaca agar tak berselisih. */
internal object AppSideLabels {
    const val VERSION = "Versi app"
    const val TOGGLE = "Toggle layanan persisten (Prefs)"
    const val NOTIF_ALLOWED = "Notifikasi diizinkan"
    const val SERVICE = "Servis PersistentTrimService berjalan"
    const val BATTERY = "Pengecualian optimasi baterai"
    const val RESTRICTED = "Dibatasi di latar belakang (isBackgroundRestricted)"
    const val BUCKET = "Standby bucket"
}

/** "MM-DD HH:MM:SS.mmm" bila [line] berformat `logcat -v threadtime`, selain itu null. Murni. */
internal fun threadtimeStamp(line: String): String? {
    if (line.length < MIN_THREADTIME_LEN) return null
    val shaped = line[2] == '-' && line[5] == ' ' && line[8] == ':' && line[11] == ':' && line[14] == '.'
    return if (shaped && line[0].isDigit() && line[17].isDigit()) line.substring(0, STAMP_LEN) else null
}

/** Huruf level (V/D/I/W/E/F/A) dari baris threadtime (sesudah PID dan TID), atau null. Murni. */
internal fun threadtimeLevel(line: String): Char? {
    var i = STAMP_LEN
    repeat(2) { // lewati PID lalu TID
        while (i < line.length && line[i] == ' ') i++
        while (i < line.length && line[i] != ' ') i++
    }
    while (i < line.length && line[i] == ' ') i++
    return line.getOrNull(i)?.takeIf { it in LEVELS }
}

/** Token PID (kolom pertama sesudah stempel) dari baris threadtime, atau null. Murni. */
internal fun threadtimePid(line: String): String? {
    var i = STAMP_LEN
    while (i < line.length && line[i] == ' ') i++
    val start = i
    while (i < line.length && line[i] != ' ') i++
    return if (i > start) line.substring(start, i) else null
}

/** Detik sejak awal tahun (tahun diabaikan; logcat tak memuat tahun) dari stempel threadtime; null bila tak valid. */
internal fun stampSeconds(stamp: String): Long? {
    val fields = if (stamp.length < STAMP_LEN) {
        emptyList<Int?>()
    } else {
        STAMP_FIELD_STARTS.map { stamp.substring(it, it + 2).toIntOrNull() }
    }
    val v = fields.filterNotNull().takeIf { it.size == STAMP_FIELD_STARTS.size && it[0] in 1..12 }
    return v?.let { f -> // f = [bulan, hari, jam, menit, detik]; tanpa destructuring 5 entri (detekt maks 3)
        val days = DAYS_BEFORE_MONTH[f[0] - 1] + f[1]
        ((days * 24L + f[2]) * SECONDS_PER_MINUTE + f[3]) * SECONDS_PER_MINUTE + f[4]
    }
}

/** Lebar jendela [first]..[last] dalam detik (melewati pergantian tahun ditambah 365 hari); null bila tak terbaca. */
internal fun windowSeconds(first: String?, last: String?): Long? {
    val a = first?.let(::stampSeconds)
    val b = last?.let(::stampSeconds)
    return when {
        a == null || b == null -> null
        b >= a -> b - a
        else -> b - a + SECONDS_PER_YEAR
    }
}

/** "1 j 29 mnt" / "5 mnt 12 dtk" / "42 dtk". Murni. */
internal fun formatWindowSpan(seconds: Long): String {
    val h = seconds / SECONDS_PER_HOUR
    val m = seconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    val s = seconds % SECONDS_PER_MINUTE
    return when {
        h > 0 -> "$h j $m mnt"
        m > 0 -> "$m mnt $s dtk"
        else -> "$s dtk"
    }
}

/** Stempel "MM-dd HH:mm:ss" zona perangkat (sama dgn jam logcat) dari milidetik. */
internal fun exitStamp(ms: Long): String = SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(Date(ms))

/** True bila [line] (E/F yang menyebut LagFix) hanya derau instal/vendor ([CHATTER_MARKS]), bukan galat kode LagFix. */
internal fun isInstallChatter(line: String): Boolean = CHATTER_MARKS.any { line.contains(it) }

/** Pasangan "label: nilai" dari teks status sisi-app (label = sebelum ": " pertama; label ganda: yg pertama). */
internal fun parseAppSide(text: String): Map<String, String> {
    val out = LinkedHashMap<String, String>()
    for (line in text.lineSequence()) {
        val cut = line.indexOf(": ")
        if (cut > 0) out.putIfAbsent(line.substring(0, cut), line.substring(cut + 2).trim())
    }
    return out
}

/** Hasil pindai aliran logcat: jendela waktu, blok crash/ANR LagFix, dan baris level E/F yang menyebut LagFix. */
internal data class LogScan(
    val lines: Long,
    val first: String?,
    val last: String?,
    val fatal: List<String>,
    val anr: List<String>,
    val errorCount: Int,
    val errors: List<String>
)

/** Pengumpul blok peristiwa (FATAL/ANR/sinyal native) dan baris galat yang menyebut LagFix. */
private class EventCollector {
    val fatal = ArrayDeque<String>()
    val anr = ArrayDeque<String>()
    val errors = ArrayDeque<String>()
    var errorCount = 0
        private set
    private val block = ArrayList<String>()
    private var left = 0
    private var target = fatal
    private var blockPid: String? = null

    /**
     * Proses satu baris: mulai blok baru (menutup blok yg terbuka), isi blok yg sedang dikumpulkan (HANYA baris dgn PID
     * sama, karena logcat menyisipkan proses lain di tengah), atau hitung sbg galat biasa.
     */
    fun offer(line: String, level: Char?, pid: String?) {
        val short = line.take(LINE_CAP)
        val mine = line.contains(LAGFIX_TAG, ignoreCase = true)
        val failing = (level == 'E' || level == 'F') && mine
        val start = when {
            line.contains(FATAL_MARK) -> fatal to FATAL_BODY_LINES
            line.contains(ANR_MARK) && mine -> anr to ANR_BODY_LINES
            line.contains(NATIVE_MARK) && mine -> fatal to NATIVE_BODY_LINES
            else -> null
        }
        when {
            start != null -> {
                if (block.isNotEmpty()) close()
                block.add(short)
                target = start.first
                left = start.second
                blockPid = pid
            }
            left > 0 && pid == blockPid -> {
                block.add(short)
                left--
                if (left == 0) close()
            }
            failing && !isInstallChatter(short) -> {
                errorCount++
                keep(errors, short, KEEP_ERRORS)
            }
        }
    }

    /** Tutup blok yang belum lengkap saat aliran berakhir. */
    fun finish() {
        if (block.isNotEmpty()) close()
    }

    private fun close() {
        val mine = block.any { it.contains(LAGFIX_TAG, ignoreCase = true) }
        if (mine) keep(target, block.joinToString("\n"), KEEP_BLOCKS)
        block.clear()
        left = 0
    }

    private fun keep(q: ArrayDeque<String>, value: String, max: Int) {
        q.addLast(value)
        if (q.size > max) q.removeFirst()
    }
}

/**
 * Penerus [OutputStream] yang meneruskan SEMUA byte ke [inner] (null = hanya memindai) sambil memindai baris
 * threadtime satu-pass: jendela waktu (baris pertama/terakhir bercap waktu), jumlah baris, dan bila [captureEvents]
 * blok FATAL/ANR/sinyal native + galat E/F yang menyebut LagFix. Baris > 16 KiB dipotong HANYA utk analisis.
 */
internal class LogEventScanner(
    private val inner: OutputStream?,
    private val captureEvents: Boolean
) : OutputStream() {
    private val buf = ByteArray(SCAN_MAX_LINE_BYTES)
    private var used = 0
    private var lines = 0L
    private var first: String? = null
    private var last: String? = null
    private val events = EventCollector()

    override fun write(b: Int) {
        inner?.write(b)
        feed(byteArrayOf(b.toByte()), 0, 1)
    }

    override fun write(b: ByteArray, off: Int, len: Int) {
        inner?.write(b, off, len)
        feed(b, off, len)
    }

    override fun flush() {
        inner?.flush()
    }

    override fun close() {
        inner?.close()
    }

    /** Proses sisa baris terakhir (tanpa newline) lalu serahkan hasil. Panggil sesudah byte terakhir. */
    fun result(): LogScan {
        endLine()
        events.finish()
        return LogScan(
            lines, first, last, events.fatal.toList(), events.anr.toList(), events.errorCount, events.errors.toList()
        )
    }

    private fun feed(b: ByteArray, off: Int, count: Int) {
        var start = off
        val end = off + count
        while (start < end) {
            var nl = start
            while (nl < end && b[nl] != SCAN_NEWLINE) nl++
            val room = minOf(nl - start, buf.size - used)
            if (room > 0) {
                System.arraycopy(b, start, buf, used, room)
                used += room
            }
            if (nl < end) endLine()
            start = nl + 1
        }
    }

    private fun endLine() {
        if (used > 0) {
            consider(String(buf, 0, used, Charsets.UTF_8))
            used = 0
        }
    }

    private fun consider(line: String) {
        lines++
        val stamp = threadtimeStamp(line)
        if (stamp != null) {
            if (first == null) first = stamp
            last = stamp
        }
        if (captureEvents) {
            val timed = stamp != null
            events.offer(line, if (timed) threadtimeLevel(line) else null, if (timed) threadtimePid(line) else null)
        }
    }
}

/** Fakta dump logcat untuk diagnosis (apa adanya dari `RawDump`). */
internal data class DumpFacts(val logBytes: Long, val droppedBytes: Long, val truncated: Boolean, val error: String?) {
    /** Dump ada isinya, tanpa galat dan tak terpotong: aturan yg menyimpulkan "tak ada jejak X" baru berlaku. */
    val usable: Boolean get() = logBytes > 0L && error == null && !truncated
}

/** Satu catatan `ApplicationExitInfo`: waktu (ms) dan nama alasan (mis. "CRASH", "SIGNALED"). */
internal class ExitEntry(val timeMs: Long, val reason: String)

/** Teks bagian "Alasan proses mati" + catatan terstrukturnya (terbaru dulu). */
internal class ExitReport(val text: String, val entries: List<ExitEntry>)

/** Semua masukan diagnosis; dibangun oleh `LogcatSnapshot.buildSummary`. */
internal data class DiagnosisInput(
    val nowStamp: String,
    val device: String,
    val shizukuReady: Boolean,
    val appSide: String,
    val exits: List<ExitEntry>,
    val dump: DumpFacts,
    val whole: LogScan?,
    val kept: LogScan?,
    val fstrimLines: List<String>,
    val appEvents: List<String>
)

internal enum class Severity(val tag: String) { CRITICAL("KRITIS"), CHECK("CEK"), INFO("INFO") }

/** Satu temuan: [title] apa yang terjadi, [action] apa yang dilakukan/dilihat berikutnya. */
internal data class Finding(val severity: Severity, val title: String, val action: String)

/** Bagian `=== diagnosis ===` ([text]) dan satu baris ringkasnya utk UI ([verdict]). */
internal class DiagnosisReport(val text: String, val verdict: String)

/** Aturan temuan otomatis: fungsi murni dari [DiagnosisInput] ke daftar [Finding] (KRITIS dulu). */
internal object DiagnosisRules {
    private val crashReasons = setOf("CRASH", "CRASH_NATIVE", "INITIALIZATION_FAILURE")
    private val killReasons = setOf("LOW_MEMORY", "EXCESSIVE_RESOURCE_USAGE", "SIGNALED", "DEPENDENCY_DIED")
    private val handledReasons = crashReasons + killReasons + "ANR"

    /**
     * Baris PENYEBAB kill (bukan akibatnya): `am_kill`, `Killing <pid>:`, `Process ... has died`, SIGKILL. Kata "died"
     * polos sengaja TIDAK dipakai: ia cocok dgn `diedResults:[...]` di tiap baris APP_START_OCCURRED (bukti log nyata
     * 2026-12-06: 72 "kill" palsu) dan dgn akibat kill (WINDOW DIED, app died, onProcessDied).
     */
    private val killLine = Regex("am_kill|Killing \\d+:|has died|sigkill", RegexOption.IGNORE_CASE)

    /** Kill terencana: instal/pembaruan paket dan force-stop (`stop <paket> due to ...`), bukan sistem yg membunuh. */
    private val plannedKill = Regex("installPackageLI|PACKAGE UPDATED|stop \\S+ due to", RegexOption.IGNORE_CASE)
    private val bucketNumber = Regex("\\((\\d+)\\)")

    /** Penanda JALANNYA pemeliharaan fstrim (`vold: idle maintenance started/completed`, `Running fstrim`). */
    private val runTrace = Regex("idle maintenance (started|completed)|Running fstrim", RegexOption.IGNORE_CASE)

    /**
     * Baris yang menandai fstrim BENAR-BENAR jalan; bila tak ada, semua [lines] apa adanya. Bukti log nyata 2026-12-06:
     * 80 baris fstrim terakhir didominasi `StorageManagerService: Set smart idle maintenance` per jam (pengaturan
     * jadwal, bukan jalannya fstrim), sedangkan jalannya = `vold: idle maintenance started/completed`.
     */
    fun fstrimRuns(lines: List<String>): List<String> = lines.filter { runTrace.containsMatchIn(it) }.ifEmpty { lines }

    fun diagnose(i: DiagnosisInput): List<Finding> {
        val all = (dump(i) + crashes(i) + exits(i) + appState(i) + fstrim(i)).sortedBy { it.severity.ordinal }
        if (all.any { it.severity != Severity.INFO }) return all
        return all + Finding(
            Severity.INFO,
            "Tidak ada temuan otomatis (crash, ANR, pembatasan sistem, galat dump).",
            "Bukan berarti tak ada bug: baca bagian logcat di sekitar waktu masalah terjadi."
        )
    }

    private fun dump(i: DiagnosisInput): List<Finding> {
        val d = i.dump
        val out = ArrayList<Finding>()
        val error = d.error
        when {
            !i.shizukuReady -> out.add(
                Finding(
                    Severity.CHECK,
                    "Logcat sistem TIDAK ikut (Shizuku belum siap).",
                    "Buka Shizuku, pastikan berjalan dan LagFix diizinkan, lalu ambil paket log lagi."
                )
            )
            error != null -> out.add(
                Finding(
                    Severity.CRITICAL,
                    "Dump logcat bermasalah: ${error.take(TITLE_CAP)}",
                    "Ambil paket log sekali lagi; bila terulang kirim berkas ini (bagian meta memuat galat)."
                )
            )
            d.logBytes <= 0L -> out.add(
                Finding(
                    Severity.CRITICAL,
                    "Dump logcat kosong (0 byte).",
                    "Pastikan Shizuku siap lalu ambil ulang; bila tetap kosong buffer logcat dikosongkan sistem."
                )
            )
        }
        if (i.shizukuReady && d.droppedBytes > 0L) {
            out.add(
                Finding(
                    Severity.CHECK,
                    "Jendela log TIDAK utuh: ${formatBytes(d.droppedBytes)} tertua dibuang (batas unggah 30 MB).",
                    "Ambil paket log SEGERA setelah kejadian; kejadian sebelum awal jendela tak ada di berkas ini."
                )
            )
        }
        if (d.truncated) {
            out.add(
                Finding(
                    Severity.CHECK,
                    "Dump terpotong pagar 512 MiB: baris TERBARU mungkin hilang.",
                    "Ambil paket log lagi; bila terulang laporkan (buffer logcat sangat besar)."
                )
            )
        }
        shortWindow(i)?.let(out::add)
        return out
    }

    private fun shortWindow(i: DiagnosisInput): Finding? {
        val k = i.kept
        val sec = if (i.shizukuReady && k != null) windowSeconds(k.first, k.last) else null
        if (sec == null || sec >= SHORT_WINDOW_SECONDS) return null
        return Finding(
            Severity.CHECK,
            "Jendela logcat pendek (${formatWindowSpan(sec)}): buffer sistem berputar cepat.",
            "Tekan Ambil paket log SEBELUM menguji (buffer diperbesar ke 16M) lalu sekali lagi sesudahnya."
        )
    }

    private fun crashes(i: DiagnosisInput): List<Finding> {
        val w = i.whole ?: return emptyList()
        val out = ArrayList<Finding>()
        if (w.fatal.isNotEmpty()) {
            out.add(
                Finding(
                    Severity.CRITICAL,
                    "Crash LagFix tercatat di logcat: ${w.fatal.size} blok (terbaru ${blockStamp(w.fatal.last())}).",
                    "Baca blok FATAL di bagian Bukti; cari \"FATAL EXCEPTION\" di logcat, baca ±30 dtk sebelumnya."
                )
            )
        }
        if (w.anr.isNotEmpty()) {
            out.add(
                Finding(
                    Severity.CRITICAL,
                    "ANR LagFix tercatat di logcat: ${w.anr.size} blok (terbaru ${blockStamp(w.anr.last())}).",
                    "Baca blok ANR di bagian Bukti; cari \"ANR in\" di bagian logcat dan thread yang macet."
                )
            )
        }
        if (w.errorCount > 0) {
            out.add(
                Finding(
                    Severity.CHECK,
                    "${w.errorCount} baris level E/F menyebut LagFix di logcat.",
                    "Lihat \"Error/Fatal\" di bagian Bukti, lalu cari waktunya di bagian logcat."
                )
            )
        }
        return out
    }

    private fun blockStamp(block: String): String = threadtimeStamp(block.substringBefore('\n')) ?: "?"

    private fun exits(i: DiagnosisInput): List<Finding> {
        if (i.exits.isEmpty()) return emptyList()
        val out = ArrayList<Finding>()
        val crash = i.exits.filter { it.reason in crashReasons }
        val anr = i.exits.filter { it.reason == "ANR" }
        val kills = i.exits.filter { it.reason in killReasons }
        if (crash.isNotEmpty()) {
            out.add(
                Finding(
                    Severity.CRITICAL,
                    "Proses LagFix CRASH ${crash.size}x (terakhir ${exitStamp(crash.first().timeMs)}).",
                    "Cari waktu itu di logcat (\"FATAL EXCEPTION\") dan jurnal_diag; bila tak ada, jendela berputar."
                )
            )
        }
        if (anr.isNotEmpty()) {
            out.add(
                Finding(
                    Severity.CRITICAL,
                    "Proses LagFix ANR ${anr.size}x (terakhir ${exitStamp(anr.first().timeMs)}).",
                    "Cari \"ANR in\" di logcat pada waktu itu; ambil paket log segera setelah ANR berikutnya."
                )
            )
        }
        if (kills.isNotEmpty()) {
            val counts = kills.groupingBy { it.reason }.eachCount()
            val detail = counts.entries.joinToString(", ") { "${it.key} ${it.value}" }
            out.add(
                Finding(
                    Severity.CHECK,
                    "Sistem mematikan LagFix ${kills.size}x ($detail; terakhir ${exitStamp(kills.first().timeMs)}).",
                    "Cari \"am_kill\"/\"Killing\"/\"lowmemorykiller\" di logcat pada waktu itu; cek pembatasan baterai."
                )
            )
        }
        val rest = i.exits.filter { it.reason !in handledReasons }
        if (rest.isNotEmpty()) {
            val counts = rest.groupingBy { it.reason }.eachCount()
            val detail = counts.entries.joinToString(", ") { "${it.key} ${it.value}" }
            out.add(
                Finding(
                    Severity.INFO,
                    "${rest.size} catatan proses berakhir biasa/diminta ($detail).",
                    "Tak perlu tindakan kecuali waktunya cocok dengan keluhan."
                )
            )
        }
        return out
    }

    private fun appState(i: DiagnosisInput): List<Finding> {
        val s = parseAppSide(i.appSide)
        val persistent = s[AppSideLabels.TOGGLE] == "true"
        val out = ArrayList<Finding>()
        if (s[AppSideLabels.RESTRICTED] == "true") {
            out.add(
                Finding(
                    Severity.CHECK,
                    "LagFix dibatasi di latar belakang (isBackgroundRestricted=true).",
                    "Setelan > Aplikasi > LagFix > Baterai > pilih Tidak dibatasi."
                )
            )
        }
        if (persistent && s[AppSideLabels.BATTERY] == "false") {
            out.add(
                Finding(
                    Severity.CHECK,
                    "Layanan persisten aktif tapi optimasi baterai MASIH berlaku untuk LagFix.",
                    "Setelan > Baterai > Pengecualian optimasi: izinkan LagFix."
                )
            )
        }
        if (persistent && s[AppSideLabels.SERVICE]?.startsWith("tidak") == true) {
            out.add(
                Finding(
                    Severity.CHECK,
                    "Layanan persisten aktif di pengaturan tapi TIDAK berjalan.",
                    "Buka LagFix sekali agar layanan mulai; bila terulang lihat jurnal_diag (persistent_service)."
                )
            )
        }
        if (s[AppSideLabels.NOTIF_ALLOWED] == "false") {
            out.add(
                Finding(
                    Severity.CHECK,
                    "Notifikasi LagFix dimatikan (notifikasi layanan persisten bisa hilang).",
                    "Setelan > Aplikasi > LagFix > Notifikasi: aktifkan."
                )
            )
        }
        val bucket = s[AppSideLabels.BUCKET]?.let { bucketNumber.find(it)?.groupValues?.get(1)?.toIntOrNull() }
        if (bucket != null && bucket >= BUCKET_RARE_MIN) {
            out.add(
                Finding(
                    Severity.CHECK,
                    "Standby bucket ${s[AppSideLabels.BUCKET]}: tugas terjadwal bisa tertunda.",
                    "Pakai LagFix lebih sering atau setel Tidak dibatasi; cek JobScheduler di bagian ringkasan."
                )
            )
        }
        return out
    }

    private fun fstrim(i: DiagnosisInput): List<Finding> {
        if (!i.shizukuReady || !i.dump.usable) return emptyList()
        val out = ArrayList<Finding>()
        val lastFstrim = fstrimRuns(i.fstrimLines).lastOrNull()
        if (lastFstrim == null) {
            out.add(
                Finding(
                    Severity.CHECK,
                    "Tak ada jejak fstrim sistem di jendela logcat.",
                    "Wajar bila jendela pendek; bila fstrim diharapkan jalan cek last-fstrim dan jadwal di ringkasan."
                )
            )
        } else {
            out.add(
                Finding(
                    Severity.INFO,
                    "Jejak fstrim sistem terakhir: ${lastFstrim.take(TITLE_CAP)}",
                    "Cocokkan waktunya dengan jadwal; detail ada di ringkasan (last-fstrim)."
                )
            )
        }
        val kills = i.appEvents.filter { killLine.containsMatchIn(it) && !plannedKill.containsMatchIn(it) }
        if (kills.isNotEmpty()) {
            out.add(
                Finding(
                    Severity.CHECK,
                    "${kills.size} peristiwa kill LagFix di logcat selain instal/force-stop " +
                        "(terbaru: ${kills.last().take(TITLE_CAP)}).",
                    "Cari baris itu di bagian logcat; lihat siapa yang mem-kill dan alasannya (am_kill reason)."
                )
            )
        }
        return out
    }
}

/** Penyaji bagian `=== diagnosis ===`. */
internal object DiagnosisRender {
    /** Tak pernah melempar: galat penyajian menjadi teks, bukan membatalkan paket log. */
    @Suppress("TooGenericExceptionCaught")
    fun build(i: DiagnosisInput): DiagnosisReport = try {
        val findings = DiagnosisRules.diagnose(i)
        DiagnosisReport(render(i, findings), verdict(findings))
    } catch (e: Throwable) {
        val why = "${e.javaClass.simpleName}: ${e.message ?: "null"}".take(TITLE_CAP)
        DiagnosisReport("=== diagnosis ===\n(diagnosis otomatis GAGAL dibuat: $why)\n", "")
    }

    /** Satu baris ringkas utk UI, mis. "Temuan: 1 KRITIS, 2 CEK, 1 INFO". */
    fun verdict(findings: List<Finding>): String {
        val counts = Severity.entries.map { s -> s to findings.count { it.severity == s } }.filter { it.second > 0 }
        val actionable = counts.any { it.first != Severity.INFO }
        return if (actionable) "Temuan: " + counts.joinToString(", ") { "${it.second} ${it.first.tag}" }
        else "Temuan: tidak ada KRITIS/CEK"
    }

    private fun windowLine(i: DiagnosisInput): String {
        val k = i.kept
        val first = k?.first
        return when {
            !i.shizukuReady -> "Jendela logcat: (tidak ada: Shizuku belum siap)"
            k == null || first == null -> "Jendela logcat: (tidak terbaca)"
            else -> {
                val last = k.last ?: "?"
                val span = windowSeconds(first, k.last)?.let { formatWindowSpan(it) } ?: "?"
                val kept = formatBytes((i.dump.logBytes - i.dump.droppedBytes).coerceAtLeast(0L))
                "Jendela logcat (isi berkas): $first -> $last ($span; ${k.lines} baris; $kept)"
            }
        }
    }

    private fun render(i: DiagnosisInput, findings: List<Finding>): String {
        val sb = StringBuilder("=== diagnosis ===\n")
        val version = parseAppSide(i.appSide)[AppSideLabels.VERSION] ?: "?"
        sb.append("Paket log LagFix | ${i.nowStamp} | ${i.device} | app $version\n")
        sb.append("BACA BAGIAN INI DULU. Urutan berkas: diagnosis, meta, ringkasan, jurnal_diag, logcat ")
        sb.append("(mentah, sampai akhir berkas).\n")
        sb.append(windowLine(i)).append('\n')
        sb.append(verdict(findings)).append("\n\n")
        for (f in findings) sb.append("[${f.severity.tag}] ${f.title}\n  aksi: ${f.action}\n")
        evidence(i, sb)
        sb.append("\n-- Cara pakai --\n")
        sb.append("1) Baca temuan KRITIS dulu. 2) Ambil waktunya dari Bukti. 3) Cari waktu itu di bagian logcat ")
        sb.append("(format threadtime: MM-DD HH:MM:SS.mmm PID TID L TAG: pesan) dan baca ±30 dtk di sekitarnya.\n")
        return sb.toString()
    }

    private fun evidence(i: DiagnosisInput, sb: StringBuilder) {
        sb.append("\n-- Bukti --\n")
        val start = sb.length
        val w = i.whole
        if (w != null) {
            for (b in w.fatal.takeLast(EVIDENCE_BLOCKS)) {
                sb.append("FATAL/native LagFix:\n").append(b.prependIndent("  ")).append('\n')
            }
            for (b in w.anr.takeLast(EVIDENCE_BLOCKS)) {
                sb.append("ANR LagFix:\n").append(b.prependIndent("  ")).append('\n')
            }
            if (w.errors.isNotEmpty()) {
                sb.append("Error/Fatal (level E/F) menyebut LagFix: ${w.errorCount} baris, ${w.errors.size} terbaru:\n")
                for (e in w.errors) sb.append("  ").append(e).append('\n')
            }
        }
        if (i.exits.isNotEmpty()) {
            sb.append("Proses LagFix berakhir (ApplicationExitInfo, terbaru dulu):\n")
            for (e in i.exits.take(EVIDENCE_EXITS)) sb.append("  ${exitStamp(e.timeMs)} ${e.reason}\n")
        }
        if (i.fstrimLines.isNotEmpty()) {
            sb.append("Jejak fstrim sistem terakhir:\n")
            val runs = DiagnosisRules.fstrimRuns(i.fstrimLines).takeLast(EVIDENCE_FSTRIM)
            for (l in runs) sb.append("  ").append(l.take(LINE_CAP)).append('\n')
        }
        if (sb.length == start) sb.append("(tidak ada bukti otomatis; baca bagian ringkasan dan logcat)\n")
    }
}
