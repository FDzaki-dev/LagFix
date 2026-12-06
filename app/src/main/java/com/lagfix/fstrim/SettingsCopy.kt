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
