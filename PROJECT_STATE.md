[BRANDING_NAME: LagFix]
[TERMUX_ROOT: LagFix]

# PROJECT_STATE — snapshot kondisi TERKINI (bukan changelog/arsip; riwayat: CHANGELOG.md dan docs/archive/)

## [RESUME POINT] Batch 1.0.6
- FITUR/BUG: (1) detekt run 47: `LogcatSnapshot.captureRaw` LongMethod (66 > 60) dan typed `RawOutcome` LongParameterList (8 parameter), keduanya dari saringan `LogLineTee` Batch 1.0.3; (2) restrukturisasi PROJECT_STATE (perintah user).
- STATUS: (1) KODE DIPERBAIKI, BELUM TERBUKTI CI. `RawOutcome` kembali 6 parameter (hasil saringan pindah ke `CopyResult.filtered: TeeLines?`), `captureRaw` 66 -> 59 baris kode (cara hitung dikalibrasi: 66 = angka detekt), `LogLineTee.finish()` -> `result(): TeeLines`; `appendSystemSections` membaca `raw.log.filtered`. Sandbox: kotlinc 2.1.21 mengompilasi `LogLineTee` + tes = 0 galat/0 peringatan, 7 tes lulus; `LogcatSnapshot.kt` utuh NOT VERIFIED (Shizuku/okio). Run 47 (229 tes): ArchUnit 0, SpotBugs 0, tes lulus, build OK, lint 0 error. (2) SELESAI: resume di atas, bukti terukur dipindah ke `docs/archive/BUKTI_batch-1.0.0-1.0.5.md`. Batch 1.0.5 (pita bayangan `NeoTheme.kt`) belum teramati di perangkat.
- LANGKAH BERIKUTNYA: (a) DAILY UPDATE (ZIP `LagFix_v1.0.6.zip`); (b) CI hijau: detekt 0, typed 0, 229 tes; merah -> baca `LagFix_build_fail_log_<run>.txt`, ubah HANYA yg dilaporkan; (c) perangkat: ukur ulang frame metrics NEO pada layar yang SAMA (pembanding: GPU 12,7 ms, 90,7% frame > 16,7 ms) dan nilai tampilan bayangan; (d) keputusan user: perapihan bagian "Jejak fstrim" (derau idle maintenance/VRI) dan opsi lanjut GPU (cache bayangan statis ke tekstur; bayangan melewati batas node -> perlu padding).
- MUNDUR: kembalikan `LogcatSnapshot.kt` + `LogLineTeeTest.kt` ke Batch 1.0.5.

## Risiko terbuka
- Zip dump logcat ~38 MiB (maks teoretis 50 zip > 1,9 GB bila semua zip) dan ikut kuota FIFO 50; kirim zip segera setelah dibuat (tergusur sesudah 50 berkas baru).
- Bila buffer > 512 MiB atau dump > 120 dtk: dump terpotong lagi (baris terbaru hilang) dan ringkasan memakai shell lama (bisa kosong pada buffer penuh).
- NEO (1.0.5): jenjang bayangan sedikit lebih kasar; penghematan GPU belum diukur. GPU tema Kaca sendiri 8,6 ms > anggaran 120 Hz (sumber belum diselidiki); ekor p99 ~62 ms di kedua tema belum dijelaskan.
- Tombol widget ramping memakai penerima widget biasa; auto-ukuran teks widget belum teramati di launcher lain.
- BUG_TARGET v147 tertutup HANYA utk kondisi tak dibatasi baterai (12 jam, `present=true`); `isBackgroundRestricted=true` tak diuji.
- Baris logcat `LagFixLogFifo` (rincian hapus) belum pernah dilihat user. Hint lint `GradleDependency` compose-bom 2026.11.01 = informational, sengaja tak disentuh.

## Constraint aktif (aturan lama v137-v179 yang belum digantikan: lihat docs/archive/PROJECT_STATE_v137-v189.md)
- Batch 1.0.3: bagian ringkasan logcat yang disaring (fstrim, peristiwa app) HARUS lewat `LogLineTee` satu-pass pada dump mentah; JANGAN menambah pass `logcat -d` baru atas buffer penuh (melewati `SECTION_TIMEOUT_MS` 40 dtk + membebani perangkat); fungsi top-level `LogcatSnapshot.kt` kini 10 (ambang detekt 11).
- Batch 1.0.0: berkas log BARU WAJIB ditulis lewat `CrashLogger` (pemangkas FIFO 50 otomatis di `writeToFile`); object `CrashLogger` 10 fungsi (ambang detekt 11) -> fungsi baru di top-level `CrashLogger.kt` (kini 7); provider widget baru WAJIB masuk `WIDGET_PROVIDERS` (`LagFixWidgetProvider.kt`) agar ikut `pushUpdate` dan refresh "Sedang memproses…", dan didaftarkan di `NON_COMPOSE_FILES` (`ArchitectureTest.kt`); `widget_*_info.xml` baru dgn atribut API 31+ butuh ignore `UnusedAttribute` per-berkas di `app/lint.xml`.
- v189: setiap pembacaan proses Shizuku yang dilakukan LANGSUNG (bukan lewat `BoundedShell.run`) WAJIB dipasangi `ProcessWatchdog`; perintah `settings` WAJIB lewat `BootTrimSetting.shell` (berbatas).
- v188: pengaliran APK ke stdin `pm` WAJIB berbatas waktu (lewat `feedApk`); galat pengaliran tak boleh membuang keluaran mentah pm dan tak boleh dinilai sukses; thread baru WAJIB menangkap semua galat.
- v187: companion `PersistentTrimService` tetap 10 fungsi -> fungsi baru HARUS di luar companion; `observationKey` 5 parameter -> jangan tambah parameter (detekt LongParameterList 6); log `present`/`lateState` = DATA MENTAH (`null` literal), tanpa kalimat tafsiran.
- v184-v185: jangan menambah operasi apa pun SEBELUM `startForeground()` (v35); repost notifikasi HANYA bila baca sukses & id 42 absen; kelas `PersistentTrimService` MAKS 11 fungsi.
- v183: setiap berkas Kotlin BARU di logika inti (bukan UI) WAJIB didaftarkan di `NON_COMPOSE_FILES` & `UI_FREE_CORE_FILES` (`ArchitectureTest.kt`) pada batch yang sama.
- v180-v182: `isInstallSuccess` WAJIB menolak sukses bila pengaliran gagal; object `SilentInstaller` MAKS 11 fungsi (kini 7), `install` MAKS 2 `return`; templat string pada nilai nullable WAJIB `?: "null"`; object `UpdateChecker` MAKS 11 fungsi (kini 9), `UpdateHttp` 6; JANGAN menulis urutan garis-miring-bintang di komentar/KDoc; jaringan update HANYA lewat `UpdateHttp` (OkHttp), tubuh respons dialirkan lewat Okio, `bytes()`/`string()` dilarang.
- Batch 1.0.6: kelas `LogLineTee` (10 fungsi) dan `RawOutcome` (6 parameter) sudah di batas detekt -> JANGAN menambah fungsi/parameter; `captureRaw` 59 baris kode (batas 60) -> perluasan HARUS memindahkan logika keluar dari fungsi itu (fungsi top-level `LogcatSnapshot.kt` 10, ambang 11 -> pindahkan ke kelas, bukan fungsi baru).

## Identitas proyek
- App: LagFix (fstrim) — pemicu + penjadwal fstrim non-root (via Shizuku), setara mFSTRIM.
- Package: com.lagfix.fstrim | minSdk 26 | compile/target 37 (v157; Tahap C) | Kotlin 2.4.10 | AGP 9.5.0 (v152; Kotlin bawaan + DSL baru sejak v160) | Gradle 9.6.0 | Compose M3 | OkHttp 5.5.1 + Okio 3.18.2 (v181; v180 = 3.18.1; jaringan alur pembaruan)
- Alur: Prefs (SharedPreferences) -> Scheduler (WorkManager periodic) -> TrimWorker -> FstrimExecutor (Shizuku shell: `sm fstrim`, fallback `sm idle-maint run`)
- UI: MainActivity + MainViewModel (state bertahan rotasi)
- Widget: `LagFixWidgetProvider` (kartu: judul + status 2 baris + tombol) dan `LagFixSlimWidgetProvider` (Batch 1.0.0: ramping SEBARIS: ikon + status 1 baris + tombol "Jalankan"); keduanya `Prefs` -> status, tombol = `WIDGET_RUN_NOW` pada penerima biasa, refresh bersama lewat `LagFixWidgetProvider.pushUpdate` (dipanggil `Scheduler.notifyChanged`).
- Safety: CrashLogger -> Documents/LagFix via MediaStore (API 29+; cadangan app files dir); FIFO maks 50 berkas log (`LagFix_*.txt` + `LagFix_*.zip`) dipangkas DI DISK sesudah tiap tulis (Batch 1.0.0; sebelumnya hanya tampilan daftar)
- CI: .github/workflows/build.yml; secret KEYSTORE_BASE64/KEYSTORE_PASSWORD/KEY_ALIAS/KEY_PASSWORD; tanpa secret -> debug APK; v151: lint+detekt HANYA di android-artifact.yml (non-blocking; build.yml = tes+build); v148: + .github/workflows/android-artifact.yml (laporan non-blocking -> `laporan-untuk-claude.txt`; ArchUnit/SpotBugs/detekt typed/lint/tes), `config/spotbugs/*`, `config/detekt/detekt-typed.yml`; build.yml dipin `ubuntu-24.04`, gerbang lint+detekt tetap BLOCKING
- Keputusan: referensi Aplikasi_mFSTRIM.md (Runtime.exec + WRITE_SECURE_SETTINGS) tidak dipakai — UID aplikasi tidak berhak menjalankan `sm fstrim`; diganti Shizuku (UID shell).

## ATURAN BATCH TETAP (BERLAKU SELAMANYA; jangan dihapus/diringkas)
- ATURAN BATCH TETAP (perintah user 18 Nov 2026: "dilarang keras mengekspor file berisi docs only. Wajib ada perbaikan nyata yang diselingi debugging, jika dirasa belum sempurna!!"; BERLAKU SELAMANYA, JANGAN dihapus/diringkas saat RESUME POINT diganti): (1) DILARANG KERAS mengekspor berkas/ZIP yang hanya berisi docs (`PROJECT_STATE.md`, `CHANGELOG.md`, `README.md`, `PENDING_*`, `docs/**`); v137 & v139 (docs-only) = riwayat, TIDAK BOLEH diulang. (2) Tiap ZIP keluaran WAJIB memuat >= 1 perubahan source/tes NYATA di `app/src/**` hasil perbaikan yang DISELINGI debugging (baca bukti mentah -> temukan akar -> perbaiki -> tambah pencatatan mentah yg membuktikan/membantah di perangkat), selama dirasa belum sempurna. (3) Tak ada bukti baru -> tetap audit kode (debugging statis) & perbaiki cacat nyata yg ditemukan; JANGAN mengarang bukti. (4) GERBANG sebelum mengemas: `diff` vs ZIP basis WAJIB menunjukkan >= 1 berkas di `app/src/**`; 0 berkas -> BATAL kemas, kerjakan perbaikan nyata dulu. (5) Tetap tunduk P0 (stabilitas, zero-regression, DO-NOT-TOUCH, aturan detekt/lint): "perbaikan nyata" BUKAN izin menyentuh DO-NOT-TOUCH tanpa perintah user.

## Arsip
- `docs/archive/BUKTI_batch-1.0.0-1.0.5.md`: bukti terukur CI/perangkat/frame metrics Batch 1.0.0-1.0.5.
- `docs/archive/PROJECT_STATE_v137-v189.md`: RESUME POINT v189 + semua [KONTEKS RESUME] v137-v189 (byte-identik; sha256 isi = cef664b5175c61dc...). Label Batch: baseline baru 1.0.0 (konstitusi mikro v1.0); label vNNN lama = riwayat; Gradle `versionCode`/`versionName` TETAP dari `run_number` CI.
- `docs/archive/PROJECT_STATE_v94-v136.md`, `PROJECT_STATE_v25-v93.md`, `PROJECT_STATE_v2-v24.md`: batch lebih lama (byte-identik, semua VERIFIED/CLOSED).
