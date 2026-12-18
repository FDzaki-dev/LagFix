[BRANDING_NAME: LagFix]
[TERMUX_ROOT: LagFix]

# PROJECT_STATE arsip Batch 1.4.49

## [RESUME POINT] Batch 1.4.49
- FITUR/BUG: lanjutan anti-jank (user: "Lanjut"), kandidat (2). `FitText` (`MenuSheet.kt`) dulu mengecil 8% per rekomposisi lewat `onTextLayout` (sampai ~6 putaran ukur-ulang per teks yang melebar, di semua label navbar/baris menu/tombol). Kini `onTextLayout` memanggil `fitTextScale(skala, lebarTersedia, lebarButuh)` (fungsi murni baru): skala dihitung SEKALI dari `layoutInput.constraints.maxWidth` dan `multiParagraph.maxIntrinsicWidth`, ditambah sisa 2% (`FIT_TEXT_MARGIN`); selalu mengecil, lantai `FIT_TEXT_MIN` 0,6; ukuran tak valid -> `nextFitScale` (langkah lama). Teks yang melebar kini pas lebar (bukan lebih kecil hingga 8%) -> bisa terlihat sedikit lebih besar dari 1.4.48.
- BUKTI: kompilasi 1.4.47 gagal CI run 230 (impor), diperbaiki 1.4.48 (arsip: `docs/archive/PROJECT_STATE_batch-1.4.48.md`). Belum ada laporan CI untuk 1.4.48/1.4.49.
- STATUS 1.4.49: PASS (statis): baris <= 120; 3 tes baru `fitTextScale_*` di `FitScaleTest.kt` (nilai dihitung tangan: 0,49 dan 0,588); tak ada impor baru (`Constraints` tak diimpor ulang: hanya anggota `.maxWidth`). NOT VERIFIED: kompilasi (API `TextLayoutResult.layoutInput`/`multiParagraph.maxIntrinsicWidth` dipakai tanpa kompilator; sandbox tanpa `kotlinc`/Google Maven), detekt, lint, 491 tes; jank/tampilan di perangkat.
- KANDIDAT JANK BERIKUTNYA (1 berkas per sesi; urut dampak): (1) `MenuSheet.kt` `FitPage`: saat skala < 1 slot `Probe` TETAP terkomposisi di samping `Body` (isi dikomposisi dua kali) -> JANGAN ubah algoritme tanpa kompilator/CI; cache tinggi alami basi bila isi berubah dari dalam (animasi kartu) dan tak ada cara mendeteksi isi menyusut tanpa `Probe`; JANGAN mengukur satu `Measurable` dua kali dalam satu pass; (2) `GlassCard(animateSize = true)` di dalam `FitPage` = ukur ulang seluruh halaman (2 slot) tiap frame animasi tinggi.
- ANTRIAN LAMA (ditunda; lanjut bila user minta): (1) `MainActivity.kt` dialog isi log -> sheet berhalaman via `pageSlices`; (2) penataan isi per halaman sheet; (3) teks Button/ToggleRow lain -> `FitText`; (4) hapus `lagEdgeFade` + tesnya.
- LANGKAH BERIKUTNYA: (a) DAILY UPDATE (ZIP `LagFix_v1.4.49.zip`); (b) CI: kompilasi + detekt 0 + tes (kirim laporan bila gagal); (c) perangkat: label navbar/baris menu panjang tampil pas lebar tanpa elipsis/klip dan tanpa kedip mengecil bertahap; font besar + layar sempit; (d) bila masih jank: kandidat (2).
- MUNDUR: kembalikan `MenuSheet.kt` + `FitScaleTest.kt` ke `LagFix_v1.4.48.zip`.
- [RESUME POINT] anti-jank FitText -> `fitTextScale` sekali-hitung, menunggu CI -> kirim laporan CI / lanjut kandidat (2) bila hijau
