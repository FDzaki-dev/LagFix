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

/** Ringkasan baris Riwayat: [count] = jumlah baris riwayat tersimpan (maks 30, `Prefs`). Murni. */
internal fun historySummary(count: Int): String = if (count <= 0) "Belum ada" else "$count proses tercatat"

/**
 * Lipatan "Atur jarak sendiri" di kartu Jadwal terbuka dari awal bila jarak aktif BUKAN salah satu pilihan cepat
 * ([presetMinutes]) atau mode sangat sering menyala; selain itu tertutup. Murni.
 */
internal fun showAdvancedSchedule(intervalMinutes: Long, radical: Boolean, presetMinutes: List<Long>): Boolean =
    radical || intervalMinutes !in presetMinutes
