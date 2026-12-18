[BRANDING_NAME: LagFix]
[TERMUX_ROOT: LagFix]

# PROJECT_STATE arsip Batch 1.4.51

## [RESUME POINT] Batch 1.4.51
- FITUR/BUG: lanjutan (user: "Lanjut"), antrian lama (4): hapus kode mati pudar-tepi gulir di `TabChrome.kt`: `Modifier.lagEdgeFade` (satu lapisan `Offscreen` layar-penuh per halaman, tak punya pemanggil), `edgeFadeTopPx`, `edgeFadeBottomPx`, `EDGE_FADE`, dan 8 impor yang jadi tak terpakai (`ScrollState`, `drawWithContent`, `Offset`, `Size`, `BlendMode`, `Brush`, `CompositingStrategy`, `Dp`). Tes terkait di `TabChromeTest.kt` (3 tes `edgeFade*`) dihapus. Tak ada perubahan perilaku/tampilan: tak ada pemanggil (grep seluruh `app/src`); tab memakai `FitPage` tanpa guliran.
- BUKTI: CI run 232 (Batch 1.4.49): kompilasi lulus, 491 tes, 1 gagal (diperbaiki 1.4.50: arsip `docs/archive/PROJECT_STATE_batch-1.4.50.md`). Belum ada laporan CI untuk 1.4.50/1.4.51.
- STATUS 1.4.51: PASS (statis): grep `lagEdgeFade|edgeFade|EDGE_FADE|ScrollState|drawWithContent|BlendMode|Brush|CompositingStrategy` di `TabChrome.kt`/`app/src` = 0 sisa; `Color`, `graphicsLayer`, `dp` tetap dipakai (impor dipertahankan); jumlah tes harapan 491 - 3 = 488. NOT VERIFIED: kompilasi, detekt (UnusedImports), lint, 488 tes (tunggu CI).
- KANDIDAT JANK BERIKUTNYA (1 berkas per sesi; urut dampak): (1) `MenuSheet.kt` `FitPage`: saat skala < 1 slot `Probe` TETAP terkomposisi di samping `Body` (isi dikomposisi dua kali) -> JANGAN ubah algoritme tanpa kompilator/CI; cache tinggi alami basi bila isi berubah dari dalam (animasi kartu) dan isi menyusut tak terdeteksi tanpa `Probe`; JANGAN mengukur satu `Measurable` dua kali dalam satu pass; (2) `GlassCard(animateSize = true)` di dalam `FitPage` = ukur ulang seluruh halaman (2 slot) tiap frame animasi tinggi; mematikannya menghilangkan animasi tinggi kartu v71 (perubahan tampilan; 7 berkas tema + `Design.kt`) -> tunggu keputusan user.
- ANTRIAN LAMA (ditunda; lanjut bila user minta): (1) `MainActivity.kt` dialog isi log -> sheet berhalaman via `pageSlices`; (2) penataan isi per halaman sheet; (3) teks Button/ToggleRow lain -> `FitText`.
- LANGKAH BERIKUTNYA: (a) DAILY UPDATE (ZIP `LagFix_v1.4.51.zip`); (b) CI: 488 tes lulus + detekt 0 + lint (kirim laporan bila gagal); (c) perangkat: label panjang pas lebar tanpa elipsis/klip, titik halaman sheet mulus; (d) bila masih jank: kandidat (2) setelah user setuju.
- MUNDUR: kembalikan `TabChrome.kt` + `TabChromeTest.kt` ke `LagFix_v1.4.50.zip`.
- [RESUME POINT] kode mati pudar-tepi dihapus -> menunggu CI -> kirim laporan CI / putuskan kandidat (2) atau antrian lama (1)
