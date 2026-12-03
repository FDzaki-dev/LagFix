# Bukti terukur Batch 1.0.0-1.0.5 (arsip; referensi, bukan resume)

Dipindah dari PROJECT_STATE.md pada Batch 1.0.6 (restrukturisasi). Hanya fakta terukur/terverifikasi; ringkasan perubahan per batch ada di CHANGELOG.md.

## CI (laporan-untuk-claude; RUN_NUMBER = counter workflow laporan, BUKAN versionCode)
- Run 49 (commit 7d06f8c = Batch 1.1.0; 234 tes): ArchUnit 7 aturan 0, detekt 0, typed 0, lint 0 error (hint `GradleDependency` compose-bom 2026.11.01), tes lulus, build OK; SpotBugs 2 = `SA_FIELD_SELF_COMPUTATION` NeoBake.kt:0 + `ST_WRITE_TO_STATIC_FROM_INSTANCE_METHOD` NeoBake.kt:98 (field static `NeoBakery.totalBytes`).
- Run 42 (Batch 1.0.0, commit 664c34a): ArchUnit 7 aturan 0 pelanggaran, SpotBugs 0, detekt 0, typed 0, 222 tes lulus, kompilator 0 peringatan, assembleDebug OK; lint 4 error = 3 `UnusedAttribute` pada `widget_lagfix_slim_info.xml` (targetCellWidth/targetCellHeight/previewLayout API 31+) + `NewerVersionAvailable` mockito-core 5.25.0.
- Run 43 (Batch 1.0.1, commit 4d8c862): hijau penuh, lint 0 error (sisa hint informational `GradleDependency` compose-bom 2026.11.01).
- Run 44 (Batch 1.0.2, commit 09ac85f): hijau penuh, lint 0 error.
- Run 48 (commit 5ab759f = Batch 1.0.6; 229 tes): ArchUnit 0, SpotBugs 0, tes lulus, build OK, lint 0 error; detekt + typed 1 temuan `CyclomaticComplexMethod` `captureRaw` (15 > 14) akibat `.also { proc = it }` yang saya tambahkan di 1.0.6 (LongMethod dan LongParameterList run 47 sudah hilang); diperbaiki di Batch 1.1.0.
- Run 47 (commit 881cfa6; 229 tes): ArchUnit 0, SpotBugs 0, tes lulus, build OK, lint 0 error; detekt `LongMethod` `captureRaw` (66 > 60) + typed `LongParameterList` `RawOutcome` (8 parameter) — keduanya dari `LogLineTee` Batch 1.0.3; diperbaiki di Batch 1.0.6.

## Perangkat (Infinix X6850, SDK 36)
- Widget ramping: status terpotong "Bersih ✓ · 1/12 4:…" (Batch 1.0.1) -> utuh satu baris "Bersih ✓ · 1/12 4:49 PM" setelah Batch 1.0.2 (tangkapan layar).
- FIFO log: user melaporkan berkas log di disk sudah maks 50 (Batch 1.0.2). Baris logcat `LagFixLogFifo` belum pernah dilihat.
- BUG_TARGET v147 (notifikasi persisten dari latar): snapshot 17:07 (versionCode 165) notifikasi id=42 ada; snapshot 18:46 proses berumur 6195 dtk, notifikasi 6191 dtk; pid 9498 hidup 17:02:47 -> 05:11:11 (12 jam, dihentikan HANYA oleh `installPackageLI`), `ensureShowing ... present=true` pada 01:43, 03:03, 04:23, 05:10; `isBackgroundRestricted=false`, pengecualian optimasi baterai true, bucket EXEMPTED. `isBackgroundRestricted=true` tak diuji.
- Dump logcat: 17:07 (buffer baru) 20,2 MiB; 18:46 100,9 MiB (bagian tersaring kosong "melewati batas waktu"); 05:11 (versionCode 166, buffer penuh: main 107 + system 88 + crash 31 MiB terbaca) terpotong di 192,0 MiB (zip 20,7 MiB), bagian kosong lagi; 05:33 dan 05:36 (versionCode 167, Batch 1.0.4, pagar 512 MiB) utuh 301,9 / 304,8 MiB, zip 38,3 / 38,7 MiB, `exit=0`, `terpotong=false`, bagian "Jejak fstrim" dan "Logcat terkait LagFix" terisi dan diawali `[disaring dari dump mentah yang sama]`. Perkiraan: dump 192 MiB selesai <= ~30 dtk (selisih 05:11:22 -> 05:13:11 = 109 dtk dikurangi 2 x 40 dtk timeout).
- "Jejak fstrim" berderau: 73 dari 80 baris = `vold: idle maintenance started/completed` + `ActivityManager: Idle maintenance over` tiap menit, 10 baris = `viewroot_draw_event VRI[fstrim]` (jendela app sendiri, lolos `PATTERN_FSTRIM_EXCLUDE` "lagfix"); jejak fstrim sungguhan terdorong keluar jendela 80 baris. Zip tetap lengkap.

## Frame metrics (120 Hz, anggaran 8.333 us; satu sampel per tema, layar tak tercatat, tanpa pengulangan; versionCode 167)
| | NEO (05:33) | GLASS (05:37) |
|---|---|---|
| frame | 560 | 532 |
| total p50 / p90 / p95 / p99 / maks (ms) | 19,7 / 25,2 / 32,0 / 64,7 / 373 | 15,3 / 19,7 / 22,5 / 62,0 / 233 |
| rata-rata total (ms) | 22,3 | 17,2 |
| rata-rata GPU / draw / cmd / swap / anim (ms) | 12,7 / 3,5 / 2,7 / 1,0 / 0,9 | 8,6 / 2,4 / 2,6 / 0,6 / 1,4 |
| frame > 8,3 ms (1x) | 558 (99,6%) | 532 (100%) |
| frame > 16,7 ms (60 Hz) | 508 (90,7%) | 98 (18,4%) |
Selisih NEO-Kaca ~4,1 ms GPU/frame; kedua tema melewati anggaran 120 Hz; ekor p99 ~62-65 ms sama di keduanya (bukan beda tema). Batch 1.0.5 mengurangi pita bayangan NEO (kartu 8+5 -> 5+3, kontrol 6+4 -> 4+3, knob 5+3 -> 3+2; relief cekung 10 -> 6 goresan, alpha 0,075 -> 0,12); hasil ukur ulang belum ada.

## Run 50 (Batch 1.2.0) dan frame metrics Forest (perangkat 3 Des 2026)
- Run 50: 252 tes lulus; detekt, typed, lint, ArchUnit bersih; SpotBugs 1 temuan tersisa `SA_FIELD_SELF_COMPUTATION` di `NeoBake.kt` (tanpa nomor baris; tak dapat dilokalisasi dari sumber). `ST_WRITE_TO_STATIC_FROM_INSTANCE_METHOD` hilang.
- `diag_frame_metrics` tema FOREST (layar 120 Hz): total p50 18 ms, GPU rata-rata 10,1 ms (NEO 12,7 ms, Kaca 8,6 ms pada pengukuran Batch 1.0.4).
- Laporan pengguna atas Forest 1.2.0: tekstur terlihat seperti kaca, bukan Neumorphism realistis; nama log terbungkus 2 baris dan huruf pertama baris terpotong ("_agFix", ")ocuments") di kartu Info & diagnostik; terlalu banyak jenis berkas log. Ditangani Batch 1.3.0.
