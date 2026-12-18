[BRANDING_NAME: LagFix]
[TERMUX_ROOT: LagFix]

# PROJECT_STATE arsip Batch 1.4.48

## [RESUME POINT] Batch 1.4.48
- FITUR/BUG: perbaikan galat kompilasi CI run 230 (Batch 1.4.47) -> `MenuSheet.kt` baris 331-332 `Unresolved reference 'constrainWidth'/'constrainHeight'`. Akar masalah: dua fungsi ekstensi `Constraints` itu ada di paket `androidx.compose.ui.unit` tetapi tidak diimpor. Perbaikan: tambah `import androidx.compose.ui.unit.constrainHeight` dan `import androidx.compose.ui.unit.constrainWidth` (setelah impor `Constraints`). Logika/tampilan `PageDot` 1.4.47 tidak diubah.
- BUKTI: `LagFix_build_fail_log_230.txt` (Gradle `:app:compileDebugKotlin` FAILED, hanya 2 galat itu, tak ada galat lain di log). RESUME POINT 1.4.47 lengkap: `docs/archive/PROJECT_STATE_batch-1.4.47.md`.
- STATUS 1.4.48: PASS (statis): 2 impor ditambah berurutan leksikografis, baris <= 120, tak ada duplikat impor; dua nama itu tak dipakai di berkas lain. NOT VERIFIED: kompilasi, detekt, lint, 488 tes (tunggu CI; sandbox tanpa `kotlinc`); jank di perangkat (tak diukur).
- KANDIDAT JANK BERIKUTNYA (1 berkas per sesi; urut dampak): (1) `MenuSheet.kt` `FitPage`: saat skala < 1 slot `Probe` TETAP terkomposisi di samping `Body` (isi dikomposisi dua kali) -> JANGAN ubah algoritme tanpa kompilator/CI; usul: cache tinggi alami per (lebar, tinggi) agar `Probe` dibuang saat stabil; JANGAN mengukur satu `Measurable` dua kali dalam satu pass; (2) `FitText` mengatur ulang skala ke 1 tiap `text` berubah lalu mengecil bertahap lewat `onTextLayout`; (3) `GlassCard(animateSize = true)` di dalam `FitPage` = ukur ulang seluruh halaman (2 slot) tiap frame animasi tinggi.
- ANTRIAN LAMA (ditunda; lanjut bila user minta): (1) `MainActivity.kt` dialog isi log -> sheet berhalaman via `pageSlices`; (2) penataan isi per halaman sheet; (3) teks Button/ToggleRow lain -> `FitText`; (4) hapus `lagEdgeFade` + tesnya.
- LANGKAH BERIKUTNYA: (a) DAILY UPDATE (ZIP `LagFix_v1.4.48.zip`); (b) CI: kompilasi + detekt 0 + 488 tes (kirim laporan bila gagal); (c) perangkat: geser halaman sheet (Info/diagnostik, Riwayat) = penanda "n / N" dan titik halaman berganti mulus, titik aktif memanjang jadi pil, ketuk titik pindah halaman, TalkBack "Halaman n dari N"; (d) bila masih jank: kandidat (1).
- MUNDUR: kembalikan `MenuSheet.kt` ke `LagFix_v1.4.46.zip` (1.4.47 tidak pernah lolos kompilasi).
- [RESUME POINT] anti-jank sheet -> impor 1.4.47 diperbaiki, menunggu CI -> kirim laporan CI 1.4.48 / lanjut kandidat (1) bila hijau
