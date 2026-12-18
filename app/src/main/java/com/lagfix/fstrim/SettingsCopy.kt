package com.lagfix.fstrim

// Batch 1.4.15 (lanjutan refactor UI berbahasa awam, kini tab Pengaturan): teks yang bergantung pada keadaan dan
// dulu dirangkai langsung di `SettingsTab` dipindah ke fungsi murni agar bisa diuji tanpa Android/Compose.
// Tak ada state/Prefs/callback di sini: pemanggil tetap memegang semuanya, file ini hanya mengembalikan String.

/**
 * Baris status kartu "Rapikan saat HP dinyalakan".
 * [shizukuReady] false menang atas [reading] (nilai sistem hanya bisa dibaca lewat Shizuku); [reading] null = masih
 * membaca. Nilai selain bawaan/1 ms ditampilkan apa adanya lewat [describeBootTrim] (data mentah tak diubah).
 */
internal fun bootTrimStatusLine(shizukuReady: Boolean, reading: BootTrimReading?): String {
    val state = when {
        !shizukuReady -> "belum bisa dibaca karena Shizuku belum siap."
        reading == null -> "membaca…"
        reading == BootTrimReading.Unset -> "bawaan Android (belum diubah)."
        reading == BootTrimReading.Value(BootTrimSetting.EVERY_REBOOT_MS) ->
            "diatur agar dirapikan tiap HP dinyalakan (1 ms)."
        else -> "${describeBootTrim(reading)}."
    }
    return "Status saat ini: $state"
}

/** Label tombol aksi utama kartu boot: nilai sistem sudah terisi = menimpa, selain itu = mengaktifkan. */
internal fun bootTrimActionLabel(reading: BootTrimReading?): String =
    if (reading is BootTrimReading.Value) "Ganti ke tiap HP dinyalakan" else "Aktifkan saat HP dinyalakan"

/** Teks bantu kolom interval kustom saat isiannya di bawah batas [minInterval] menit; [radical] = batas 1 menit. */
internal fun intervalMinHint(minInterval: Long, radical: Boolean): String =
    if (radical) "Minimal $minInterval menit." else "Minimal $minInterval menit (batas sistem Android)."

// Batch 1.4.17 (permintaan user: kartu bertumpuk yang bergulir ke bawah terlalu ramai bagi user awam): kartu Pengaturan
// 5 -> 2 dan Utama 3 -> 2. Bagian yang jarang dipakai jadi baris lipat berringkasan satu baris; keputusan "mana yang
// terbuka" dan teks ringkasannya ada di sini (murni, diuji) supaya `MainActivity.kt` hanya menggambar.

/** Baris lipat kartu "Pengaturan lain". Hanya satu terbuka sekaligus ([toggleSection]); urutan = urutan tampil. */
internal enum class SettingsSection { KEEP_ALIVE, THEME, BOOT_TRIM, INFO }

/** Ketuk [tapped]: yang sedang terbuka menutup, selain itu [tapped] terbuka dan bagian lain menutup. Murni. */
internal fun toggleSection(open: SettingsSection?, tapped: SettingsSection): SettingsSection? =
    if (open == tapped) null else tapped

/** Ringkasan satu baris di bawah judul baris lipat; [needsAttention] = tampil berwarna peringatan (amber). */
internal data class SectionSummary(val text: String, val needsAttention: Boolean = false)

/**
 * Ringkasan "Jaga jadwal tetap jalan" supaya hal yang perlu tindakan terlihat TANPA membuka barisnya. Urutan = tingkat
 * kepentingan: dibatasi Android > baterai belum diizinkan > penjaga menyala > baterai sudah bebas. Murni.
 */
internal fun keepAliveSummary(
    batteryUnrestricted: Boolean,
    backgroundRestricted: Boolean,
    guardOn: Boolean
): SectionSummary = when {
    backgroundRestricted -> SectionSummary("Dibatasi Android", needsAttention = true)
    !batteryUnrestricted -> SectionSummary("Perlu izin baterai", needsAttention = true)
    guardOn -> SectionSummary("Penjaga aktif")
    else -> SectionSummary("Baterai sudah bebas")
}

/** Ringkasan baris "Rapikan saat HP dinyalakan"; urutan penentuan sama dgn [bootTrimStatusLine]. Murni. */
internal fun bootTrimSummary(shizukuReady: Boolean, reading: BootTrimReading?): String = when {
    !shizukuReady -> "Perlu Shizuku"
    reading == null -> "Membaca…"
    reading == BootTrimReading.Unset -> "Bawaan Android"
    reading == BootTrimReading.Value(BootTrimSetting.EVERY_REBOOT_MS) -> "Aktif"
    reading is BootTrimReading.Unreadable -> "Tidak terbaca"
    else -> "Nilai lain"
}

/** Batas retensi Riwayat (proses terbaru yang disimpan). HARUS sama dgn `LOG_MAX_LINES` di `Prefs.kt` (dijaga tes). */
internal const val HISTORY_RETENTION_MAX = 30

/**
 * Ringkasan tile Riwayat: jumlah proses tersimpan + batas retensi ([HISTORY_RETENTION_MAX]; yang terlama otomatis
 * diganti) supaya user tahu seberapa jauh riwayat tersimpan. [count] negatif dianggap kosong. Murni, <= 22 karakter.
 */
internal fun historySummary(count: Int): String {
    val head = if (count <= 0) "Belum ada" else "$count proses"
    return "$head \u00B7 maks $HISTORY_RETENTION_MAX"
}

/**
 * Lipatan "Atur jarak sendiri" di kartu Jadwal terbuka dari awal bila jarak aktif BUKAN salah satu pilihan cepat
 * ([presetMinutes]) atau mode sangat sering menyala; selain itu tertutup. Murni.
 */
internal fun showAdvancedSchedule(intervalMinutes: Long, radical: Boolean, presetMinutes: List<Long>): Boolean =
    radical || intervalMinutes !in presetMinutes

// Batch 1.4.19 (lanjutan penilaian rekaman 1.4.18, kandidat (d)): teks yang di rekaman membungkus banyak baris,
// bersinggungan dgn ornamen kanan-atas kartu, atau terlalu teknis bagi user awam. Teks di sini DIPERPENDEK tanpa
// membuang pengungkapan penting (notifikasi tetap + tak tampil di Recents tetap disebut).

/** Batas karakter subjudul kartu: satu baris dan berakhir sebelum ornamen kanan-atas (~104 dp) pada kartu ~330 dp. */
internal const val CARD_SUBTITLE_MAX_CHARS = 30
internal const val SCHEDULE_SUBTITLE = "Rapikan penyimpanan otomatis"
internal const val UPDATE_SUBTITLE = "Versi baru dari GitHub"

/** Baris status baterai (bagian terbuka Jaga jadwal tetap jalan) dan label pil panduan; dijaga <= 26 karakter. */
/**
 * Label tombol utama beranda. Batch 1.4.20 (rekaman 1.4.19): "Rapikan penyimpanan sekarang" membungkus 2 baris dan
 * rata kiri di tombol lebar; kini satu baris (headline di atasnya sudah menyebut penyimpanan) dan rata tengah.
 */
internal const val RUN_NOW_LABEL = "Rapikan sekarang"
internal const val RUNNING_LABEL = "Merapikan\u2026"
internal const val BATTERY_FREE_LABEL = "Baterai: tidak dibatasi"
internal const val GUIDE_FOLD_LABEL = "Tips agar tidak dimatikan"

/** Penjelasan sakelar Jaga LagFix tetap hidup (dulu 7 baris di kolom sempit). Wajib menyebut dua efek sampingnya. */
internal const val KEEP_ALIVE_DESCRIPTION =
    "Untuk HP yang sering mematikan aplikasi. Saat aktif: notifikasi tetap muncul " +
        "(tak bisa disembunyikan) dan LagFix ikut tersembunyi dari Recents (atur di bawah)."

/**
 * Sakelar \"exclude from recent apps\" khusus user (Batch 1.4.21). Wajib menyebut efek sampingnya: layar ditutup saat
 * ditinggalkan (task dihapus; tab terakhir dipulihkan), bukan sekadar kartu hilang dari Recents.
 */
// Batch 1.4.22 (lanjutan refactor UI awam, kandidat (d) 1.4.14/1.4.20): sisa istilah teknis di dialog, Tentang,
// label pemicu Riwayat, dan baris panduan baterai. Tak ada perubahan perilaku; nama aplikasi ("LagFix (fstrim)") tetap.

/** Isi dialog konfirmasi tombol utama: tanpa kata fstrim; tetap menyebut TRIM sekali, "tanpa root" dan Shizuku. */
internal const val RUN_CONFIRM_BODY =
    "LagFix merapikan penyimpanan HP (TRIM) supaya tetap lancar. Tanpa root, lewat aplikasi pendamping Shizuku."

/** Kalimat pertama dialog Tentang. */
internal const val ABOUT_SUMMARY =
    "Merapikan penyimpanan HP (TRIM) secara manual atau terjadwal, tanpa root, lewat Shizuku."

/** Label pemicu di Riwayat ("Dipicu oleh: ..."): satu baris, tanpa kata interval. */
internal const val TRIGGER_MANUAL_LABEL = "Manual (dijalankan sendiri)"
internal const val TRIGGER_AUTO_LABEL = "Otomatis (sesuai jadwal)"

/** Baris tautan ke setelan Autostart/baterai bawaan merek HP (dulu 44 karakter, rawan membungkus). */
internal const val AUTOSTART_ROW_LABEL = "Buka setelan Autostart & baterai HP"

/**
 * Catatan di bawah sakelar Recents bila pemutus sudah terbuka (Batch 1.4.23): user perlu tahu bahwa HP ini mematikan
 * LagFix tak lama sesudah layarnya ditutup, sehingga penutupan otomatis dimatikan pengaman; kartu tetap tersembunyi.
 */
internal const val RECENTS_BREAKER_NOTE =
    "HP ini sempat mematikan LagFix sesudah layarnya ditutup, jadi penutupan layar otomatis dimatikan. " +
        "Kartu tetap tersembunyi dari Recents."

internal const val RECENTS_TOGGLE_LABEL = "Sembunyikan dari Recents"
internal const val RECENTS_TOGGLE_DESCRIPTION =
    "Kartu LagFix tak muncul di daftar aplikasi terbaru (Recents). Saat aktif, layar LagFix ditutup " +
        "begitu kamu meninggalkannya; tab terakhir dipulihkan."

private val HISTORY_DURATION = Regex("""^(\d+)ms\b""")
private val HISTORY_EXIT_OK = Regex("""\bexit=0(?!\d)""")
private val HISTORY_SPACES = Regex("""\s+""")
private const val HISTORY_EMPTY_BUNDLE = "PersistableBundle[{}]"
private const val HISTORY_MS_PER_SECOND = 1000L
private const val HISTORY_MS_PER_TENTH = 100L

/**
 * Baris detail teknis di Riwayat (`ParsedLog.rest`, mis. "630ms exit=0 PersistableBundle[{}]") dibuat terbaca awam:
 * durasi jadi "630 ms" / "1,2 dtk"; kode keluar 0 dan bundel kosong dibuang (tak berarti apa-apa bagi user); selain itu
 * (kode keluar bukan 0, pesan galat, baris "dilewati") dipertahankan apa adanya karena itulah petunjuk kegagalan.
 * Murni; tak pernah mengembalikan teks kosong untuk masukan tak kosong.
 */
internal fun historyDetail(rest: String): String {
    val dur = HISTORY_DURATION.find(rest)
    val ms = dur?.groupValues?.get(1)?.toLongOrNull()
    val tail = (if (dur != null) rest.substring(dur.range.last + 1) else rest)
        .replace(HISTORY_EXIT_OK, " ")
        .replace(HISTORY_EMPTY_BUNDLE, " ")
        .replace(HISTORY_SPACES, " ")
        .trim()
    val time = ms?.let {
        val seconds = it / HISTORY_MS_PER_SECOND
        val tenths = it % HISTORY_MS_PER_SECOND / HISTORY_MS_PER_TENTH
        if (it < HISTORY_MS_PER_SECOND) "$it ms" else "$seconds,$tenths dtk"
    }
    return listOfNotNull(time, tail.ifEmpty { null }).joinToString(" \u00B7 ").ifEmpty { rest.trim() }
}
