[BRANDING_NAME: LagFix]
[TERMUX_ROOT: LagFix]

# PROJECT_STATE arsip Batch 1.4.52

## [RESUME POINT] Batch 1.4.52
- FITUR/BUG: lanjutan (user: "Lanjut"), antrian lama (3): `MainActivity.kt` `ToggleRow` (label sakelar) dan `CardTitle` (judul kartu, `heading()` TalkBack tetap) kini `FitText` (satu baris, mengecil sampai muat; tanpa terbungkus/elipsis/klip, sesuai perintah 1.4.27). Keterangan (`description`, `subtitle`) TIDAK diubah (boleh 1-2 baris). Label panjang yang dulu membungkus ke 2 baris kini satu baris lebih kecil (lantai 0,6).
- BUKTI: CI run 232 (1.4.49): kompilasi lulus. Belum ada laporan CI untuk 1.4.50/1.4.51/1.4.52 (arsip 1.4.51: `docs/archive/PROJECT_STATE_batch-1.4.51.md`).
- STATUS 1.4.52: PASS (statis): 2 baris diubah, `FitText` sepaket (`com.lagfix.fstrim`, tanpa impor baru); `FitText` memakai `LocalTextStyle` + warna `Unspecified` = sama dengan `Text` sebelumnya; baris <= 120 pada baris yang diubah. NOT VERIFIED: kompilasi, detekt, lint, tes (tunggu CI); tampilan di perangkat.
- KANDIDAT JANK BERIKUTNYA (1 berkas per sesi; urut dampak): (1) `MenuSheet.kt` `FitPage`: saat skala < 1 slot `Probe` TETAP terkomposisi di samping `Body` -> JANGAN ubah algoritme tanpa kompilator/CI; cache tinggi alami basi bila isi berubah dari dalam; JANGAN mengukur satu `Measurable` dua kali dalam satu pass; (2) `GlassCard(animateSize = true)` di dalam `FitPage` = ukur ulang tiap frame; mematikannya menghilangkan animasi tinggi kartu v71 (7 berkas tema + `Design.kt`) -> tunggu keputusan user.
- ANTRIAN LAMA (ditunda; lanjut bila user minta): (1) `MainActivity.kt` dialog isi log -> sheet berhalaman via `pageSlices`; (2) penataan isi per halaman sheet; (3) sisa: teks tombol (`Button`/`TextButton`) -> `FitText`.
- LANGKAH BERIKUTNYA: (a) DAILY UPDATE (ZIP `LagFix_v1.4.52.zip`); (b) CI: tes + detekt 0 + lint (kirim laporan bila gagal); (c) perangkat: label sakelar dan judul kartu panjang satu baris pas lebar, TalkBack tetap membaca judul sebagai heading; (d) lanjut antrian lama (3) sisa/(1).
- MUNDUR: kembalikan `MainActivity.kt` ke `LagFix_v1.4.51.zip`.
- [RESUME POINT] label ToggleRow + judul CardTitle -> FitText, menunggu CI -> kirim laporan CI / lanjut tombol atau antrian lama (1)
