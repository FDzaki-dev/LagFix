package com.lagfix.fstrim

import android.content.Context
import androidx.core.content.edit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class TrimResult(val ok: Boolean, val message: String, val durationMs: Long)

// v10 (tab Pengaturan + tema): pilihan tema manual, disimpan sbg String biar aman kalau urutan
// enum berubah nanti. Default SYSTEM = perilaku lama (ikut sistem), non-breaking utk user existing.
enum class ThemeMode { SYSTEM, LIGHT, DARK }

// v92 (detekt MagicNumber): angka bernama; nilai identik dgn literal sebelumnya.
private const val LEGACY_INTERVAL_DEFAULT_HOURS = 24L
private const val LEGACY_HOURS_TO_MINUTES = 60L
private const val LOG_MESSAGE_MAX_CHARS = 120
private const val LOG_MAX_LINES = 30

// Batch 1.4.10: kunci hasil paket log terakhir (lihat `Prefs.lastPackage`).
private const val KEY_PKG_NAME = "pkgName"
private const val KEY_PKG_URI = "pkgUri"
private const val KEY_PKG_VERDICT = "pkgVerdict"
private const val KEY_PKG_DIAGNOSIS = "pkgDiagnosis"

// Batch 1.4.13: kunci tab terakhir yang diakses (lihat `Prefs.lastTab`).
private const val KEY_LAST_TAB = "lastTab"

// Batch 1.4.76: kunci nonce tombol widget (lihat `Prefs.widgetNonce`).
private const val KEY_WIDGET_NONCE = "widgetNonce"

// v163: `record()` = baca-ubah-tulis kunci `log`; worker & ViewModel bisa memanggilnya bersamaan (thread IO berbeda)
// -> satu baris riwayat bisa hilang. Kunci lebar-proses (instance `Prefs` dibuat per pemanggil; prefs-nya tunggal).
private val recordLock = Any()

class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("lagfix", Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = runCatching {
            ThemeMode.valueOf(sp.getString("themeMode", null) ?: ThemeMode.SYSTEM.name) // v149: tanpa `!!`
        }.getOrDefault(ThemeMode.SYSTEM)
        set(v) { sp.edit { putString("themeMode", v.name) } }

    var enabled: Boolean
        get() = sp.getBoolean("enabled", false)
        set(v) { sp.edit { putBoolean("enabled", v) } }

    // v44: interval kini dalam MENIT (mendukung nilai kustom dari user). Kunci lama "interval"
    // (jam, dipakai v1-v43) TETAP dibaca sbg fallback -> user existing tak kehilangan pilihannya,
    // 0 migrasi data. Nilai baru cuma ditulis ke kunci "intervalMin".
    var intervalMinutes: Long
        get() = sp.getLong(
            "intervalMin",
            sp.getLong("interval", LEGACY_INTERVAL_DEFAULT_HOURS) * LEGACY_HOURS_TO_MINUTES
        )
        set(v) { sp.edit { putLong("intervalMin", v) } }

    // v118 (permintaan user): mode interval radikal (< 15 menit). Toggle bebas on/off kapan saja, tanpa
    // batasan. Default false = perilaku lama (interval minimal 15 menit, periodik WorkManager).
    var radicalInterval: Boolean
        get() = sp.getBoolean("radicalInterval", false)
        set(v) { sp.edit { putBoolean("radicalInterval", v) } }

    // v120: waktu (ms) jadwal terakhir diterapkan (Scheduler.apply) = acuan keterlambatan run Otomatis
    // pertama setelahnya. 0 = belum pernah (user lama) -> tak ada penanda utk run pertama itu.
    var scheduleAnchorMs: Long
        get() = sp.getLong("anchor", 0L)
        set(v) { sp.edit { putLong("anchor", v) } }

    // v27 (fitur opsional, pilihan eksplisit user — lihat SettingsTab): toggle foreground service
    // "keep-alive" (PersistentTrimService). Default false, non-breaking utk user existing yg belum
    // pernah lihat/pilih opsi ini.
    var persistentServiceEnabled: Boolean
        get() = sp.getBoolean("persistentService", false)
        set(v) { sp.edit { putBoolean("persistentService", v) } }

    // Batch 1.4.21 (perintah user: sakelar on-off "exclude from recent apps" khusus user): pilihan eksplisit user atas
    // penyembunyian dari Recents. Belum pernah diatur = ikut sakelar layanan persisten (perilaku sejak v133, user lama
    // tak berubah); sesudah diatur = nilai pilihan user, terpisah dari sakelar persisten. Keputusan: lihat
    // effectiveExcludeFromRecents.
    var excludeFromRecents: Boolean
        get() = effectiveExcludeFromRecents(
            if (sp.contains("excludeFromRecents")) sp.getBoolean("excludeFromRecents", false) else null,
            persistentServiceEnabled
        )
        set(v) { sp.edit { putBoolean("excludeFromRecents", v) } }

    // Batch 1.4.10 (laporan user: "Bagikan paket" membuat app keluar, "Salin temuan" ikut hangus dan logcat harus
    // dikumpulkan ulang): hasil paket log terakhir disimpan di disk, karena `remember` biasa ikut hilang saat
    // `LeaveGuard` menghapus task / Activity dibuat ulang. Hanya bidang yg dipakai tombol (nama, URI, verdict,
    // diagnosis) yg disimpan; bidang lain netral. Mengisi paket tanpa `rawName` (gagal) = menghapus.
    var lastPackage: SnapshotSummary?
        get() = sp.getString(KEY_PKG_NAME, null)?.let { name ->
            SnapshotSummary(
                shizukuReady = true,
                fstrimLines = 0,
                appLines = 0,
                exitRecords = 0,
                rawName = name,
                verdict = sp.getString(KEY_PKG_VERDICT, "").orEmpty(),
                diagnosis = sp.getString(KEY_PKG_DIAGNOSIS, "").orEmpty(),
                shareUri = sp.getString(KEY_PKG_URI, null)
            )
        }
        set(v) {
            val name = v?.rawName
            sp.edit {
                if (v == null || name == null) {
                    remove(KEY_PKG_NAME)
                    remove(KEY_PKG_URI)
                    remove(KEY_PKG_VERDICT)
                    remove(KEY_PKG_DIAGNOSIS)
                } else {
                    putString(KEY_PKG_NAME, name)
                    putString(KEY_PKG_URI, v.shareUri)
                    putString(KEY_PKG_VERDICT, v.verdict)
                    putString(KEY_PKG_DIAGNOSIS, v.diagnosis)
                }
            }
        }

    // Batch 1.4.13 (permintaan user: pulihkan tab terakhir yang diakses): indeks halaman pager yang terakhir diam
    // (0 Utama, 1 Pengaturan, 2 Pembaruan). `rememberPagerState` hanya mengingat halaman selama task hidup, sedangkan
    // `LeaveGuard` menghapus task saat user pergi -> buka-ulang selalu di tab Utama. Disimpan mentah: pembaca
    // (`restoredTab`, TabChrome.kt) yang menjepit ke rentang sah, jadi `Prefs` tak perlu tahu jumlah tab.
    var lastTab: Int
        get() = sp.getInt(KEY_LAST_TAB, 0)
        set(v) { sp.edit { putInt(KEY_LAST_TAB, v) } }

    // Batch 1.4.76 (audit statis #1): nonce acak (UUID v4) milik app ini; dibuat sekali lalu disimpan, tak pernah
    // dikirim keluar selain di PendingIntent tombol widget. Pemanggil bersamaan memakai kunci yang sama dgn `record()`.
    val widgetNonce: String
        get() = synchronized(recordLock) {
            sp.getString(KEY_WIDGET_NONCE, null) ?: UUID.randomUUID().toString().also { fresh ->
                sp.edit { putString(KEY_WIDGET_NONCE, fresh) }
            }
        }

    val lastRunMs: Long get() = sp.getLong("lastRun", 0L)
    val lastOk: Boolean get() = sp.getBoolean("lastOk", false)

    val log: List<String>
        get() = sp.getString("log", "").orEmpty().split("\n").filter { it.isNotBlank() } // v149: orEmpty()

    // v38 (permintaan user: tampilkan run ini dipicu oleh apa — Manual/Otomatis): parameter
    // `trigger` WAJIB diisi eksplisit di semua call site (sengaja tanpa default value, biar tak
    // ada yang kelewat diam-diam — compiler yang memaksa). Perubahan format baris log CUMA satu:
    // token "[trigger]" disisipkan di antara status & durasi; stamp/status/durasi/pesan sisanya
    // identik persis. Baris LAMA (tanpa token) tetap terbaca di sisi UI (regex backward-compat,
    // 0 migrasi data).
    fun record(r: TrimResult, trigger: String) {
        synchronized(recordLock) { recordLocked(r, trigger) }
    }

    private fun recordLocked(r: TrimResult, trigger: String) {
        val now = System.currentTimeMillis()
        val stamp = SimpleDateFormat("dd/MM HH:mm", Locale.US).format(Date(now))
        val status = if (r.ok) "OK" else "FAIL"
        val msg = r.message.replace('\n', ' ').take(LOG_MESSAGE_MAX_CHARS)
        // v120: run Otomatis yg datang lebih lambat dari interval (mis. ditunda Doze) diberi token akhir
        // " telat=<N>m" (angka mentah, bukan kalimat). Manual tak punya jadwal -> tanpa token.
        val isAuto = trigger == TriggerSource.AUTO
        val ref = maxOf(sp.getLong("lastAuto", 0L), scheduleAnchorMs)
        val late = if (isAuto) lateMinutes(now, ref, intervalMinutes) else 0L
        val lateTag = if (late > 0L) " telat=${late}m" else ""
        val lines = (listOf("$stamp $status [$trigger] ${r.durationMs}ms $msg$lateTag") + log).take(LOG_MAX_LINES)
        sp.edit {
            putLong("lastRun", now)
            putBoolean("lastOk", r.ok)
            putString("log", lines.joinToString("\n"))
            if (isAuto) putLong("lastAuto", now)
        }
    }
}

/** v38: nilai `trigger` yang sah untuk [Prefs.record] — satu sumber kebenaran, bukan string liar. */
object TriggerSource {
    const val MANUAL = "Manual"     // user sendiri: tombol di app, widget, atau QS tile
    const val AUTO = "Otomatis"     // jadwal periodik WorkManager (interval)
}

