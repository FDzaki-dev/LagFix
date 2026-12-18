# LagFix (fstrim)
Utilitas Android non-root untuk memicu dan menjadwalkan `fstrim` (TRIM pada UFS/eMMC) dengan interval kustom.

## Tema (Batch 1.2.0, relief Neumorphism Forest sejak 1.3.0, Desert Titanium sejak 1.3.5, Abyssal Teal sejak 1.4.2, Ember Basalt sejak 1.4.3, Phosphor CRT sejak 1.4.37 (bertahap), ornamen kartu berelief timbul sejak 1.4.5, diperkuat dan mencakup Neumorphism + Glassmorphism sejak 1.4.6)
Pengaturan > Tampilan: Glassmorphism (default), Neumorphism, **Desert Titanium** (pelat titanium pasir beraksen es; ornamen statis bukit pasir berpita riak, kontur, skala ukur, dan baut), **Abyssal Teal** (pelat navy-teal beraksen biolumin teal dan coral lembut; ornamen statis berkas cahaya, cincin kaustik, gelembung, dan sonar), **Ember Basalt** (pelat basalt cokelat-arang beraksen bara jingga dan slate-biru; ornamen statis rekahan magma, percikan bara, dan retak yang merambat dari sudut kartu), **Phosphor CRT** (pelat hijau-arang berelief 3D beraksen fosfor dan amber, judul mono ala layar CRT; fase 1-2: token, relief, latar, bingkai kartu, panel tabung cekung dengan vinyet dan scanline), dan **Midnight Forest** (zamrud + ultramarine; kartu, tombol, chip, dan switch berelief timbul/cekung seperti Neumorphism dengan tinta hijau-hitam; ornamen statis daun pakis, rasi bintang, dan hutan cemara di latar). Pilihan tersimpan di prefs `lagfix_theme`.

## Widget (Batch 1.0.0)
Dua widget layar utama: kartu biasa (judul, status 2 baris, tombol) dan **LagFix (fstrim) · Ramping** (satu baris: ikon, status terakhir, tombol "Rapikan" (sebelum 1.4.16: "Jalankan"); 1x4 sel). Keduanya memicu jalur yang sama dan disegarkan bersama setelah trim selesai.

## Batas berkas log (Batch 1.0.0)
Berkas `LagFix_*.txt` (termasuk paket log) dan `LagFix_*.zip` (paket lama <= 1.3.1) di `Documents/LagFix` (serta cadangan di folder files aplikasi) dipangkas FIFO: maksimal 50 berkas terbaru, dihapus sesudah tiap penulisan log. Sebelumnya batas 50 hanya memotong daftar di aplikasi.

## Cara kerja
Menjalankan `sm fstrim` (fallback `sm idle-maint run`) sebagai shell UID lewat **Shizuku**. Penjadwalan: WorkManager (preset 6 jam – 7 hari atau interval kustom isi sendiri mulai 15 menit; toggle opsional "Mode sangat sering" (dulu "Interval radikal") membuka interval kustom mulai 1 menit lewat rantai WorkManager sekali-jalan, tanpa jaminan waktu tepat saat Doze).

## Paksa trim saat reboot (v83; kartu berlabel "Rapikan saat HP dinyalakan" sejak 1.4.15)
Kartu di tab Pengaturan menulis setting sistem `fstrim_mandatory_interval` = 1 ms lewat Shizuku (`settings put global`), supaya Android sendiri memaksa fstrim saat boot (cara kerja ala mFSTRIM; efeknya belum diverifikasi di perangkat). Nilai dibaca dulu dan dibaca ulang setelah ditulis; tombol Reset menghapus kuncinya (`settings delete global`) karena nilainya bertahan walau app di-uninstall.

## Paket log lengkap (v84, v86; disatukan Batch 1.3.0; dibatasi ukuran Batch 1.3.1; teks mentah tanpa zip Batch 1.3.2; SATU berkas Batch 1.3.3)
Tombol "Ambil paket log lengkap" (Pengaturan > Info & diagnostik > Log diagnostik) menyimpan SATU berkas TEKS MENTAH (tanpa zip sama sekali) di `Documents/LagFix`: `LagFix_paket_<waktu>.txt`. Isinya berurutan: `=== diagnosis ===` (sejak 1.4.7: jendela waktu logcat, temuan otomatis KRITIS/CEK/INFO dengan aksi, bukti crash/ANR/error/proses mati; BACA DULU), `=== meta ===` perintah/byte/exit/galat dump (hanya bila Shizuku siap), `=== ringkasan ===` alasan proses mati `ApplicationExitInfo` 30 terbaru + status sisi-aplikasi + status sistem (jobscheduler/WorkManager, notifikasi, servis, appops, standby bucket, baterai, Doze, `last-fstrim` presisi detik, tampilan logcat terfilter), `=== jurnal_diag ===` frame metrics, penangkap proses, kill context, tile, toggle, layanan persisten, lalu satu baris `=== logcat ===` dan dump mentah logcat tanpa filter (main+system+events+crash) sampai akhir berkas, tanpa marker/kalimat tambahan. Kirim berkas itu. Karena batas unggahan 30 MB, bagian logcat hanya memuat bagian TERBARU yang muat 24.000.000 byte mentah (`LogcatSnapshot.LOG_BUDGET_BYTES`; kepala <= ~0,7 MB, total <= ~24,7 MB): baris tertua dibuang dan jumlahnya dicatat di `=== meta ===` dan pesan di layar. Berkas `LagFix_paket_*` tidak tampil di daftar pembaca log aplikasi (terlalu besar untuk dialog); jurnal dibaca lewat baris "Jurnal diagnostik". Bagian logcat butuh Shizuku siap; tanpa Shizuku berkas hanya berisi kepala.

## Syarat
- Android 8.0+ (API 26)
- Shizuku aktif (Wireless debugging) + izin diberikan ke LagFix
- Shizuku non-root mati setelah reboot → job terjadwal dilewati (tercatat di Riwayat) sampai Shizuku dijalankan lagi

## Build
CI: GitHub Actions (`.github/workflows/build.yml`). Lokal: `gradle assembleDebug` (Gradle 9.6.0, AGP 9.5.0, Kotlin 2.4.10, JDK 17). Signing release via env: `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` + `release.keystore` di root.

## Crash log
`Documents/LagFix/LagFix_crash_*.txt` (sebelum v51: `Download/LagFix/`)

## Tautan di app
Kartu "Info & diagnostik" (tab Pengaturan) membuka source dan lapor masalah di `github.com/FDzaki-dev/LagFix`; tautan rilis terbaru ada di tab Pembaruan.

## Tiga tab (Batch 1.3.7)
Utama = operasi (status Shizuku, jalankan fstrim, Riwayat, Statistik); Pengaturan = konfigurasi; Pembaruan = siklus hidup aplikasi (versi terpasang, cek, unduh, pasang, tautan rilis). Geser kiri/kanan (halaman mengikuti jari, Batch 1.3.9) atau ketuk bilah bawah; titik di ikon Pembaruan = rilis lebih baru tersedia (hasil cek terakhir). Isi yang digulir memudar di tepi atas/bawah (tak lagi terpotong keras di bawah judul dan di atas bilah navigasi). Bilah judul (40 dp) dan bilah navigasi bawah (kapsul melayang 48 dp + inset gestur) sengaja ramping. Bilah bawah (Batch 1.4.0): indikator tab meluncur dan melar mengikuti geseran halaman/ketukan, kapsul membesar sedikit saat disentuh, geser jari di kapsul memindahkan tab; tema Neumorphism/Forest/Desert memberi kapsul relief timbul dan indikator cekung. Tab terakhir yang dibuka diingat (Batch 1.4.13): membuka LagFix lagi, juga setelah meninggalkan app (task dihapus), kembali ke tab itu; hanya posisi tab, dialog tetap tertutup. Kartu utama (Batch 1.4.14) berbahasa sehari-hari: langkah persiapan 1-2-3 selama Shizuku belum siap, tombol "Rapikan penyimpanan sekarang", dan baris hasil terakhir ("Terakhir berhasil · 5 menit lalu"); Riwayat menampilkan kata biasa (Berhasil/Dilewati/Gagal) dengan detail teknis di baris kedua. Sejak 1.4.17 tiap tab memuat sedikit kartu: bagian yang jarang dipakai (Riwayat, Statistik, penjaga jadwal, tampilan, boot, info) berupa baris lipat yang tertutup dari awal.

## Pembaruan di app
Tab "Pembaruan" mengecek rilis terbaru (`releases/latest`) + `CHANGELOG.md` mentah dari branch main. Menampilkan versi terpasang vs tersedia (build number = run_number CI) dan changelog dalam dialog scrollable. Tombol "Update sekarang" mengunduh APK ke cache privat app lalu langsung membuka Package Installer (FileProvider) — bukan lewat browser, dan tidak menyimpan file ke folder Download publik (sisa unduhan lama dihapus tiap unduh baru). Butuh izin `INTERNET` + `REQUEST_INSTALL_PACKAGES`; Android akan minta izin "unknown sources" sekali di awal (proteksi OS bawaan, tidak bisa dilewati tanpa root).

## Catatan teknis — reflection Shizuku (D1, tech debt)
`FstrimExecutor.sh()` memanggil `Shizuku.newProcess(String[], String[], String)` — method
`private` sejak Shizuku API 13 — lewat reflection (`getDeclaredMethod` + `isAccessible = true`).
Ini titik rapuh utama aplikasi: kalau versi `dev.rikka.shizuku` dinaikkan dan nama/urutan/tipe
parameter method itu berubah, kegagalannya **diam-diam di runtime**, bukan compile error. Versi
saat ini sudah di-pin (`dev.rikka.shizuku:api` & `:provider` di `13.1.5`) — **wajib
re-verifikasi manual reflection ini** (buka source `Shizuku` versi baru, cocokkan signature
`newProcess`) tiap kali mau menaikkan versi Shizuku, sebelum rilis.

## Pathway CI
- **Build sukses** → GitHub Release otomatis (tag `build-<run_number>`), APK terlampir sbg `LagFix_build-<run_number>_release-atau-debug.apk` (nama unik per build, bukan `app-release.apk` generik — hindari tabrakan nama saat unduh rilis berturut-turut), selalu jadi `/releases/latest`.
- **Build gagal** → SATU artifact Actions `LagFix-fail-log-<run_number>` (v92): file `LagFix_build_fail_log_<run_number>.txt` berisi galat tes/build. Sejak v151 lint & detekt bukan bagian `build.yml`, jadi tidak ada lagi folder `lint_detekt/`.
- **Lint, detekt, SpotBugs, ArchUnit, tes, deprecated (v151, non-blocking)** → workflow terpisah "Android CI Artifact for Claude" (`android-artifact.yml`, jalan paralel; tidak memengaruhi APK/Release): artifact `LagFix_laporan-untuk-claude_run<N>` = SATU berkas `laporan-untuk-claude.txt` yang lengkap (rincian lint & detekt, tes gagal + stack, peringatan kompilator, pesan deprecated Gradle/AGP, hasil `assembleDebug`, data lingkungan runner). Cukup unggah satu berkas ini ke Claude.
