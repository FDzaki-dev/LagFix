# Changelog

## Batch 1.4.102
- Riwayat dan Info & diagnostik kini ubin navigasi yang membuka halaman penuh dengan daftar vertikal (bukan sheet yang dipecah halaman geser horizontal): semua proses tersimpan tampil menurun dengan guliran terisolasi, Statistik di atasnya; Info & diagnostik menyusun bagian dan daftar log ke bawah. Tombol kembali ada di bilah atas (cakram + panah kiri) dan tombol Back sistem menutup halaman.
- Berkas: `MainActivity.kt`, `MenuSheet.kt` (`MenuChevron` bisa menghadap kiri). Belum diuji CI/perangkat.

## Batch 1.4.101
- Simbol navigasi `>` di baris/ubin menu diganti tombol navigasi premium: cakram cekung gelap berbingkai tipis dengan chevron ramping berujung bulat. Berlaku di Pengaturan (ubin navigasi), Riwayat, dan "Atur jarak sendiri".
- Berkas: `MenuSheet.kt`. Belum diuji CI/perangkat.

## Batch 1.4.100
- Geser halaman: efek tarik-regang (stretch overscroll) di tepi pager dimatikan pada halaman tab dan sheet menu, supaya teks/halaman tidak tampak melar saat digeser. Indikator navbar yang melar tetap seperti semula.
- Berkas: `TabChrome.kt`, `MenuSheet.kt`. Belum diuji CI/perangkat; penyebab efek yang dilaporkan masih hipotesis (butuh konfirmasi di perangkat).

## Batch 1.4.99
- Tab Pengaturan dirapikan: hanya ubin Jadwal di atas; menu lainnya (Jaga jadwal tetap jalan, Tampilan, Rapikan saat HP dinyalakan, Info & diagnostik) kini ubin navigasi besar 2x2 di bawahnya dengan LED status dan pil aksi, sehingga tampilan lebih lega dan mudah diketuk. Tiap ubin tetap membuka sheet yang sama; isi sheet tidak berubah.
- Berkas: `MenuSheet.kt` (`SettingsSegmentTile` +`stacked`), `MainActivity.kt` (`MoreSettingsCard`). Belum diuji CI/perangkat.

## Batch 1.4.98
- Perbaikan detekt 1.4.97: objek geometri dekorasi sasis diganti nama (`RetroDecorGeometry` -> `RetroDecor`) agar sama dengan nama berkas (`MatchingDeclarationName`). Tidak ada perubahan perilaku/tampilan; sekrup Phosphor tetap seperti 1.4.97.
- Berkas: `RetroDecor.kt`, `RetroDecorTest.kt`. Dasar: CI run 158 (kompilasi, 533 tes, lint, ArchUnit, SpotBugs hijau). Belum diuji CI.

## Batch 1.4.97
- Tema Phosphor CRT: FASE 3a dari 5. Kartu Phosphor kini bersekrup sasis (kepala logam, soket gelap, kilau, alur bersudut beda) di tepi atas dan bawah; sekrup otomatis menghindari lampu indikator dan celah ventilasi, dan tak muncul di kartu yang terlalu sempit. Digambar sekali per ukuran kartu (tanpa gambar ulang), di dalam padding kartu dan di belakang teks.
- Berkas: `RetroDecor.kt` (baru), `PhosphorTheme.kt`, `ArchitectureTest.kt`, `RetroDecorTest.kt` (baru). CI run 157 (Batch 1.4.96) hijau penuh. Belum diuji CI/perangkat.

## Batch 1.4.96
- Tema Phosphor CRT: FASE 2 dari 5. Lima profil layar (Walnut Hi-Fi, E-Ink Paper, Smoked OLED, P31 Sage, P3 Amber) bisa dipilih di Pengaturan > Tampilan > Layar (hanya saat tema Phosphor) dan tersimpan; layar hero Utama (baris hasil terakhir/jadwal, lencana status, penanda langkah) memakai warna latar, garis scan, dan bingkai profil terpilih. Bawaan tetap P31 Sage.
- Perbaikan lint: string tak terpakai `widget_hist_title` dihapus (error `UnusedResources` run 156).
- Berkas: `PhosphorTheme.kt`, `Design.kt`, `HomeHero.kt`, `strings.xml`, `NeoThemeTest.kt`. Belum diuji CI/perangkat.

## Batch 1.4.95
- Tema Phosphor CRT: FASE 1 dari 5 upgrade ke "Agnostic Retro Hardware Skin System". Warna dasar tema berganti ke sasis logam arang hangat (kanvas, bodi, panel, slot) dengan teks putih-tulang, aksen LED sage dan amber, serta tombol/chip/sakelar yang ikut diturunkan ulang dengan kontras teks terjaga. Lima profil layar (Walnut Hi-Fi, E-Ink Paper, Smoked OLED, P31 Sage, P3 Amber) sudah tersedia sebagai data dan diuji; pemilihnya menyusul di fase 2. Fase berikutnya: dekorasi sekrup/ventilasi/scanline (3), meteran dan kenop (4), widget (5).
- Berkas: `PhosphorTheme.kt`, `NeoThemeTest.kt`. Belum diuji CI/perangkat.

## Batch 1.4.94
- Widget kini menyesuaikan isi dengan ukurannya: ramping (satu baris), sedang (judul, status + Otomatis/Manual, jadwal, ringkasan durasi terakhir dan jumlah OK/gagal/dilewati), lengkap (ditambah 3 riwayat terakhir). Widget ramping kini bisa ditarik lebih tinggi dan otomatis berganti ke tampilan yang lebih lengkap.
- Perbaikan lint 1.4.93: tiga error di layout widget (bobot bersarang, ukuran teks < 11sp) dibereskan; temuan detekt typed `EngineProbe` ikut diperbaiki.
- Berkas: `LagFixWidgetProvider.kt`, `EngineProbe.kt`, layout/strings/xml widget. Belum diuji CI/perangkat.

## Batch 1.4.93
- Widget dirombak total menjadi tema Phosphor CRT yang ramai: bezel monitor bercahaya, layar cekung bervinyet, garis scan, siku HUD di empat sudut, penggaris skala, tiga LED (satu LED mengikuti status: hijau fosfor sukses, amber gagal/dilewati, terang saat berjalan, redup belum pernah), plakat "P31 · 60HZ", dan tombol mekanis yang tenggelam saat ditekan. Berlaku untuk widget kartu dan widget ramping. Ukuran mengikuti kepadatan layar (dp/sp, hiasan bitmap per-DPI) dan ukuran font (teks auto-ukuran tanpa dipotong).
- Informasi widget kini sinkron dengan app: baris jadwal widget menampilkan "Otomatis mati" bila Jadwal otomatis dimatikan (dulu tetap "Tiap N menit"), dan widget langsung disegarkan setiap kali app ditinggalkan, jadi perubahan jadwal/interval langsung terlihat (dulu menunggu hasil fstrim atau 30 menit).
- Peringatan "dibatasi di latar belakang" kini menyebut bahwa itu pembacaan sistem yang di sebagian HP bisa berbeda dari tampilan Info Aplikasi (deteksinya tidak diubah).
- Berkas: `LagFixWidgetProvider.kt`, `MainActivity.kt`, layout dan drawable widget, `strings.xml`, `colors.xml`. Belum diuji CI/perangkat; sandbox tanpa kompilator.

## Batch 1.4.92
- Tab Izin dirapikan: ubin Instrumentasi engine kini berupa satu ubin peralihan (ringkasan "N dari 8 segmen sehat") yang langsung membuka halaman sheet tersendiri bertulisan lebih besar, bukan digabung di bawah kartu izin. Tombol Uji ulang kini jelas bereaksi: hasil lama disembunyikan, tombol berubah "Menguji..." dan nonaktif sebentar, lalu muncul waktu uji dan nomor putaran.
- Berkas: `PermissionTab.kt`. Dasar: CI run 150 hijau penuh; uji APK rilis di perangkat: 8 dari 8 segmen sehat, R8 shrink terbukti. Belum diuji CI/perangkat untuk perubahan ini; sandbox tanpa kompilator.

## Batch 1.4.91
- Tab Izin kini punya ubin kedua "Instrumentasi engine": delapan segmen uji mandiri di perangkat (mode R8, jejak log, jembatan Shizuku, mesin kerja, pabrik tampilan, komponen app, widget, jaringan) dengan meter, hitungan "N dari 8 segmen sehat", tombol Uji ulang, dan alasan tertulis untuk segmen yang gagal. Tujuannya membuktikan di APK rilis bahwa R8 + shrink tidak merusak jalur refleksi/resource. Pemakaian: pasang APK rilis, buka tab Izin.
- Berkas: `EngineProbe.kt` (baru), `PermissionTab.kt`. Dasar: CI run 150 hijau penuh (519 tes). Belum diuji CI/perangkat; sandbox tanpa kompilator.

## Batch 1.4.90
- Pembersihan kode usang sesudah syarat minimum Android 12 (lanjutan): pemeriksaan versi Android yang tak lagi diperlukan dihapus dari penangkap proses (status dibatasi-latar-belakang dan riwayat penyebab proses mati) dan dari pencatat log crash (penulisan, daftar, dan pemangkasan log kini selalu lewat MediaStore dengan cadangan app files). Perilaku di Android 12+ tidak berubah.
- Berkas: `ProcessCatcher.kt`, `CrashLogger.kt`. Dasar: CI run 150 hijau penuh (519 tes). Belum diuji CI/perangkat; sandbox tanpa kompilator.

## Batch 1.4.89
- Pembersihan kode usang sesudah syarat minimum Android 12 (lanjutan): pemeriksaan versi Android yang tak lagi diperlukan dihapus dari jurnal penangkap proses (status dibatasi-latar-belakang dan bucket App Standby) dan dari pembacaan status pembatasan latar belakang di tampilan model utama. Perilaku di Android 12+ tidak berubah.
- Berkas: `CatchJournal.kt`, `MainViewModel.kt`. Dasar: CI run 149 hijau penuh (519 tes). Belum diuji CI/perangkat; sandbox tanpa kompilator.

## Batch 1.4.88
- Penutup eksperimen percepatan alur pemeriksaan di GitHub Actions: pengaturan JVM eksperimen dicabut karena tidak memberi percepatan terukur (jalur terlama adalah lintDebug, satu tugas yang tidak bisa dibagi). Alur final: empat jalur paralel, waktu dinding sekitar 128 detik, isi pemeriksaan dan hasil validasi tidak berubah.
- Berkas: `.github/workflows/android-artifact.yml`. Tidak ada perubahan aplikasi. Belum diuji di GitHub nyata (run berikutnya).

## Batch 1.4.87
- Eksperimen percepatan keempat alur pemeriksaan di GitHub Actions: GC paralel dicabut (terukur memperlambat jalur typed) dan jalur lint diberi heap lebih besar bila RAM runner cukup; laporan mencatat spesifikasi runner dan argumen JVM mentah. Isi pemeriksaan dan hasil validasi tidak berubah.
- Berkas: `.github/workflows/android-artifact.yml`. Tidak ada perubahan aplikasi. Belum diuji di GitHub nyata (run berikutnya).

## Batch 1.4.86
- Eksperimen percepatan ketiga alur pemeriksaan di GitHub Actions: lint dan detekt kini berjalan di jalur terpisah (jalur terlama sebelumnya), dan Gradle memakai GC paralel. Isi pemeriksaan, bendera, format laporan, dan hasil validasi tidak berubah; jalur yang hilang tetap tercatat NOT VERIFIED.
- Berkas: `.github/workflows/android-artifact.yml`. Tidak ada perubahan aplikasi. Belum diuji di GitHub nyata (run berikutnya).

## Batch 1.4.85
- Eksperimen percepatan lanjutan alur pemeriksaan di GitHub Actions: penyimpanan cache Gradle (yang menahan job laporan) kini hanya dilakukan pada run manual atau tiap run ke-10, dan laporan mencatat lini masa mentah run (antre dan durasi tiap langkah) sebagai dasar eksperimen berikutnya. Isi pemeriksaan dan hasil validasi tidak berubah.
- Berkas: `.github/workflows/android-artifact.yml`. Tidak ada perubahan aplikasi. Belum diuji di GitHub nyata (run berikutnya).

## Batch 1.4.84
- Daftar Artifacts di GitHub Actions dirapikan: berkas perantara hasil tiga jalur paralel (`lf-part-*`) kini dihapus otomatis setelah laporan final terunggah, sehingga yang tersisa hanya `LagFix_laporan-untuk-claude_run<N>`. Isi pemeriksaan dan laporan tidak berubah.
- Berkas: `.github/workflows/android-artifact.yml`. Tidak ada perubahan aplikasi. Belum diuji di GitHub nyata (run berikutnya).

## Batch 1.4.83
- Percepatan alur pemeriksaan otomatis di GitHub Actions: lint, detekt, SpotBugs, ArchUnit, tes unit, dan build APK debug kini berjalan paralel dalam tiga jalur (sebelumnya berurutan dalam satu job), lalu laporan dirakit dari ketiganya. Isi pemeriksaan, bendera Gradle, format laporan, dan nama berkas laporan tidak berubah; bagian yang tidak terbentuk tetap tercatat NOT VERIFIED. Durasi tiap tahap kini ikut dicatat mentah di laporan.
- Berkas: `.github/workflows/android-artifact.yml`. Tidak ada perubahan aplikasi. Belum diuji di GitHub nyata (run berikutnya); sandbox hanya `actionlint` + simulasi perakitan laporan.

## Batch 1.4.82
- Pembersihan kode usang sesudah syarat minimum Android 12 (lanjutan): pemeriksaan versi Android yang tak lagi diperlukan dihapus dari pencatat penyebab proses mati dan dari fitur Sembunyikan dari Recents (pembacaan riwayat kematian proses serta pemutus). Perilaku di Android 12+ tidak berubah.
- Berkas: `KillCatcher.kt`, `RecentsExclusion.kt`. Dasar: CI run 142 hijau penuh (519 tes). Belum diuji CI/perangkat; sandbox tanpa kompilator.

## Batch 1.4.81
- Pembersihan kode usang sesudah syarat minimum Android 12 (lanjutan): pemeriksaan versi Android yang tak lagi diperlukan dihapus dari pengukur frame (kolom waktu GPU) dan dari tile Quick Settings (subtitle tile kini selalu diisi). Perilaku di Android 12+ tidak berubah.
- Berkas: `FrameJank.kt`, `LagFixTileService.kt`. Dasar: CI run 141 hijau penuh (519 tes). Belum diuji CI/perangkat; sandbox tanpa kompilator.

## Batch 1.4.80
- Pembersihan kode usang sesudah syarat minimum Android 12: pemeriksaan versi Android yang tak lagi diperlukan dihapus dari pengatur alarm jaga dan dari tab Izin (status serta tombol "Atur" izin Alarm tepat waktu). Perilaku di Android 12+ tidak berubah.
- Berkas: `KeepAliveAlarm.kt`, `PermissionTab.kt`. Dasar: CI run 140 hijau penuh (519 tes). Belum diuji CI/perangkat; sandbox tanpa kompilator.

## Batch 1.4.79
- Syarat minimum Android dinaikkan ke 12 (API 31): `minSdk` 26 -> 31. Perangkat Android 8-11 tidak bisa memasang pembaruan ini. Tema splash Android 12 digabung ke tema utama (folder `values-v31` dihapus); lint `ObsoleteSdkInt` diabaikan global selama cabang versi lama dibersihkan bertahap. Kode Kotlin tidak diubah.
- Berkas: `app/build.gradle.kts`, `app/lint.xml`, `res/values/themes.xml` (+ hapus `res/values-v31/themes.xml`). Dasar: CI run 139 hijau penuh (519 tes). Belum diuji CI/perangkat; sandbox tanpa kompilator.

## Batch 1.4.78
- Pengaman R8 rilis: aturan keep untuk `MainViewModel` (dibuat lewat refleksi oleh `viewModels()`), agar APK rilis tak crash saat dibuka karena konstruktornya terbuang. Kode aplikasi tidak diubah.
- Berkas: `app/proguard-rules.pro`. Dasar: CI run 138 hijau penuh (519 tes). Belum diuji `assembleRelease`/perangkat; sandbox tanpa kompilator.

## Batch 1.4.77
- Menu "Bagikan paket" kini berjudul "Kirim paket log (berisi log seluruh perangkat)" sebagai pengingat sebelum paket dikirim (temuan audit #5). Isi paket dan alur tombol tidak berubah.
- Putusan audit #2: loop siklus warna Aurora (`delay` 20 dtk, berhenti saat jendela tak berfokus) dibiarkan; bukan polling.
- Berkas: `MainActivity.kt`. Dasar: CI run 137 hijau penuh (519 tes). Belum diuji CI/perangkat; sandbox tanpa kompilator.

## Batch 1.4.76
- Keamanan widget (temuan audit #1): tombol "Rapikan/Jalankan" widget kini memakai kode rahasia acak (nonce) di PendingIntent; permintaan jalankan dari app lain tanpa kode itu diabaikan dan widget disegarkan. Perilaku tombol widget milik app tidak berubah.
- Berkas: `LagFixWidgetProvider.kt`, `Prefs.kt` (`widgetNonce`). Dasar: build 1.4.75 hijau. Belum diuji CI/perangkat; sandbox tanpa kompilator.

## Batch 1.4.75
- R8 (minify + shrink kode) dan `shrinkResources` kini AKTIF pada build rilis: APK lebih kecil dan terpangkas dari kode/resource tak terpakai. Aturan keep minimum dan datar di `app/proguard-rules.pro` (Shizuku `newProcess` lewat refleksi, konstruktor `TrimWorker`); obfuscation dimatikan agar jejak tumpukan di log tetap terbaca. Kode aplikasi tidak diubah.
- Berkas: `app/build.gradle.kts`, `app/proguard-rules.pro` (baru). Belum diuji CI release/perangkat; sandbox tanpa kompilator.

## Batch 1.4.74
- Perbaikan temuan CI run 134 (1.4.73): SpotBugs `OBL_UNSATISFIED_OBLIGATION` dan detekt typed `ImplicitDefaultLocale` pada penghitung hash APK; kini memakai `okio.HashingSource` (tanpa `String.format`, tanpa `inputStream().use`). Perilaku sama (SHA-256 heksa huruf kecil).
- Berkas: `UpdateChecker.kt`. Dasar: CI run 134: detekt 0, lint 0, 519 tes lulus, ArchUnit 0, assembleDebug OK. Belum diuji CI untuk perbaikan ini.

## Batch 1.4.73
- Tindak lanjut audit statis (bagian murah): (1) APK pembaruan kini dicocokkan hash SHA-256-nya dengan `digest` rilis GitHub sebelum dipasang (tak cocok = unduhan dihapus + pesan galat); tanpa `digest` (jalur web cadangan) perilaku lama. (2) `BootReceiver` tidak lagi diekspor. (3) Aksi `WIDGET_RUN_NOW` dicabut dari filter manifest widget (tombol widget memakai PendingIntent eksplisit).
- Berkas: `UpdateChecker.kt` (`UpdateChecker.Digest`), `AndroidManifest.xml`; tes baru `UpdateDigestTest`. Belum diuji CI/perangkat; sandbox tanpa kompilator.

## Batch 1.4.72
- Percobaan perbaikan tarikan/ghosting geser halaman sheet (1.4.70 pra-susun halaman + pegas lebih cepat; 1.4.71 `tween` 180 ms) DIBATALKAN atas laporan user (1.4.71 terasa lebih mengganggu): `MenuSheet.kt` dikembalikan persis ke 1.4.69. Perbaikan 2 temuan detekt (1.4.70) tetap.
- Berkas: `MenuSheet.kt` (dikembalikan). Belum diuji CI.

## Batch 1.4.71
- Ghosting/tarikan pasca geser halaman sheet diperbaiki lanjutan: dari rekaman layar user, sesudah jari lepas halaman masih merayap 2-16 px per frame selama ~0,25 dtk (ekor pegas). Pegas pengunci halaman diganti animasi berdurasi tetap 180 ms yang berhenti tegas (geser isi, geser handle, dan ketuk titik halaman). Isi sheet tidak berubah.
- Berkas: `MenuSheet.kt`. Belum diuji CI/perangkat; sandbox tanpa kompilator.

## Batch 1.4.70
- Perbaikan efek tarikan/ghosting sesudah menggeser halaman di sheet (Riwayat, Info & diagnostik, dll.): halaman tetangga kini disusun dan diukur lebih dulu (tak lagi baru dibuat saat masuk layar) dan pegas pengunci halaman dipercepat (sisa tarikan di akhir geser memendek). Isi sheet tidak berubah.
- Perbaikan 2 temuan detekt MaxLineLength dari CI run 131 (1.4.69): komentar `MainActivity.kt` dan baris tes `SettingsCopyTest.kt` dipecah. Dasar: laporan CI run 131 (ArchUnit/SpotBugs/lint/515 tes/assembleDebug hijau) + rekaman layar user.
- Berkas: `MenuSheet.kt` (`MenuSheet`), `MainActivity.kt` (komentar), `SettingsCopyTest.kt`. Belum diuji CI/perangkat; sandbox tanpa kompilator.

## Batch 1.4.69
- Menu Riwayat (kartu di tab Utama) disesuaikan dengan standar menu terbaru: kini tile segmen ber-LED status (hijau = proses terakhir berhasil, amber = gagal + pil "Lihat", redup = belum ada/dilewati). Ringkasannya sekarang menampilkan batas retensi: "N proses · maks 30" (30 proses terbaru disimpan, yang terlama otomatis diganti). Sheet Riwayat dan isinya tidak berubah.
- Berkas: `MainActivity.kt` (`HistoryCard`), `SettingsCopy.kt` (`HISTORY_RETENTION_MAX`, `historySummary`); tes `SettingsCopyTest` diperbarui + tes penjaga batas retensi = `Prefs.LOG_MAX_LINES`. Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa kompilator.

## Batch 1.4.68
- Tab Pengaturan, kartu "Pengaturan lain": menu segmentasi dirombak jadi tile berelief cekung dengan LED status (hijau = baik, amber = perlu tindakan, redup = info) dan pil aksi ("Atur", "Siapkan") di kanan bila perlu tindakan; tekan memberi umpan skala/alpha ringan tanpa ripple. Isi sheet dan tema lain tidak berubah; Riwayat dan "Atur jarak sendiri" tetap memakai baris lama.
- Berkas: `MenuSheet.kt` (`SettingsSegmentTile`, `SegmentTone`), `MainActivity.kt` (`MoreSettingsCard`). Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa kompilator.

## Batch 1.4.67
- Perbaikan gagal kompilasi 1.4.66: konstanta nilai sheet memakai `SheetValue` (API eksperimental) di luar lingkup opt-in; ditambah `@OptIn(ExperimentalMaterial3Api::class)`. Perilaku tidak berubah.
- Berkas: `MenuSheet.kt`. Dasar: log CI gagal 249 (5 galat satu baris). Belum diuji CI.

## Batch 1.4.66
- Menghapus peringatan deprecated di sheet Menu: `rememberModalBottomSheetState` diganti `rememberBottomSheetState` (awal Hidden; hanya Hidden dan Expanded, perilaku sama seperti sebelumnya: sheet langsung penuh).
- Berkas: `MenuSheet.kt`. Dasar: CI run 127 (1.4.65) hijau penuh (compose-bom 2026.12.00 + compileSdk 37.1 terverifikasi). Belum diuji CI/perangkat.

## Batch 1.4.65
- Perbaikan build gagal 1.4.64: Compose 1.13.1 (BOM 2026.12.00) mewajibkan compileSdk 37.1; compileSdk dinaikkan 37.0 -> 37.1 (targetSdk tetap 37).
- Berkas: `app/build.gradle.kts`. Dasar: log CI gagal 247 (`checkDebugAarMetadata`, 4 isu). Belum diuji CI. Peringatan `rememberModalBottomSheetState` deprecated dicatat untuk batch berikutnya.

## Batch 1.4.64
- Dependensi: `compose-bom` 2026.09.00 -> 2026.12.00 (hint lint GradleDependency terakhir; batch terpisah karena versi Compose memengaruhi tampilan).
- Berkas: `app/build.gradle.kts`. Dasar: CI run 125 (1.4.63) hijau penuh (core-ktx 1.20.0 + activity-compose 1.13.1 terverifikasi). Belum diuji CI dgn BOM baru.

## Batch 1.4.63
- Dependensi: `core-ktx` 1.19.1 -> 1.20.0 dan `activity-compose` 1.13.0 -> 1.13.1 (hint lint GradleDependency). `compose-bom` sengaja di batch terpisah.
- Berkas: `app/build.gradle.kts`. Dasar: CI run 124 (1.4.62) hijau penuh. Belum diuji CI dgn versi baru.

## Batch 1.4.62
- Workflow Build APK: langkah cek commit usang kini dibatasi waktu (maks ~36 detik; sebelumnya bisa menunggu 5 menit saat jaringan macet, 63% dari satu run) dan diulang sebelum rilis; unggah APK diulang otomatis bila gagal; hasil kompilasi dipakai ulang lewat build cache; batas waktu job 30 menit.
- Berkas: `.github/workflows/build.yml`, `.github/scripts/stale-guard.sh` (baru). Tanpa perubahan kode aplikasi.

## Batch 1.4.61
- SpotBugs: perbaikan pengecualian untuk 4 temuan noise kode jam siklus Aurora (blok 1.4.60 tidak cocok). Berkas: `config/spotbugs/exclude.xml`. Tanpa perubahan kode aplikasi.

## Batch 1.4.60
- Tema Aurora Borealis fase 3: sekat antarbaris di tema ini kini berornamen (garis memudar di ujung + berlian kecil di tengah yang ikut warna fase). Tema lain tidak berubah.
- SpotBugs: 4 temuan noise kode jam siklus (CI run 121) disaring sempit. Berkas: `AuroraTheme.kt`, `Design.kt`, `AuroraThemeTest.kt`, `config/spotbugs/exclude.xml`.

## Batch 1.4.59
- Tema Aurora Borealis fase 2: warna ornamen (strip puncak kartu, siku HUD, tirai atas, garis tepi bilah) kini berganti tiap 20 detik melalui 4 fase (Emerald, Cyan, Violet, Magenta). Berhenti saat layar mati/app di latar; tetap di fase 1 bila hemat baterai atau animasi sistem dimatikan. Tukar warna seketika, tanpa animasi; warna teks dan tombol tidak berubah.
- Berkas: `AuroraTheme.kt`, `Design.kt` (1 baris), `AuroraThemeTest.kt` (+3 tes). Dasar: CI run 120 (1.4.58) hijau penuh.

## Batch 1.4.58
- Tema Aurora Borealis, upgrade bertahap fase 1 (ornamen statis dari berkas konfigurasi v3): latar kini bertabur bintang mikro dan bintang sian halus dengan kisi topografi samar; tiap kartu mendapat siku HUD cyan di sudut kiri-atas/kanan-bawah dan strip aksen gelombang aurora 2 dp di puncak. Tanpa blur, tanpa animasi, tanpa font tambahan; tema lain tidak berubah.
- Berkas: `AuroraTheme.kt`, `AuroraThemeTest.kt` (+5 tes). Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa pustaka Compose (hanya pemeriksaan sintaks `kotlinc` dan hitung ulang kontras).
- Dasar: "Lanjut upgrade tema bertahap"; log 1.0.240 (crash `Em and Sp` tercatat di build sebelum 1.4.57, 0 FATAL sesudah pemasangan). Berikutnya: fase 2 siklus 4 warna berkala setelah CI hijau.

## Batch 1.4.57
- Perbaikan crash tema Aurora Borealis: membuka Pengaturan > Jadwal > "Atur jarak sendiri" membuat app berhenti. Penyebabnya satuan ukuran teks yang tercampur di tipografi tema itu; kini seragam dan dijaga tes baru.
- Berkas: `AuroraTheme.kt`, `AuroraThemeTest.kt`. Belum dijalankan di CI dan belum diuji ulang di perangkat; sandbox tanpa pustaka Compose (hanya pemeriksaan sintaks `kotlinc`).
- Dasar: rekaman layar user (app berhenti tepat setelah mengetuk "Atur jarak sendiri").

## Batch 1.4.56
- Tema baru "Aurora Borealis" (Pengaturan > Tampilan), adopsi penuh dari berkas konfigurasi tema dalam satu fase: langit malam kutub berwarna navy dengan aksen zamrud, sian, dan ungu kosmik. Kartu, tombol, chip, switch, dan bilah navigasi berelief 3D ringan; tombol utama zamrud ke sian dengan teks gelap yang terbaca; latar berpendar halus zamrud dan ungu; kartu berkilau gelombang aurora tipis di sisi atas.
- Hanya tema dark; tanpa blur berat dan tanpa font tambahan (memakai font sistem). Tema lain tidak berubah.
- Berkas: `AuroraTheme.kt` (baru), `Design.kt`, `ReliefOrnament.kt`, `ArchitectureTest.kt`, `AuroraThemeTest.kt` (baru, 15 tes). Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa pustaka Compose (hanya pemeriksaan sintaks `kotlinc` dan hitung ulang kontras).

## Batch 1.4.55
- Anti-jank halaman yang diperkecil (`FitPage`): animasi tinggi kartu tetap ada, tetapi tidak lagi berjalan di salinan halaman tak terlihat (`Probe`) saat isi diperkecil; dulu salinan itu memaksa ukur ulang halaman dan skala tiap frame. Kartu di halaman yang terlihat tetap beranimasi halus.
- Berkas: `Design.kt` (`LocalCardSizeAnimation`, `GlassCard`), `MenuSheet.kt` (`FitPage`, `ProbeColumn`). Belum dijalankan di CI dan belum diukur di perangkat; sandbox tanpa `kotlinc`.
- Dasar: izin user memakai alternatif lebih murah dari "matikan animasi tinggi kartu".

## Batch 1.4.54
- Anti-jank kartu hero (`HomeHero.kt`): fade indikator progres tidak lagi merekomposisi seluruh kartu tiap frame; alpha dibaca di fase gambar (`graphicsLayer`), komposisi hanya berubah saat indikator muncul/hilang. Tampilan dan perilaku tidak berubah.
- Berkas: `HomeHero.kt`. Belum dijalankan di CI dan belum diukur di perangkat; sandbox tanpa `kotlinc`.
- Dasar: CI run 115 (Batch 1.4.53) hijau penuh (488 tes, detekt/ArchUnit/SpotBugs 0, lint 0 error); perintah anti-jank lanjutan.

## Batch 1.4.53
- Teks tombol/baris tautan di `MainActivity.kt` (`LinkRow`, `AboutRow`, `FoldHeader`, info aplikasi, izin baterai, bypass boot-trim, "Source & developer", "Kembalikan ke bawaan Android") kini `FitText`: satu baris yang mengecil sampai muat, tanpa terbungkus/elipsis/klip.
- Berkas: `MainActivity.kt`. Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.
- Dasar: "Lanjut"; antrian lama nomor 3 (perintah 1.4.27).

## Batch 1.4.52
- Label sakelar (`ToggleRow`) dan judul kartu (`CardTitle`) kini `FitText`: satu baris yang mengecil sampai muat, tanpa terbungkus/elipsis/klip. Keterangan tetap boleh 1-2 baris. TalkBack: judul tetap heading.
- Berkas: `MainActivity.kt`. Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.
- Dasar: "Lanjut"; antrian lama nomor 3 (perintah 1.4.27: app bebas terbungkus/klip).

## Batch 1.4.51
- Bersih-bersih kode mati: pudar tepi gulir (`lagEdgeFade`, `edgeFadeTopPx`, `edgeFadeBottomPx`, `EDGE_FADE`) dihapus dari `TabChrome.kt` beserta 3 tesnya di `TabChromeTest.kt`; tak ada pemanggil, tak ada perubahan perilaku/tampilan. Menghapus satu lapisan `Offscreen` layar-penuh yang tak pernah terpasang.
- Berkas: `TabChrome.kt`, `TabChromeTest.kt`. Belum dijalankan di CI; sandbox tanpa `kotlinc`.
- Dasar: "Lanjut"; antrian lama nomor 4 di `PROJECT_STATE.md`.

## Batch 1.4.50
- Perbaikan tes CI run 232 (Batch 1.4.49): `fitTextScale_fitsWidthInOneStepWithMargin` mengharapkan 0,49 dan 0,588, padahal lantai `FIT_TEXT_MIN` 0,6; nilai tes diganti (0,784 dan 0,6615). Kode produksi tidak berubah.
- Berkas: `FitScaleTest.kt`. Kompilasi terbukti CI run 232 (491 tes, 1 gagal).
- Dasar: `LagFix_build_fail_log_232.txt`.

## Batch 1.4.49
- Anti-jank `FitText` (label navbar, baris menu, judul): teks yang melebar tidak lagi mengecil 8% per rekomposisi (hingga ~6 putaran ukur-ulang); skala kini dihitung sekali dari lebar teks nyata dengan sisa 2%. Teks yang melebar kini pas lebar, sedikit lebih besar dari sebelumnya; tak ada elipsis/klip.
- Berkas: `MenuSheet.kt`, `FitScaleTest.kt` (3 tes `fitTextScale`). Belum dijalankan di CI dan belum diukur di perangkat; sandbox tanpa `kotlinc`.
- Dasar: lanjutan permintaan anti-jank ("Lanjut"); kandidat (2) di `PROJECT_STATE.md` Batch 1.4.47.

## Batch 1.4.48
- Perbaikan galat kompilasi CI run 230 (Batch 1.4.47): `MenuSheet.kt` memakai `constrainWidth`/`constrainHeight` tanpa impor `androidx.compose.ui.unit`; dua impor ditambahkan. Tanpa perubahan perilaku/tampilan.
- Berkas: `MenuSheet.kt`. Belum dijalankan ulang di CI; sandbox tanpa `kotlinc`.
- Dasar: `LagFix_build_fail_log_230.txt` (`:app:compileDebugKotlin`, 2 galat `Unresolved reference`).

## Batch 1.4.47
- Anti-jank sheet berhalaman: penanda "n / N" dan titik halaman tidak lagi merekomposisi seluruh sheet/baris di tengah geser halaman (hanya pil penanda dan dua titik yang berubah), dan animasi lebar titik tidak lagi merekomposisi tiap frame. Tampilan dan perilaku tidak berubah.
- Berkas: `MenuSheet.kt`. Belum dijalankan di CI dan belum diukur di perangkat; sandbox tanpa `kotlinc`.
- Dasar: lanjutan permintaan anti-jank (Batch 1.4.46); kandidat berikutnya (`FitPage` komposisi ganda) dicatat di `PROJECT_STATE.md`.

## Batch 1.4.46
- Anti-jank navigasi tab: bilah navbar tidak lagi direkomposisi di tengah geser halaman maupun saat fade navbar mulai/selesai (status tab terpilih kini dibaca di fase semantik, bukan komposisi); status kunci geser dibaca di pager, bukan di Scaffold. Tampilan dan perilaku tab tidak berubah.
- Berkas: `TabChrome.kt`, `MainActivity.kt`. Belum dijalankan di CI dan belum diukur di perangkat; sandbox tanpa `kotlinc`.
- Dasar: user memerintahkan cegah lagging/stuttering/jank dan minimalkan recomposition. Kandidat berikutnya (`FitPage` komposisi ganda) dicatat di `PROJECT_STATE.md`.

## Batch 1.4.45
- Perbaikan detekt dari CI run 106: dua baris komentar terlalu panjang di `MainActivity.kt`. Tanpa perubahan perilaku.
- Dasar: CI run 106 (Batch 1.4.44): 488 tes lulus, SpotBugs 0, lint 0 error. Transisi tab (navbar = fade, isi tab = geser) dikonfirmasi user di perangkat.

## Batch 1.4.44
- Dua jalur pindah tab: lewat navbar = fade in-out (halaman lama memudar keluar, tujuan memudar masuk); geser jari di isi tab = animasi geser bawaan seperti semula. Indikator navbar mengikuti jari, peluncuran, atau geseran halaman sesuai jalurnya.
- Berkas: `TabChrome.kt`, `MainActivity.kt`.
- Batch 1.4.43 (fade saja) digantikan.

## Batch 1.4.43
- Pergantian tab kini fade in-out, bukan geser: halaman lama memudar keluar, halaman tujuan memudar masuk. Indikator navbar tetap meluncur seketika; geser jari di isi tab tidak lagi memindah tab.
- Perbaikan detekt dari CI run 104 (`MagicNumber` di `TabChrome.kt`).
- Berkas: `TabChrome.kt`, `MainActivity.kt`, `TabChromeTest.kt`.
- Dasar: CI run 104 (Batch 1.4.42): 487 tes lulus, SpotBugs 0, lint 0 error; detekt 1 temuan (diperbaiki).

## Batch 1.4.42
- Navbar kini penunjuk waktu-nyata: saat jari menggeser di bilah bawah, indikator mengikuti jari piksel demi piksel; halaman tujuan baru muncul setelah jari dilepas (indikator lalu meluncur ke tab terdekat). Ketukan biasa tidak berubah.
- Filter SpotBugs sempit untuk satu temuan laporan run 103 (`PermissionTab`).
- Berkas: `TabChrome.kt`, `TabChromeTest.kt`, `config/spotbugs/exclude.xml`.
- Dasar: CI run 103 (Batch 1.4.41) lulus penuh: 485 tes, detekt 0, lint 0 error.

## Batch 1.4.41
- Tab baru "Izin" di bilah navigasi: dashboard pemantauan izin LagFix (Shizuku, notifikasi, bebas hemat baterai, alarm tepat waktu, pasang pembaruan) dengan ringkasan "N dari 5 izin aktif", lampu status, dan tombol Atur yang membuka pengaturan sistem; status diperbarui sendiri saat kembali ke aplikasi.
- Tema Phosphor CRT: dekorasi kini benar-benar terlihat. Kartu punya siku sudut fosfor, penggaris tepi, tiga lampu indikator, celah ventilasi amber, dan garis scan bercahaya; latar punya kisi graticule. Semua di tepi kartu, tidak di bawah teks.
- Berkas: `PhosphorTheme.kt`, `PermissionTab.kt` (baru), `TabChrome.kt`, `MainActivity.kt`, `ic_nav_permission.xml` (baru), tes.
- Membawa Batch 1.4.38, 1.4.39, dan 1.4.40. Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.40
- Tema Phosphor CRT fase 4 dari 4 (terakhir): sembilan tes baru untuk geometri panel (garis scanline, vinyet tepi) dan kontras teks di atas layar cekung, vinyet, dan sumur; tampilan aplikasi tidak berubah.
- Berkas: `PhosphorGeometryTest.kt` (baru, tes saja).
- Membawa Batch 1.4.38 dan 1.4.39. Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.39
- Tema Phosphor CRT fase 3 dari 4: lencana status di tab Utama kini kotak cekung berbingkai warna status; baris hasil terakhir dan baris jadwal tampil sebagai layar cekung, hasil terakhir dengan lampu LED fosfor/amber; penanda langkah persiapan 1-2-3 ikut berbentuk layar kecil. Tema lain tidak berubah.
- Tombol mekanis sudah ada dari mesin relief (tekan = tenggelam), jadi tidak ditulis ulang; slider dan daftar tidak dibuat karena app tak memakainya.
- Berkas: `PhosphorTheme.kt`, `HomeHero.kt`.
- Membawa Batch 1.4.38. Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.38
- Tema Phosphor CRT fase 2 dari 4: kartu kini berbentuk panel tabung CRT, yaitu timbul 3D di luar dan cekung di dalam, dengan tepi kaca menggelap (vinyet) dan garis scanline halus di belakang teks.
- Perbaikan temuan detekt: pesan galat daftar log tidak lagi memakai pemanggilan `orEmpty` yang berlebihan.
- Berkas: `PhosphorTheme.kt`, `MainActivity.kt`.
- Membawa Batch 1.4.37 (terbukti CI run 99). Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.37
- Tema baru ke-7 "Phosphor CRT" (fase 1 dari 4, mengadopsi sistem desain fosfor CRT): warna persis spesifikasi, relief 3D (ekstrusi + bevel + garis kunci) pada kartu, tombol, chip, switch, dan bilah navigasi, judul bergaya mono, latar gelap dengan pendar fosfor lembut, kartu berbingkai tipis. Dipilih di Pengaturan > Tampilan. Fase berikutnya: panel tabung cekung + scanline, layar/lencana, tombol mekanis/LED/slider.
- Berkas: `PhosphorTheme.kt` (baru), `Design.kt`, `ReliefOrnament.kt`, `ArchitectureTest.kt`, `NeoThemeTest.kt`.
- Membawa Batch 1.4.36. Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.36
- Sheet Info & diagnostik tidak lagi terpotong: isi dipecah per halaman (tautan, aksi + paket terakhir, penjelasan tombol, lalu daftar log per halaman); lipatan "Penjelasan tombol" dan tombol "Tampilkan semua" diganti halaman.
- Berkas: `MainActivity.kt`.
- Membawa Batch 1.4.35. Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.35
- Tab Pengaturan, Utama, dan Pembaruan tidak lagi menggulir: isi selalu muat satu layar, dan bila terlalu tinggi (layar pendek atau font besar) otomatis mengecil rata.
- Berkas: `TabChrome.kt`, `MenuSheet.kt`.
- Membawa Batch 1.4.30, 1.4.33, dan 1.4.34 yang belum dilaporkan CI. Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.34
- Sheet menu bebas dari guliran vertikal: isi tiap halaman selalu muat, dan bila terlalu tinggi (font besar) otomatis mengecil rata, tidak lagi bergulir.
- Tata letak sheet dirapikan: handle, judul dengan penanda halaman berbentuk pil, garis tipis, isi dengan jarak lebih lega, dan titik halaman di kaki sheet (titik aktif memanjang).
- Berkas: `MenuSheet.kt`, `FitScaleTest.kt`.
- Membawa Batch 1.4.30 dan 1.4.33 yang belum dilaporkan CI. Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.33
- Tab Pembaruan kini langsung menampilkan hanya catatan update terkini ("Yang baru"), dengan tombol Update sekarang tepat di bawahnya. Tombol Lihat changelog dan tampilan seluruh changelog dihapus.
- Membatalkan Batch 1.4.31 (changelog berhalaman) dan 1.4.32 (kartu Paket log di Pengaturan): keduanya salah tafsir perintah.
- Berkas: `UpdateTab.kt`, `LatestChangelogTest.kt`.
- Membawa Batch 1.4.30. Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.30
- Laporan CI run 91 (Batch 1.4.29): build, 450 tes, ArchUnit, detekt, detekt typed LULUS; lint tanpa error (dua hint versi library, sengaja tak disentuh).
- Label bilah navigasi kini mengecil sendiri sampai muat lebar item (dulu terpotong di layar sempit atau font besar).
- SpotBugs: satu temuan pada panah menu (`MenuSheet.kt`) ditriase sebagai noise kompilator Compose, sama dengan panah seksi; filter diperluas ke berkas itu.
- Berkas: `TabChrome.kt`, `config/spotbugs/exclude.xml`.
- Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.29
- Sheet menu kini berhalaman, bukan menjalar ke bawah: isi yang penuh dibagi per halaman yang bisa digeser lewat isi, handle (pil + titik halaman), atau ketuk titik. Tinggi sheet tetap, jadi tidak lagi melompat saat dibuka.
- Riwayat: halaman 1 hasil terakhir + proses terbaru, lalu daftar proses per halaman (jumlah baris menyesuaikan tinggi layar dan ukuran font), lalu halaman Statistik. Jaga jadwal tetap jalan dan Info & diagnostik masing-masing dua halaman.
- Perbaikan temuan CI run 90: panjang baris detekt, lint ConfigurationScreenWidthHeight (lebar jendela kini dari WindowInfo), dan teks null di log alarm jaga.
- Berkas: `MenuSheet.kt`, `MainActivity.kt`, `Design.kt`, `KeepAliveAlarm.kt`, `FitScaleTest.kt`.
- Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.28
- Perbaikan CI run 210: build gagal kompilasi karena indikasi "tanpa riak" (`NoIndication`) belum mengimplementasikan `equals`/`hashCode` yang diwajibkan Compose. Ditambahkan; perilaku Batch 1.4.27 tak berubah.
- Berkas: `Design.kt`.
- Belum dijalankan di CI ulang dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.27
- Tanpa riak: efek ripple dimatikan di seluruh app (chip, tombol, baris, sakelar).
- Teks tanpa elipsis/klip/terbungkus yang dinamis: ukuran font mengikuti lebar layar (dpi tinggi atau tampilan besar = font mengecil secukupnya), dan teks satu baris (chip jadwal, nama berkas log, judul menu) mengecil sendiri sampai muat.
- Menu per sheet, bukan menjalar ke bawah: Jaga jadwal tetap jalan, Tampilan, Rapikan saat HP dinyalakan, Info & diagnostik, Atur jarak sendiri, dan Riwayat kini membuka sheet masing-masing.
- Berkas: `Design.kt`, `MainActivity.kt`, `MenuSheet.kt`, `FitScaleTest.kt`.
- Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`. Label bilah navigasi dan tab Pembaruan belum disentuh.

## Batch 1.4.26
- Baru: mekanisme anti-kill. Alarm jaga milik sistem (tahan proses dibunuh, tetap berbunyi di Doze/sleep) menghidupkan lagi layanan persisten dan notifikasinya; detak 15 menit, dan 3 detik sesudah LagFix digeser dari Recents.
- Dimatikan bersama sakelar layanan persisten; tanpa wake lock dan tanpa loop di proses app. Tidak menjamin 100%: Force stop menghapus alarm.
- Log mentah `LIFECYCLE keepAlive arm|fired|cancel` dan `onTaskRemoved` untuk bukti di perangkat.
- Berkas: `KeepAliveAlarm.kt`, `PersistentTrimService.kt`, `AndroidManifest.xml`, `KeepAliveAlarmTest.kt`.
- Belum dijalankan di CI dan belum dicoba di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.25
- Perbaikan CI run 207: tes `NeoThemeTest.fadeBy_scalesAlphaOnly` gagal karena toleransi alpha terlalu sempit (1e-4) untuk warna sRGB beralpha 8-bit (0,25 tersimpan 0,2510). Toleransi dilebarkan ke 1/255; kode aplikasi tidak berubah.
- Berkas: `NeoThemeTest.kt`.
- Belum dijalankan di CI ulang dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.24
- Mesin relief 3D bersama diganti penuh dengan "Modular 3D Relief Engine" (anti-kamuflase dark mode): bayangan lembut berjenjang dihapus, diganti pahatan padat tanpa blur untuk semua tema relief (Neo, Ember, Abyss, Forest, Desert).
- Timbul: ekstrusi berlapis ke kanan-bawah (kartu 5 dp, tombol/chip 3 dp, knob 2 dp) dengan garis kunci terang di ujung, bevel terang kiri-atas, tepi gelap kanan-bawah.
- Cekung: bayangan dalam padat dari kiri-atas, rongga gelap kiri-atas, bibir terang kanan-bawah. Bilah navigasi: parit pahat di tepi atas.
- Warna relief diturunkan otomatis dari palet tiap tema, jadi palet dan tata letak tidak berubah.
- Berkas: `NeoTheme.kt`, `ReliefOrnament.kt`, `NeoBake.kt`, `NeoThemeTest.kt`, `NeoBakeTest.kt`.
- Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.23
- Sakelar "Sembunyikan dari Recents": bila pengaman hapus-task sudah terbuka (HP sempat mematikan LagFix sesudah layarnya ditutup), muncul catatan yang menjelaskan bahwa penutupan layar otomatis dimatikan dan kartu tetap tersembunyi.
- Dicek tanpa perubahan: daftar berkas jurnal diagnostik memang tombol yang bisa diketuk (warna biru sudah benar).
- Berkas: `RecentsExclusion.kt`, `MainActivity.kt`, `SettingsCopy.kt`, `SettingsCopyTest.kt`.
- Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.22
- Lanjutan refactor UI berbahasa awam: sisa istilah teknis dibersihkan, tanpa perubahan perilaku.
- Dialog "Rapikan penyimpanan sekarang?" tidak lagi memakai kata fstrim (tetap menyebut TRIM, tanpa root, dan Shizuku).
- Dialog Tentang: kalimat pembuka tanpa "/fstrim".
- Riwayat: "Dipicu oleh" kini "Manual (dijalankan sendiri)" atau "Otomatis (sesuai jadwal)".
- Baris panduan "Buka setelan Autostart & baterai HP" dipendekkan supaya tidak membungkus.
- Berkas: `SettingsCopy.kt`, `MainActivity.kt`, `SettingsCopyTest.kt`.
- Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.21
- Baru: sakelar "Sembunyikan dari Recents" (exclude from recent apps) di Pengaturan, bagian "Jaga jadwal tetap jalan". Dikendalikan user sendiri.
- Perilaku: bila belum pernah disentuh, tetap mengikuti sakelar "Jaga LagFix tetap hidup" (user lama tak berubah); sesudah diatur, pilihan user menang, jadi bisa aktif tanpa penjaga atau mati walau penjaga aktif.
- Efek samping disebut di deskripsi: layar ditutup saat ditinggalkan, tab terakhir dipulihkan.
- Pengaman hapus-task (pemutus, tidak saat external/sibuk/multi-window) tidak diubah.
- Berkas: `Prefs.kt`, `RecentsExclusion.kt`, `MainViewModel.kt`, `MainActivity.kt`, `SettingsCopy.kt`, `RecentsExclusionTest.kt`, `SettingsCopyTest.kt`.
- Belum dijalankan di CI dan belum dicoba di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.20
- Penilaian mandiri rekaman 1.4.19: ditemukan 4 cacat desain, semuanya diperbaiki.
- Kartu Jadwal: jarak bawah ditambah supaya penggaris ornamen tidak menyentuh baris terakhir.
- Beranda: tombol utama kini "Rapikan sekarang", satu baris dan rata tengah (dulu membungkus dua baris, rata kiri).
- Kartu "Rapikan saat HP dinyalakan": kalimat status tidak lagi lebih besar dari penjelasan; tombol tanpa aksi (sudah aktif) disembunyikan.
- Pil lipat (Statistik dan grafik, Detail teknis, Log diagnostik, dst.): penanda buka/tutup memakai chevron gambar yang sama dengan baris seksi, bukan glif kecil.
- Berkas: `Design.kt`, `MainActivity.kt`, `HomeHero.kt`, `SettingsCopy.kt`, `SettingsCopyTest.kt`.
- Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.19
- Meneruskan resume point 1.4.18 (kandidat lanjutan dari penilaian rekaman): hanya teks dan format, tanpa perubahan layout/state.
- Subjudul kartu Jadwal dan Pembaruan diperpendek (<= 30 karakter) supaya tidak menyentuh ornamen kanan-atas.
- Teks yang membungkus di Pengaturan diringkas: status baterai, pil panduan, dan penjelasan sakelar "Jaga LagFix tetap hidup" (efek samping notifikasi tetap dan tak tampil di Recents tetap disebut).
- Riwayat: baris teknis "630ms exit=0 PersistableBundle[{}]" menjadi "630 ms"; kode keluar bukan 0 dan pesan galat tetap tampil apa adanya.
- Berkas: `SettingsCopy.kt`, `MainActivity.kt`, `UpdateTab.kt`, `SettingsCopyTest.kt`.
- Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.18
- Penilaian rekaman perangkat (build v1.0.200 = layout 1.4.17): layout kartu berjalan seperti dirancang. Dua cacat terlihat: penanda buka/tutup baris terlalu kecil (tertutup ornamen di baris pertama) dan penggaris ornamen dasar kartu menimpa teks baris terakhir.
- Perbaikan: `SectionChevron` (chevron digambar, lebih besar, warna aksen) menggantikan glif ▾/▴; `FoldCardPadding` (padding bawah `lg`) untuk kartu Riwayat dan "Pengaturan lain".
- Berkas: `Design.kt`, `MainActivity.kt`.
- Belum dijalankan di CI dan belum dilihat di perangkat.

## Batch 1.4.17
- Permintaan user: kartu yang bertumpuk dan bergulir ke bawah terlalu ramai dan memusingkan bagi user awam. Akar: tiap tab menumpuk kartu yang semuanya terbuka (Utama 3, Pengaturan 5, Pembaruan 2).
- Perbaikan: Utama 3 -> 2 kartu (Riwayat = satu baris lipat, Statistik = lipatan di dalamnya); Pengaturan 5 -> 2 kartu (Jadwal + "Pengaturan lain" berisi empat baris lipat, hanya satu terbuka sekaligus, ringkasan satu baris tiap judul, "Atur jarak sendiri" terlipat kecuali jarak kustom/mode sangat sering aktif); Pembaruan 2 -> 1 kartu. Isi, callback, dan Prefs tidak berubah.
- Berkas: `MainActivity.kt`, `Design.kt` (`CollapsibleSection`, `ThemePickerContent`), `UpdateTab.kt`, `SettingsCopy.kt` (logika murni baris lipat), `SettingsCopyTest.kt` (+6 tes).
- Belum dijalankan di CI dan belum dilihat di perangkat.

## Batch 1.4.16
- Laporan user: tab Pengaturan 1.4.15 tanpa teks terbungkus/ellipsis; lanjut refactor UI. Akar: teks di luar app (widget, tile, toast, notifikasi) masih menyebut fstrim, "Bersih", "Jalankan", dan "layanan persisten".
- Perbaikan (hanya `strings.xml`): widget "Rapikan Sekarang"/"Rapikan", status "Rapi ✓" dan "Menunggu Shizuku"; tile "Jaga LagFix"; toast "Penyimpanan berhasil dirapikan" dan "Gagal merapikan penyimpanan: ..."; saluran dan teks notifikasi "Penjaga LagFix" tanpa istilah fstrim. Panjang teks status widget tidak melebihi teks lama.
- Berkas: `strings.xml`, `StringsResourceTest.kt` (baru, 4 tes: argumen format, apostrof, lebar status/tombol widget).
- Belum dijalankan di CI dan belum dilihat di perangkat.

## Batch 1.4.15
- Permintaan user: lanjut refactor UI (lanjutan 1.4.14: lebih premium dan lebih bisa diterima user awam). Akar: tab Pengaturan masih memakai istilah teknis (fstrim, interval radikal, WorkManager, Doze, layanan latar depan persisten, nama setting sistem dan "1 ms" di kartu boot).
- Perbaikan (teks saja; callback, Prefs, jadwal, dan alur Shizuku tak berubah): kartu Jadwal ("Seberapa sering", "Mode sangat sering", snackbar "Jadwal diubah: tiap ..."), kartu "Jaga jadwal tetap jalan" (sakelar "Jaga LagFix tetap hidup", status baterai dan peringatan lebih ringkas), kartu "Rapikan saat HP dinyalakan" (nama setting dan nilai mentah dipindah ke lipatan "Detail teknis"; baris status dan tombol berbahasa sehari-hari), dialog Tentang. Helper baru `SettingsCopy.kt`.
- Berkas: `MainActivity.kt`, `SettingsCopy.kt` (baru), `SettingsCopyTest.kt` (baru, 6 tes), `ArchitectureTest.kt`.
- Belum dijalankan di CI dan belum dilihat di perangkat.

## Batch 1.4.14
- Permintaan user: refactor UI agar lebih premium dan lebih bisa diterima user awam. Akar: kartu utama dan Riwayat memakai istilah teknis, tanpa urutan persiapan, dan hasil terakhir tersembunyi di bawah.
- Perbaikan (tampilan saja; callback dan alur Shizuku tak berubah): kartu utama berbahasa sehari-hari (tombol "Rapikan penyimpanan sekarang"), langkah persiapan 1-2-3 selama Shizuku belum siap, baris "Terakhir berhasil · 5 menit lalu", halo tipis di lencana status. Riwayat: kalimat pendek berwarna status + detail teknis di baris kedua. Dialog konfirmasi dan toast hasil ikut diperhalus. Helper baru `formatAgo`.
- Berkas: `HomeHero.kt`, `MainActivity.kt`, `TimeFormat.kt`, `strings.xml`, `TimeFormatTest.kt` (+2 tes), `HomeHeroTest.kt` (baru, 3 tes).
- Belum dijalankan di CI dan belum dilihat di perangkat.

## Batch 1.4.13
- Permintaan user: pulihkan tab terakhir yang diakses. Akar: `LeaveGuard` menghapus task saat user pergi sehingga state tersimpan pager hilang dan app selalu dibuka di tab Utama.
- Perbaikan: tab yang sudah diam (`settledPage`) disimpan ke `Prefs.lastTab`; `HomeScreen` membukanya lagi lewat `rememberPagerState(initialPage = restoredTab(...))` (indeks di luar rentang = Utama). State tersimpan (rotasi/proses dimatikan) tetap didahulukan. Catatan layanan persisten di Pengaturan disesuaikan.
- Berkas: `Prefs.kt`, `TabChrome.kt`, `MainActivity.kt`, `PrefsTest.kt` (+2 tes), `TabChromeTest.kt` (+2 tes).
- Belum dijalankan di CI dan belum diuji di perangkat.

## Batch 1.4.12
- User menguji 1.4.11 di perangkat (build 194): perbaikan progres/hasil paket dan tombol Bagikan/Salin VERIFIED; log 11:00 menunjukkan pengambilan paket selamat dari buka-ulang app.
- CI run 73 (1.4.11): 393 tes, ArchUnit, detekt, lint hijau; sisa detektDebug 1 (`NullableToStringCall` `MainActivity.kt:892`) dan SpotBugs 2 (`SnapshotRunner.kt:73`). Perbaikan: `pkg.rawName.orEmpty()`; penanda pengumuman `SnapshotRunner` kini `AtomicLong` (atomik, perilaku sama).
- Berkas: `MainActivity.kt`, `SnapshotRunner.kt`.
- Belum dijalankan di CI.

## Batch 1.4.11
- Laporan user (rekaman 10:49 + paket 10:47, build 193): toast "Snapshot GAGAL: ... masih berjalan" tiap ketukan, tombol Bagikan/Salin tak muncul, tak ada tanda progres/selesai saat mengumpulkan logcat.
- Akar: Back di tengah pengambilan menghancurkan Activity; hasil di scope Compose terbuang (berkas tetap ditulis tetapi tombol/`Prefs.lastPackage` tak terisi) dan Activity baru tak tahu pengambilan masih berjalan.
- Perbaikan: `SnapshotRunner` (tingkat proses) menjalankan pengambilan, mengisi `Prefs.lastPackage` sendiri, dan mengekspos progres/hasil; UI menampilkan label "Mengambil…", bar progres, tahap 1/3-3/3, jam mulai, perkiraan 1-2 menit; hasil diumumkan sekali (juga bila selesai saat layar ditinggalkan); ketukan saat berjalan kini pesan "masih berjalan", bukan GAGAL.
- Berkas: `SnapshotRunner.kt` (baru), `LogcatSnapshot.kt`, `MainActivity.kt`, `ArchitectureTest.kt`, `SnapshotRunnerTest.kt` (baru, 3 tes).
- Belum dijalankan di CI dan belum diuji di perangkat.

## Batch 1.4.10
- Laporan user: "Bagikan paket" membuka percakapan baru dan app keluar sehingga tombol "Salin temuan"/"Bagikan paket" hangus (logcat harus dikumpulkan ulang).
- Akar: `lastPackage` hanya `remember`, dan Bagikan memakai `startActivity` biasa sehingga `LeaveGuard` menghapus task. Perbaikan: hasil paket terakhir disimpan di `Prefs.lastPackage` (bertahan antar sesi/penghapusan task), Bagikan memakai `startExternal`, UI menampilkan "Paket terakhir: <nama berkas>".
- Percakapan baru di app penerima adalah perilaku app itu, tidak bisa diubah dari LagFix; alur percakapan berjalan: Salin temuan lalu tempel, lampirkan berkas lewat "+" di chat.
- Bukti 1.4.9 di perangkat: `umur=` notifikasi kini sama dengan umur proses (167 dtk).
- Berkas: `Prefs.kt`, `MainActivity.kt`, `PrefsTest.kt` (+3 tes).
- Belum dijalankan di CI dan belum diuji di perangkat.

## Batch 1.4.9
- Perintah user: "beresin temuan dan lanjutkan resume point!!" atas laporan CI run 70 (Batch 1.4.8) dan paket log perangkat 2026-12-06 05:35 (build 191).
- CI: sisa 1 temuan detekt (`DestructuringDeclarationWithTooManyEntries`, `LogDiagnosis.kt:107` `stampSeconds`) diperbaiki tanpa destructuring; hasil identik, ditambah tes `stampSeconds_combinesAllFiveFields`. Lain-lain run 70 hijau (386 tes, ArchUnit, SpotBugs, lint 0 error); hint compose-bom 2026.12.00 sengaja tidak diubah.
- Perangkat: diagnosis 1.4.8 terbukti benar pada log nyata (3 salah-positif hilang; 37 dari 37 baris E/F yang menyebut LagFix = derau instal; tanpa FATAL/ANR; kill hanya karena instal ulang).
- Cacat nyata dari bukti: `umur=` notifikasi di status sisi-app dihitung dari awal pengambilan (8 dtk) padahal dibaca ~67 dtk kemudian; kini dihitung saat dibaca.
- Skrip laporan CI: `BATCH_PROJECT_STATE` kini terbaca dari `[RESUME POINT] Batch x.y.z` (sebelumnya selalu `n/a`).
- Berkas: `LogDiagnosis.kt`, `LogcatSnapshot.kt`, `LogDiagnosisTest.kt`, `laporan-untuk-claude.sh`.
- Belum dijalankan di CI dan belum diuji di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.8
- Perintah user: "beresin temuan dan lanjutkan resume point!!" atas laporan CI run 69 dan paket log perangkat 2026-12-06 (build 190).
- CI: detekt di `LogDiagnosis.kt` (2 ComplexCondition, 2 ReturnCount), 2 NullableToStringCall (`k.last`, `versionName`), lint UseKtx (`Uri.parse` -> `toUri()`). Hint compose-bom 2026.12.00 sengaja tidak diubah.
- Diagnosis lebih akurat (3 salah-positif dari log nyata): kill dihitung hanya dari baris penyebab (`diedResults` di APP_START dan instal ulang `installPackageLI` tak lagi dianggap kill), E/F derau instal/vendor (dex2oat, InputDispatcher, TABE, phonemaster, perfctl) tak dihitung, jejak fstrim tak lagi memakai judul jendela app (`VRI[fstrim]`) atau paket lain berakhiran fstrim dan mengutamakan penanda jalannya fstrim (`vold: idle maintenance`).
- Alasan proses berakhir 14/15/16 kini bernama (FREEZER, PACKAGE_STATE_CHANGE, PACKAGE_UPDATED); temuan INFO merinci alasan.
- Berkas: `LogDiagnosis.kt`, `LogcatSnapshot.kt`, `MainActivity.kt`, `LogDiagnosisTest.kt`, `LogLineTeeTest.kt`.
- Belum dijalankan di CI dan belum diuji di perangkat; aturan baru hanya disimulasikan pada log nyata; sandbox tanpa `kotlinc`.

## Batch 1.4.7
- Perintah user: restrukturisasi pengumpulan/diagnostik logcat agar lebih actionable, mudah dipakai, dan andal.
- Actionable: bagian pertama paket log kini `=== diagnosis ===` (jendela waktu logcat, temuan KRITIS/CEK/INFO dengan aksi, bukti crash/ANR/error/proses mati/fstrim, cara pakai). Dibangun lewat pemindai aliran yang menumpang dump yang sama (tanpa pass logcat baru, byte dump tak berubah).
- Mudah dipakai: setelah paket jadi, layar menampilkan ringkasan temuan, tombol "Bagikan paket" dan "Salin temuan".
- Andal: bila ekor logcat gagal ditulis, berkas "hanya kepala" tetap tersimpan; galat tak terduga di ringkasan tidak lagi menggagalkan seluruh paket.
- Aturan lama tetap: satu berkas teks mentah, tanpa zip, logcat mentah di akhir, anggaran 24 MB.
- Berkas: `LogcatSnapshot.kt`, `LogDiagnosis.kt` (baru), `MainActivity.kt`, `ArchitectureTest.kt`, `LogDiagnosisTest.kt` (baru).
- Belum dijalankan di CI dan belum diuji di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.6
- Laporan user: "not enough. sekalian terapkan relief pada tema yang belum terdampak!!". Punggungan 1.4.5 masih terbaca sebagai goresan pensil karena halo gelap simetris.
- Relief diperkuat di `drawRidges`: bayangan jatuh lebih tegas ke kanan-bawah, bayangan lembah rapat, tepi terang tipis di sisi kiri-atas, badan punggungan sedikit terangkat (4% dan 7% menuju putih), lebar x1,35. Angkatan terang dibatasi supaya teks redup tetap >= 4,5 (AA) di enam tema.
- NEO dan GLASS (tema yang belum terdampak) kini punya relief kartu: NEO = kipas art-deco, GLASS = kisi etsa kristal; satu sprite per kartu, berkas baru `ReliefOrnament.kt`.
- Desert: tick skala dipertipis (1,7 -> 1,25 dp) supaya tak menyatu dengan bayangan yang lebih tegas.
- Perbaikan galat kompilasi 1.4.5: kelas bersarang `Ridge` di `ForestPainter` menutupi `Ridge` bersama; diganti `Treeline`.
- Berkas: `NeoBake.kt`, `ReliefOrnament.kt` (baru), `NeoTheme.kt`, `Design.kt`, `DesertTheme.kt`, `ForestTheme.kt`, `EngravingTest.kt`, `ArchitectureTest.kt`.
- Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`.

## Batch 1.4.5
- Laporan user: "ukiran masih kurang timbul!!". Guratan 1.4.4 hanya garis gelap datar.
- Ornamen kartu Ember, Abyssal Teal, Desert Titanium, dan Midnight Forest kini berupa punggungan timbul: halo gelap lebar di sekeliling, bayangan jatuh bergeser ke kanan-bawah (cahaya dari kiri-atas, sama dgn bevel pelat), dan punggungan berwarna pelat terang tema. Diterapkan pada retak dan ranting Ember, cincin dan jari sonar Abyss, kontur dan skala ukur Desert, tangkai dan sambungan rasi Forest.
- Sisi terang sengaja tidak diperkuat: dihitung, alpha terang yang masih menjaga teks redup lolos AA hanya 0,09-0,14 (kontras ke pelat <= ~1,5), jadi relief bertumpu pada halo dan bayangan gelap, yang justru menaikkan kontras teks terang.
- Berkas: `NeoBake.kt` (helper bersama `drawRidges`), `EmberTheme.kt`, `AbyssTheme.kt`, `DesertTheme.kt`, `ForestTheme.kt`. Nol draw call baru (semua dibake di bitmap sprite).
- Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`. Pratinjau render PIL hanya untuk Ember.

## Batch 1.4.4
- Laporan user: "ciri khas ornamen setiap tema gak kelihatan. karena kehalang kartu diatas nya!!". Penyebab (dari kode): kartu opak memenuhi layar (margin 16 dp, sela 12 dp), jadi ornamen latar nyaris tak terlihat; ornamen di kartu hanya garis terang tipis (alpha 0,06-0,20, kontras ~1,1 terhadap pelat).
- Ornamen kartu Ember, Abyssal Teal, Desert Titanium, dan Midnight Forest kini berupa ukiran: setiap garis ornamen (retak dan ranting Ember, cincin dan jari sonar Abyss, kontur dan skala ukur Desert, tangkai/daun/rasi Forest) diberi guratan gelap (tinta bayangan tema, alpha 0,70) tepat di bawah garis terang lamanya. Guratan gelap hanya menggelapkan latar teks terang, jadi kontras teks naik; garis terang lama tidak diubah.
- Sprite pojok kartu diperbesar: Ember 84 -> 112 dp, Abyss 64 -> 96 dp, Desert dune 84 -> 112 dp, Forest fern 84 -> 112 dp. Tanpa draw call baru (guratan dibake di bitmap sprite yang sama).
- Berkas: `EmberTheme.kt`, `AbyssTheme.kt`, `DesertTheme.kt`, `ForestTheme.kt`, `EngravingTest.kt` (baru, 3 tes: guratan terlihat di kedua ujung pelat >= 1,45, tidak merugikan teks terang, kekuatan seragam 0,70).
- Belum dijalankan di CI dan belum dilihat di perangkat; sandbox tanpa `kotlinc`. Kontras dicek dgn skrip yang membaca konstanta sumber Kotlin.

## Batch 1.4.3
- Perintah user: "lampirkan opsi untuk tema selanjutnya" (ZIP 1.4.2 + paket log perangkat), lalu memilih opsi 1 (Ember Basalt) "beserta tuning GPU nya".
- Tema ke-6 "Ember Basalt" (gelap saja) di Pengaturan > Tampilan: pelat basalt cokelat-arang berelief timbul (mesin Neo yang sama), aksen bara jingga, tombol tonal slate-biru, bentuk tegas 6-24 dp, judul bertracking rapat.
- Ornamen statis (dibake sekali, tanpa blur/shader/animasi): latar basalt dengan cahaya lava dari bawah, tiga rekahan magma, dan percikan bara; kartu dengan SATU sprite rekahan yang merambat dari sudut kanan-atas (empat retak, dua ranting, ujung terpanjang = bara), satu bingkai hairline, kilau sisi atas.
- Tuning GPU: kartu Abyssal Teal turun dari 2 sprite ke 1 (kolom gelembung kanan-atas dicabut; sonar + ping coral tetap, gelembung tetap di latar); latar Abyss dan Ember digambar dgn `BlendMode.Src` (bitmap latar buram penuh, tanpa pencampuran). Dasar: paket log perangkat (build 185): gpu rata-rata Abyss 120 Hz 17,3 ms = tertinggi dari 21 sesi `frame_metrics`; variasi antar sesi tema yang sama sampai ~2,2x, jadi efeknya belum terbukti dan diukur lewat paket log berikutnya.
- Berkas: `EmberTheme.kt` (baru), `AbyssTheme.kt` (tuning), `Design.kt` (+enum dan cabang tema), `ArchitectureTest.kt` (`UI_FILES`), `EmberThemeTest.kt` (baru, 15 tes: pilihan tema, kontras WCAG termasuk skenario ornamen terburuk, skin, geometri murni, anggaran sprite per kartu).
- Belum dijalankan di CI dan belum teramati di perangkat; sandbox tanpa `kotlinc`. Palet dan geometri dicek dgn skrip yang membaca konstanta sumber Kotlin dan memakai rumus yang sama seperti tes.

## Batch 1.4.2
- Perintah user: memilih opsi 3 (Abyssal Teal) dari inspirasi tema; laporan CI run 63 membuktikan 1.4.1 hijau (313 tes, SpotBugs 0, lint 0 error).
- Tema ke-5 "Abyssal Teal" (gelap saja) di Pengaturan > Tampilan: pelat navy-teal berelief timbul (mesin Neo yang sama dgn Forest/Desert), aksen biolumin teal, tombol tonal coral lembut, bentuk bulat 8-34 dp, judul bertracking lebar.
- Ornamen statis (dibake sekali, tanpa blur/shader/animasi): latar kolom air dengan tiga berkas cahaya miring, cincin kaustik, salju-laut, dan gelembung; kartu dengan kolom gelembung naik, sonar bercincin dengan ping coral, bingkai ganda, kilau sisi atas.
- Berkas: `AbyssTheme.kt` (baru), `Design.kt` (+enum dan cabang tema), `ArchitectureTest.kt` (`UI_FILES`), `AbyssThemeTest.kt` (baru, 17 tes: pilihan tema, kontras WCAG termasuk skenario ornamen terburuk, skin, geometri murni).
- Belum dijalankan di CI (kompilasi, tes, detekt, lint, ArchUnit, SpotBugs) dan belum teramati di perangkat; sandbox tanpa `kotlinc`. Palet dan geometri dicek dgn rumus yang sama seperti tes.

## Batch 1.4.1
- Perintah user (ZIP 1.4.0; laporan CI run 62): "beresin temuan spotbugs".
- SpotBugs `MS_EXPOSE_REP` (`TAB_TITLES`): diperbaiki di kode. Daftar judul tab jadi `private` di `TabChrome.kt` (tanpa getter statis publik) dan dibaca lewat `tabTitle(index)`; judul bilah atas di `MainActivity.kt` memanggil `tabTitle(pagerState.currentPage)`. Judul dan urutannya tidak berubah.
- SpotBugs `NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE` x4 (`TabChrome.kt` 3, `UpdateTab.kt` 1): disaring di `config/spotbugs/exclude.xml`, kode tidak diubah. Blok yang sudah ada untuk `MainActivity`/`Design`/`NeoTheme` diperluas ke `TabChrome` dan `UpdateTab`; bukti per titik dari sumber ada di komentar blok (pola `remember`/`rememberSaveable`/`pointerInput` hasil kompilator Compose, tanpa `!!`, satu-satunya lokal nullable selalu dicek). Pencocokan bytecode belum dilakukan.
- Lint (ikut di laporan yang sama, baru sejak 1.4.0): error `ModifierParameter` pada `NavIndicator`; parameter `surface` diganti nama jadi `modifier`, perilaku tidak berubah.
- Tes: `TabChromeTest.tabConstants_areConsistent` memakai `tabTitle`; jumlah judul = `TAB_COUNT` tetap dijaga (indeks `TAB_COUNT` harus melempar). Total tetap 313 tes.
- Bukti: CI run 62 (Batch 1.4.0; commit a817c8d; 313 tes): kompilasi lulus, kompilator 0 peringatan, ArchUnit 7/0, detekt 0, typed 0, assembleDebug lulus; lint 1 error; SpotBugs 5 temuan (rincian: `docs/archive/PROJECT_STATE_batch-1.4.0.md`).
- Belum dijalankan di CI (kompilasi, 313 tes, detekt biasa/typed, lint, ArchUnit, SpotBugs) dan belum teramati di perangkat. Sandbox tanpa `kotlinc` dan Google Maven tak terjangkau: hanya keseimbangan kurung, panjang baris, sisa referensi `TAB_TITLES`, dan validitas XML filter yang diperiksa.

## Batch 1.4.0
- Perintah user (video contoh 364673.mp4, kode 1.3.9): "bisalah navbar dikasih efek depth Neumorphism. lalu amati, tiru, modifikasi sesuai contoh video".
- Bilah navigasi bawah jadi kapsul melayang (margin 12 dp; tinggi isi tetap 48 dp, + jarak atas 4 dp untuk bayangan). Tema Neumorphism, Midnight Forest, dan Desert Titanium: kapsul = pelat timbul, indikator tab terpilih = sumur cekung (mesin relief Neo yang sama dengan kartu dan chip); tema Glass: kapsul translusen bergaris tepi tipis, tanpa relief.
- Meniru video: satu indikator mengelilingi ikon + label, meluncur mengikuti geseran halaman dan ketukan, melar di antara dua tab (maks 1,35x); ikon + label terpilih berwarna aksen tema dan warnanya beralih mulus mengikuti indikator; kapsul membesar 4% saat disentuh; geser jari di atas kapsul memindahkan tab.
- Dibuang dari bilah: ripple pil, garis tepi atas selebar layar, pil 48x24 dp.
- Tes: `TabChromeTest` 7 -> 11 (ikon + label muat di indikator, skala sentuh, `tabOverlap`, `indicatorStretch`, `tabIndexAt`); total 313 tes.
- Bukti: CI run 61 (Batch 1.3.9; commit afc012e; 309 tes): semua exit Gradle 0, kompilator 0 peringatan, ArchUnit 7/0, detekt 0, typed 0, assembleDebug lulus; lint hanya hint `compose-bom`; SpotBugs 2 temuan lama.
- Belum dijalankan di CI (kompilasi, 313 tes, detekt biasa/typed, lint, ArchUnit, SpotBugs) dan belum teramati di perangkat. Sandbox tanpa `kotlinc` dan Google Maven tak terjangkau: hanya keseimbangan kurung, impor tak terpakai, dan panjang baris yang diperiksa.

## Batch 1.3.9
- Perintah user (rekaman layar 364666.mp4, kode 1.3.8): "masih bisa dibikin lebih slim lagi. dan sekalian tambahkan mekanisme slider antar tab". Dari rekaman 1.3.8: bilah bawah 72 dp (56 dp + inset gestur), pil 56x28 dp.
- Lebih ramping: isi bilah navigasi bawah 56 -> 48 dp (`NAV_BAR_HEIGHT`, tetap sama dengan batas area sentuh), bilah judul 48 -> 40 dp (`TOP_BAR_HEIGHT`), pil 56x28 -> 48x24 dp, ikon 24 -> 20 dp, label `labelMedium` -> `labelSmall` tanpa jarak atas (pil 24 + label 16 = 40 dp di bilah 48 dp). Hasil: bilah bawah ~72 -> ~64 dp, bilah judul 48 -> 40 dp; isi bertambah ~16 dp. Warna, garis tepi, semantik tab dan titik penanda Pembaruan tak berubah.
- Slider antar tab: geser kiri/kanan kini menggerakkan halaman mengikuti jari lalu menempel ke tab terdekat (`HorizontalPager` dalam `LagTabPager`, `TabChrome.kt`); dulu tab baru berganti (fade) hanya setelah jari lepas dan melewati ambang 72 dp. Ketuk bilah bawah menggeser halaman 300 ms (melintasi tab di antara untuk Utama <-> Pembaruan). Judul bilah atas dan item terpilih mengikuti halaman terdekat. Tab tetangga dikomposisi lebih dulu (`beyondViewportPageCount = 1`) supaya komposisi berat tak jatuh di tengah geseran. Gulir vertikal dan kolom teks mendahului geser horizontal lewat nested scroll bawaan pager.
- Perubahan perilaku: posisi gulir tiap tab kini bertahan saat pindah tab (dulu kembali ke atas); tak ada lagi pemblokir sentuhan selama transisi.
- Dihapus: fade manual v76 (`tabAlphas`, `tabComposed`, `transitioning`), gestur `detectHorizontalDragGestures` v77, `swipeTargetTab`, `SWIPE_THRESHOLD`, `LagMotion.TAB_OUT_MS`/`TAB_IN_MS` (diganti `TAB_SLIDE_MS`).
- Tes: `TabChromeTest` 9 -> 7 (4 tes aturan geser dihapus; +2: pil dan label muat di bilah, gerak tab <= 300 ms; tes tinggi bilah dinaikkan ke batas 1.3.9); total 309 tes.
- Bukti: CI run 60 (Batch 1.3.8; penanda batch laporan = n/a, tetapi 311 tes cocok): semua exit Gradle 0, kompilator 0 peringatan, 311 tes lulus, ArchUnit 7/0, detekt 0, typed 0, assembleDebug lulus; lint hanya hint `compose-bom` 2026.12.00; SpotBugs 2 temuan lama (`TAB_TITLES`, `UpdateTab.kt:89`) tak disentuh.
- Belum dijalankan di CI (kompilasi API pager, 309 tes, detekt biasa/typed, lint, ArchUnit, SpotBugs) dan belum teramati di perangkat. Sandbox tanpa `kotlinc` dan Google Maven tak terjangkau: hanya keseimbangan kurung, impor tak terpakai, dan panjang baris yang diperiksa.

## Batch 1.3.8
- Laporan user (rekaman layar 364664.mp4, kode 1.3.7): "navigation bar terlalu fat, tidak slim kebawah. begitupun dengan header sama aja!!". Dari rekaman (~2 px per dp): bilah navigasi ~96 dp (80 dp bawaan `NavigationBar` M3 + inset gestur) dan bilah judul 64 dp (bawaan `TopAppBar` M3).
- Bilah navigasi bawah: `NavigationBar`/`NavigationBarItem` diganti `LagNavBar` (`TabChrome.kt`): isi 56 dp (`NAV_BAR_HEIGHT`) + inset gestur, ikon dalam pil 56x28 dp, label tepat di bawahnya. Wadah, garis tepi atas, warna, semantik tab (`Role.Tab`) dan titik penanda Pembaruan tak berubah; pil dan ripple di lapisan terpisah supaya titik penanda tak terpotong.
- Bilah judul: `TopAppBar(expandedHeight = TOP_BAR_HEIGHT)` 48 dp (dulu 64 dp).
- Hasil: bilah bawah ~96 -> ~72 dp, bilah judul 64 -> 48 dp; area isi bertambah ~40 dp.
- Tes: `TabChromeTest` +1 (tinggi bilah lebih kecil dari bawaan M3 dan >= batas area sentuh); total 311 tes.
- Bukti: CI run 59 (Batch 1.3.7; penanda batch laporan = n/a, tetapi 310 tes dan berkas `UpdateTab.kt` cocok): semua exit Gradle 0, 310 tes lulus, ArchUnit 7/0, detekt 0, typed 0, assembleDebug lulus. SpotBugs 2 temuan baru di 1.3.7 (`MS_EXPOSE_REP` `TAB_TITLES`, `NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE` `UpdateTab.kt:89`) belum ditriase, sengaja tak disentuh di batch ini.
- Belum dijalankan di CI (kompilasi penuh, 311 tes, detekt biasa/typed, lint, ArchUnit, SpotBugs) dan belum teramati di perangkat. Sandbox tanpa `kotlinc`: hanya keseimbangan kurung, impor tak terpakai, dan panjang baris yang diperiksa.

## Batch 1.3.7
- Laporan user (rekaman layar 364657.mp4, tema Desert Titanium): "tema nya agak mid", "ada kliping dibagian atas bawah", dan "tambahkan tab ke-3 khusus update biar hierarchy app jelas dan profesional".
- Kliping: isi tab yang digulir terpotong keras di tepi bawah bilah judul (transparan) dan tepi atas bilah navigasi (translusen), sehingga baris teks terbelah di tengah. `TabChrome.kt`: `Modifier.lagEdgeFade(scroll)` memudarkan tepi atas dan bawah ke transparan (lapisan `Offscreen` + `DstIn`), hanya bila ada isi tersembunyi di sisi itu (tak ada pudar atas di puncak, tak ada pudar bawah di dasar atau bila isi muat). `rememberScrollState` per tab dihoist di `HomeScreen`. Berlaku untuk keempat tema.
- Tab ke-3 "Pembaruan" (`UpdateTab.kt`): kartu "Versi terpasang" (versi + nama paket) lalu kartu Pembaruan; `UpdateCard` dipindah dari `MainActivity.kt` apa adanya (keadaan, callback, teks sama), aksi "Cek pembaruan" jadi tombol primer di sini, tautan "Unduh rilis terbaru" pindah dari Pengaturan > Info & diagnostik ke bawah kartu ini. Tab Utama kini hanya operasi (tanpa kartu Pembaruan dan label versi). Bilah navigasi 3 item (ikon baru `ic_nav_update`) dengan titik penanda bila hasil cek terakhir = rilis tersedia. Geser horizontal lintas 3 tab lewat `swipeTargetTab` (murni); transisi tab digeneralisasi ke `TAB_COUNT`. Indeks tab 0 (Utama) dan 1 (Pengaturan) tidak berubah.
- Tema Desert Titanium (nilai warna saja; mesin, ornamen, geometri tak berubah): tombol utama = es terang berteks gelap (dulu teal kusam), tonal = pasir-titanium lebih hangat dan terang (dulu cokelat gelap), langit lebih dalam dan kebiruan, pelat sedikit lebih hangat dan terang (kontras pelat-langit 1,57 menjadi 1,78), chip dan switch senada. Kontras teks tombol 6,2 sampai 11 (batas 4,5), dihitung di harness sandbox dengan rumus `DesertThemeTest`.
- Perbaikan detekt (CI run 58, `ReturnCount` `Design.kt:288`, biasa dan typed): `GlassCard` jadi satu `when` tanpa `return`; isi tema Glass dipindah apa adanya ke `GlassPlate`.
- Tes: `TabChromeTest` +8 (konstanta tab, aturan geser, pudar tepi atas/bawah, kasus isi muat dan belum diukur); total 310 tes. `ArchitectureTest`: `TabChrome` dan `UpdateTab` masuk `UI_FILES`.
- Bukti: CI run 58 (commit ae98262; penanda batch laporan = n/a, tetapi 302 tes dan 3 `return` di `GlassCard` cocok dgn kode 1.3.6): kompilasi 0 peringatan, 302 tes lulus, ArchUnit 7/0, SpotBugs 0, assembleDebug lulus; satu-satunya temuan = `ReturnCount` di atas; lint hanya hint `compose-bom` 2026.12.00 (sengaja tak disentuh).
- Belum dijalankan di CI (kompilasi penuh, 310 tes, detekt biasa/typed, lint, ArchUnit, SpotBugs) dan belum teramati di perangkat: tampilan Desert baru, pudar tepi, tab Pembaruan, biaya lapisan `Offscreen`. Sandbox tanpa `kotlinc`: hanya keseimbangan kurung, impor tak terpakai, panjang baris, dan harness kontras warna yang diperiksa.

## Batch 1.3.6
- Perbaikan tes (CI run 178, Batch 1.3.5: 302 tes, 2 gagal, keduanya bug tes; produksi tak diubah): `DesertThemeTest.accentIsCold_bodyIsWarm` memakai `assertSame` pada `Color` (value class, kotak berbeda tiap pemanggilan) -> `assertEquals`; `diamond_isSymmetricAroundCenter` salah menghitung jumlah y simetris (20 -> 40 = 2 x pusat y 20).
- Belum dijalankan di CI untuk 1.3.6 (302 tes, detekt biasa/typed, lint, ArchUnit, SpotBugs).

## Batch 1.3.5
- Perbaikan: SpotBugs `SA_FIELD_SELF_COMPUTATION` `NeoBake.kt:0 [NeoSurfaceBaker.$stable]` (CI run 56, satu-satunya temuan tersisa) = false positive terbukti dengan eksklusi (`$stable` tak pernah disebut di `app/src`; field sintetis plugin Compose) -> disaring sempit (pattern + field `$stable`) di `config/spotbugs/exclude.xml`. Hint lint `compose-bom` 2026.12.00 sengaja ditunda ke batch sendiri.
- Tema baru **Desert Titanium** (Pengaturan > Tampilan, dark only): pelat titanium pasir berelief Neo, aksen dingin biru-es (primer) dan baja-es (tersier), pasir hangat sebagai sekunder; ornamen STATIS: langit malam dengan piringan jam es, tiga lapis bukit pasir berpita riak angin, kartu berkontur bukit pasir + skala ukur berpenanda es + baut segi enam di dua sudut, bingkai ganda hairline, kilau sisi atas. Dibake sekali (latar 1 `drawImage`, kartu 2 sprite); tanpa blur/shader/animasi/dependency/font baru.
- Tes: `DesertThemeTest` +17 (pilihan tema, kontras WCAG termasuk skenario terburuk ornamen, aksen dingin vs badan hangat, tinta, skin, geometri murni); total 302 tes.
- Bukti: CI run 56 (Batch 1.3.4): kompilasi, 285 tes, ArchUnit 7/0, detekt 0, typed 0, lint 0 error, APK debug lulus. Paket log perangkat 20261204_094152: tanpa FATAL/ANR/OOM dan tanpa log E/W bertag LagFix.
- Belum dijalankan di CI (kompilasi penuh, detekt biasa/typed, lint, ArchUnit, SpotBugs, 302 tes) dan belum teramati di perangkat. Sandbox: geometri murni dikompilasi (kotlinc 2.4.10) dan harness lulus.

## Batch 1.3.4
- Perbaikan: `LogTailSpool` tak lagi mengabaikan hasil `File.delete()`/`File.mkdirs()` (SpotBugs `RV_RETURN_VALUE_IGNORED_BAD_PRACTICE` x3, CI run 53 dan 54). Berkas sementara spool yang gagal dihapus dihitung di `deleteFailures` (bukan tertinggal diam-diam di `cacheDir`), dan direktori spool yang tak bisa dibuat menghasilkan `IOException("Direktori spool tak bisa dibuat: <path>")` yang tercatat di `meta` paket log (dulu `FileNotFoundException` samar dari pembukaan segmen).
- Penilaian SpotBugs: 2x `OBL_UNSATISFIED_OBLIGATION` (`LogTailSpool.copySegment`, `LogcatSnapshot.writeRawText`) = false positive terbukti (Kotlin `use` memanggil `closeFinally` di semua jalur; bukti bytecode, replika identik, dan tes fd) -> disaring sempit di `config/spotbugs/exclude.xml`. Laporan CI kini mencetak lokasi logis + pesan SARIF tiap titik SpotBugs agar `SA_FIELD_SELF_COMPUTATION` `NeoBake.kt:0` bisa dilokalisasi.
- Tes: `LogTailSpoolTest` +5 (gagal-hapus segmen basi, gagal-hapus segmen terbuang, segmen basi yang terhapus tidak dihitung, direktori spool tak bisa dibuat, `copyTo` dengan keluaran galat menutup semua masukan segmen); total 285 tes.
- Bukti perangkat paket 1.3.3 (Infinix X6850): satu berkas 23.202.628 byte, urutan meta -> ringkasan -> jurnal_diag -> satu `=== logcat ===` sampai akhir, byte dibuang di `meta` = selisih nyata (358.547.702 - 335.544.606 = 23.003.096).
- Laporan CI run 54 (commit b5e692a, Batch 1.3.3): kompilasi, 280 tes, ArchUnit (7 aturan), detekt 0, detekt typed 0, lint 0 error (hint `compose-bom` 2026.12.00), APK debug lulus; SpotBugs 6 temuan non-blocking (dirinci di atas).
- Belum dijalankan di CI (detekt biasa/typed, lint, ArchUnit, SpotBugs, 285 tes). Sandbox: 15 tes `LogTailSpoolTest` lulus (kotlinc 2.4.10, JUnit 4.13.2), 3 mutasi membuat tes baru merah.

## Batch 1.3.3
- Laporan user: "kenapa output logcat kembali jadi 2??". Sebab: Batch 1.3.2 (perintah "ekspor logcat wajib raw text, tanpa dibungkus zip") menulis `_logcat.txt` dan `_info.txt` terpisah supaya berkas logcat tanpa marker, sehingga bertentangan dgn perintah Batch 1.3.0 ("satukan jadi paket lengkap"). Bukti perangkat: paket 20261204_035400 berisi dua berkas (`_logcat.txt` 22.265.534 byte, `_info.txt` 167.957 byte).
- Perbaikan: paket log kembali SATU berkas teks mentah `LagFix_paket_<waktu>.txt` (tetap tanpa zip) di `Documents/LagFix`, berurutan `=== meta ===` (hanya bila Shizuku READY), `=== ringkasan ===`, `=== jurnal_diag ===`, lalu satu baris `=== logcat ===` dan dump logcat mentah sampai akhir berkas. Bagian logcat tetap = ekor dump apa adanya (tanpa marker/kalimat lain, tanpa bagian sesudahnya); satu-satunya tambahan adalah baris penanda `=== logcat ===` sebagai batas dgn kepala. Tanpa Shizuku atau dump kosong: berkas hanya berisi kepala.
- `LogcatSnapshot.kt`: `capture` = `RawDump.collect` (dump -> spool, lalu byte dibuang diukur lewat satu salinan ke `DiscardStream` karena `meta` ditulis sebelum ekor) -> `buildSummary` -> `writePackage` (kepala lalu ekor ke SATU berkas; `fill` idempoten untuk fallback MediaStore -> app files dir). `capturePackage` -> `writePackage`, `RawDump.infoText` -> `headText`, `SnapshotSummary.infoName` dihapus (umpan balik UI menyebut satu nama berkas). Ringkasan dibangun sebelum berkas dibuat, jadi baris MediaStore tak lagi menggantung `IS_PENDING` selama pengambilan ringkasan (hingga ~150 dtk).
- Anggaran ukuran tak berubah: bagian logcat <= `LOG_BUDGET_BYTES` 24.000.000 byte mentah; kepala (meta + ringkasan + jurnal) <= ~0,7 MB, jadi total <= ~24,7 MB (< batas unggah 30 MB). Pembaca log di app tetap mengecualikan `LagFix_paket_*` (`isReadableLogName`); FIFO 50 tetap menghitungnya (pasangan `_logcat`/`_info` lama dari 1.3.2 ikut dipangkas).
- Teks: penjelasan tombol di `MainActivity.kt`, README, KDoc `CrashLogger.kt`/`DiagJournal.kt`, string ringkasan/meta ("Batch 1.3.3", "bagian logcat berkas ini") disesuaikan.
- Tes: `LogcatSnapshotTest` (umpan balik: satu nama berkas, tanpa `_info`/`_logcat`/zip) dan `CrashLoggerFifoTest` (nama berkas tunggal tak tampil di pembaca log, tetap dihitung FIFO) diperbarui; jumlah tes tetap 280 (hanya asersi bertambah).
- Laporan CI run 53 (commit 0eb5319, Batch 1.3.2): kompilasi, 280 tes, ArchUnit (7 aturan), detekt 0, detekt typed 0, lint 0 error (hint `compose-bom` 2026.12.00), APK debug lulus; SpotBugs 6 temuan non-blocking (3x `RV_RETURN_VALUE_IGNORED_BAD_PRACTICE` `LogTailSpool.kt` = `File.delete()`, 2x `OBL_UNSATISFIED_OBLIGATION` `LogTailSpool.kt:136` dan `LogcatSnapshot.kt:700` baru, `SA_FIELD_SELF_COMPUTATION` `NeoBake.kt:0`); tak ada yang diubah di batch ini.
- Terbukti di sandbox (kotlinc 2.4.10 terhadap stub Android; BUKAN CI/perangkat): `LogcatSnapshot.kt`, `LogTailSpool.kt`, `BoundedShell.kt`, `DiagJournal.kt`, `CrashLogger.kt` + 7 kelas tes terkompilasi tanpa galat, 63 tes lulus; `capture()` ujung-ke-ujung dgn logcat palsu 94,3 MB / 1 MB (5 skenario): tepat SATU berkas, bagian logcat 22.996.891 byte = akhiran persis dump (mulai di awal baris), total 23.027.128 byte, byte dibuang di `meta` = selisih nyata, tanpa Shizuku tanpa bagian logcat, dump kecil utuh, fallback MediaStore (gagal di tengah tulis / `insert()` null) tetap satu berkas identik, `cacheDir` bersih.
- Belum dijalankan di CI (detekt biasa/typed, lint, ArchUnit, SpotBugs, 280 tes) dan belum diuji di perangkat. `MainActivity.kt` hanya berubah teks literal (tak dikompilasi di sandbox).

## Batch 1.3.2
- Perintah user: ekspor logcat WAJIB teks mentah, tanpa dibungkus zip sama sekali. Pengambilan paket log kini menulis DUA berkas `.txt` di `Documents/LagFix`: `LagFix_paket_<waktu>_logcat.txt` (dump mentah tanpa filter dan tanpa marker/kalimat tambahan) dan `LagFix_paket_<waktu>_info.txt` (`=== meta ===`, `=== ringkasan ===`, `=== jurnal_diag ===`). Tanpa Shizuku hanya `_info.txt` yang ditulis. `ZipOutputStream`/`ZipEntry` dihapus dari `LogcatSnapshot.kt`; MIME `text/plain`.
- Batas unggahan 30 MB tetap dihormati: `_logcat.txt` hanya memuat bagian TERBARU yang muat `LogcatSnapshot.LOG_BUDGET_BYTES` = 24.000.000 byte MENTAH (dulu `ZIP_LOG_BUDGET_BYTES`, byte terkompres). Akibatnya jendela waktu logcat lebih pendek dari 1.3.1 (paket 1.3.1 nyata memuat 197 MB mentah; 24 MB mentah ~ 1/8-nya).
- `LogTailSpool.kt`: segmen kini MENTAH 2 MiB (tanpa gzip; `keptPackedBytes` -> `keptBytes`; CPU kompresi ganda hilang); `copyTo` idempoten (dapat diulang untuk fallback MediaStore -> app files dir tanpa mengulang dump; `droppedBytes` dihitung ulang, bukan ditambah).
- `LogcatSnapshot.kt`: alur `capture` = `RawDump.collect` (baca logcat sekali ke spool) -> `writeRawText` berkas logcat -> `buildSummary` -> berkas info. Penanda `[ERROR dump: ...]` tak lagi disisipkan ke berkas logcat (galat dump hanya di `meta`), jadi berkas logcat murni data mentah. `SnapshotSummary.infoName` (baru, default null); umpan balik UI menyebut "txt" dan nama berkas info.
- `CrashLogger.kt`: `isReadableLogName` (BARU) — `LagFix_paket_*` dikecualikan dari daftar pembaca log di app (membaca 24 MB ke dialog merusak state) lewat `NOT LIKE` MediaStore dan penyaring app files dir; FIFO 50 tetap menghitung berkas itu (`isLagFixLogName`, `.zip` lama tetap dipangkas). Teks penjelasan di `MainActivity.kt` dan `DiagJournal.kt` diperbarui.
- Perintah user: Dependabot dicabut (`.github/dependabot.yml` dihapus; user: "useless"). Tidak ada workflow lain yang merujuknya.
- Tes: `LogTailSpoolTest` +2 (`copyTo` idempoten, keluaran = ekor mentah persis tanpa gzip/marker; anggaran memakai `keptBytes`), `CrashLoggerFifoTest` +2 (`isReadableLogName`, berkas paket tetap dihitung FIFO), `LogcatSnapshotTest` (umpan balik txt + info, nama konstanta `LOG_BUDGET_BYTES`).
- Terbukti di sandbox (kotlinc 2.4.10 terhadap stub Android; BUKAN CI/perangkat): `LogcatSnapshot.kt`, `LogTailSpool.kt`, `CrashLogger.kt`, `DiagJournal.kt` + 5 kelas tes terkompilasi, 51 tes lulus; `capture()` ujung-ke-ujung dengan logcat palsu 94,3 MiB: `_logcat.txt` 23.399.500 byte = akhiran persis dump mentah, dimulai di awal baris, bukan zip; `_info.txt` 3 bagian; tanpa Shizuku hanya `_info.txt`; `cacheDir` bersih.
- Belum dijalankan di CI (detekt biasa/typed, lint, ArchUnit, SpotBugs, 280 tes) dan belum diuji di perangkat. `MainActivity.kt` hanya berubah teks literal (tak dikompilasi di sandbox).

## Batch 1.3.1
- Laporan user: zip paket log ~38 MiB TIDAK bisa dilampirkan (batas unggahan 30 MB), jadi logcat terkini tak bisa dikirim. `logcat_all.txt` kini hanya memuat bagian TERBARU yang muat anggaran 24.000.000 byte TERKOMPRES (`LogcatSnapshot.ZIP_LOG_BUDGET_BYTES`); zip akhir ~ 24 MB (margin >= 5 MB di bawah 30 MB). Baris tertua dibuang, baris terbaru tetap utuh.
- `LogTailSpool.kt` (BARU, murni JVM): dump dialirkan ke segmen 8 MiB yang langsung di-gzip ke `cacheDir/lagfix_log_spool/`; tiap segmen selesai, segmen TERTUA dibuang selama jumlah byte terkompres melewati anggaran (disk sementara <= anggaran + 1 segmen, memori tetap, tanpa pass `logcat` baru). Sesudah dump, ekor ditulis ke entri `logcat_all.txt`; sisa baris terpotong di awal dilewati, jadi isi log hanya baris utuh tanpa kalimat tafsiran. Berkas sementara SELALU dihapus (juga saat galat) dan sisa proses yang mati dibersihkan di awal. Kompresi tingkat bawaan sama dgn `ZipOutputStream`, jadi ukuran zip ~ jumlah segmen tersimpan.
- Saringan ringkasan (`LogLineTee`, "Jejak fstrim"/"Logcat terkait LagFix") tetap membaca SELURUH dump (satu pass, sebelum spool), jadi bagian itu tak berkurang walau baris tertua dibuang.
- Pencatatan mentah: `meta.txt` kini memuat "Byte logcat dibaca", "Byte tertua dibuang (anggaran zip ...)"; `ringkasan.txt` memuat `dibuang_tertua=`; umpan balik UI menyebut "N MiB tertua DIBUANG (anggaran zip)" hanya bila ada yang dibuang (`SnapshotSummary.rawDroppedBytes`, `CopyResult.dropped`; `RawOutcome` tetap 6 parameter).
- Laporan CI run 51 (commit 5b29199, Batch 1.3.0): kompilasi, 264 tes, ArchUnit (7 aturan), detekt 0, lint 0 error (hint `compose-bom` 2026.12.00), APK debug lulus; `detektDebug` 3 temuan di `LogcatSnapshot.kt`, semuanya diperbaiki tanpa ubah perilaku: `NullableToStringCall` (`describe`: salinan lokal `shellError`, smart-cast tak berlaku pada `var`) dan 2x `PropertyUsedBeforeDeclaration` (`noSummary` + `SummaryParts` dipindah SEBELUM `capture`). SpotBugs `SA_FIELD_SELF_COMPUTATION` `NeoBake.kt:0` tetap belum terlokalisasi (tak diubah).
- Tes: `LogTailSpoolTest` +9 (identik di bawah anggaran, ekor baris utuh, anggaran terkompres, segmen terbaru selalu tersisa, input kosong, tulis per byte, pembersihan, sisa lama, saringan `LogLineTee` atas seluruh aliran), `LogcatSnapshotTest` +2 (umpan balik byte dibuang, anggaran < batas unggahan), `ArchitectureTest` +1 (`LogTailSpool` terdaftar di daftar inti). Target CI: 264 + 12 = 276 tes. `ArchitectureTest`: `LogTailSpool` di `NON_COMPOSE_FILES` dan `UI_FREE_CORE_FILES`.
- Terbukti di sandbox (kotlinc 2.4.10 terhadap stub Android; BUKAN CI/perangkat): `LogcatSnapshot.kt` + `LogTailSpool.kt` terkompilasi tanpa peringatan; 26 tes (`LogcatSnapshotTest` + `LogTailSpoolTest`) lulus; uji beban 302 MiB data semu (heap 96 MiB) -> zip 22,6 MiB (anggaran 24 MB), berkas sementara 12 lalu terhapus; `capture()` ujung-ke-ujung dgn logcat palsu 100 MiB -> zip 21,8 MiB berisi 420.180 baris terbaru (baris pertama utuh, penanda baris awal hilang, penanda baris akhir ada, `meta.txt`/`ringkasan.txt` mencatat 56,0 MiB dibuang, `cacheDir` bersih); galat spool (direktori tak bisa dibuat) dilaporkan jelas ("Dump mentah GAGAL: FileNotFoundException") dan zip tetap terbuat. NOT VERIFIED: detekt/lint/SpotBugs/ArchUnit/271 tes lain di CI, laju dump dan waktu kompresi ganda di perangkat, rasio kompresi logcat nyata terhadap anggaran.
- Belum dijalankan di CI dan belum diuji di perangkat.

## Batch 1.3.0
- Log diagnostik disatukan (permintaan pengguna: "jangan macam-macam jenis logcat, satukan jadi paket lengkap"). Tombol "Ambil logcat sistem" menjadi **"Ambil paket log lengkap"** dan menyimpan SATU berkas `Documents/LagFix/LagFix_paket_<waktu>.zip` berisi `logcat_all.txt` (dump mentah tanpa filter), `meta.txt`, `ringkasan.txt` (alasan proses mati, status sisi-aplikasi dan sistem), dan `jurnal_diag.txt`. Tanpa Shizuku paket tetap dibuat (ringkasan + jurnal). Berkas `LagFix_diag_logcat_*.txt` dan `LagFix_diag_logcatraw_*.zip` tidak lagi dibuat.
- Bukti non-crash (frame metrics, penangkap proses, kill context, tile, toggle, layanan persisten) tidak lagi menulis berkas `LagFix_diag_*.txt` baru ke Documents/LagFix tiap kejadian. `CrashLogger.logDiagnostic` (tanda tangan sama, pemanggil tak berubah) menumpuk entri mentah di jurnal privat `DiagJournal` (`filesDir/diag_journal.txt`, maks ~512 KiB, dipangkas per entri utuh). Jurnal tampil sebagai baris "Jurnal diagnostik" di daftar log dan ikut masuk paket. Pangkas FIFO 50 berkas kini dijalankan sesudah paket dibuat.
- `LogcatSnapshot.kt`: `captureRaw` dipecah menjadi `capturePackage` + kelas bersarang `RawDump` (keadaan dump); ringkasan dibangun di dalam zip yang sama sesudah dump (saringan satu-pass `LogLineTee` tetap, tanpa pass `logcat` baru). Kalimat saran dihapus dari isi log (data mentah saja).
- Tema Midnight Forest kini bertekstur **Neumorphism realistis** (bukan kaca): kartu = pelat timbul memakai mesin `neoSurface` + bake yang sama dengan tema Neo (bayangan ambient + kontak, isi cembung, bevel cahaya kiri-atas) dengan tinta hijau-hitam dan pantulan mint (`ForestInk`); tombol (zamrud utama, ultramarine tonal), chip, dan switch Forest ikut berelief lewat kulit `NeoSkin`/`LocalNeoSkin` (`WineSkin` = Neo lama, tak berubah). Ornamen daun pakis, rasi bintang, dan bingkai hairline dipertahankan. Bentuk kartu daun asimetris diganti sudut seragam 26dp (mesin bake memakai satu radius). Pelat lebih terang dari latar (kontras >= 1,25) agar relief terbaca.
- Kartu "Info & diagnostik": huruf pertama baris terpotong ("_agFix", ")ocuments") karena `TextButton` berbentuk pil memotong isi dan `FlushPadding` bernilai 0 horizontal; kini semua baris rata-kiri memakai `shape = FlushShape` (persegi). Nama log ditampilkan ringkas satu baris (`logLabel`: tanpa awalan `LagFix_` dan ekstensi), sumber satu baris; label tombol paket satu baris.
- Tes: `DiagJournalTest` +7 (format entri, pemangkasan, label), `ForestThemeTest` +5 (tinta, kulit, kontras tombol/chip/switch, `WineSkin` tetap), `LogcatSnapshotTest` diperbarui (umpan balik paket). Target CI: 252 + 7 + 5 = 264 tes. `ArchitectureTest`: `DiagJournal` didaftarkan di daftar inti, `ForestTheme` di `UI_FILES`.
- Belum dijalankan di CI dan belum diuji di perangkat. Sandbox tak punya Compose/Android: hanya logika murni (jurnal, label, umpan balik) terkompilasi dan lulus di sandbox.

## Batch 1.2.0
- Tema baru **Midnight Forest** (Pengaturan > Tampilan): hijau zamrud + biru ultramarine, tersier aqua. Latar langit tengah malam turun ke lantai hutan: bulan sabit, bintang, tiga lapis hutan cemara berkabut, kunang-kunang; digambar sekali ke bitmap setengah resolusi, satu `drawImage` per frame.
- Kartu Forest (`ForestCard`): pelat berbentuk daun (sudut besar-kecil bersilang), gradien zamrud ke ultramarine gelap, tepi gradien 1dp, bingkai ganda hairline, daun pakis di sudut kanan-atas dan rasi bintang di sudut kiri-bawah (dua sprite dibake sekali per kepadatan layar, dipakai bersama semua kartu). Judul memakai serif sistem. Semua statis: tanpa blur, shader, font, dependency, atau animasi abadi.
- `Design.kt`: nilai enum `FOREST` dan cabang `when` untuk kartu, bilah bawah, garis tepi atas, latar jendela, skema/bentuk/tipografi/warna status.
- Laporan CI run 49 (Batch 1.1.0): ArchUnit, detekt, typed, lint (0 error), 234 tes, build lulus; SpotBugs 2 temuan di `NeoBake.kt`. `ST_WRITE_TO_STATIC_FROM_INSTANCE_METHOD` (baris 98): `totalBytes` di `object NeoBakery` = field static; pembukuan dipindah ke kelas instance `NeoBakeLedger` (perilaku sama). `SA_FIELD_SELF_COMPUTATION` (baris 0) tak bisa dilokalisasi dari sumber, tidak diubah, tetap NOT VERIFIED.
- Tes: `ForestThemeTest` +13 (pilihan tema, kontras termasuk skenario terburuk di bawah ornamen, geometri deterministik), `NeoBakeTest` +5 (ledger). Target CI: 252 tes.
- Belum dijalankan di CI dan belum diuji di perangkat. Sandbox tak punya Compose: hanya logika murni yang terkompilasi di sandbox.

## Batch 1.1.0
- Adaptasi `Depth.kt` (Vidsize) ke tema NEO: mesin BAKE bayangan (`NeoBake.kt`). Pelat NEO statis dirender sekali ke bitmap di utas latar (2 utas, anggaran 32 MiB, maksimal 6 MB per bitmap), lalu tiap frame cukup satu `drawImage`. Kode gambar yang dibake sama dengan gambar langsung (`drawNeoSurface`), jadi tampilan identik; sebelum bitmap siap, saat peralihan tekan belum dibake, atau untuk pelat raksasa, gambar langsung tetap dipakai. Peralihan tekan = lebur dua bitmap (timbul dan cekung).
- Alasan (frame metrics perangkat): NEO GPU 12,7 ms/frame vs Kaca 8,6 ms; relief NEO dijalankan ulang GPU tiap frame.
- Pita bayangan asli dipulihkan (kartu 8+5, kontrol 6+4, knob 5+3, relief cekung 10 goresan): pengurangan Batch 1.0.5 dibatalkan karena goresan kini hanya ongkos CPU sekali.
- Laporan CI run 48 (Batch 1.0.6): ArchUnit, SpotBugs, 229 tes, build, lint 0 error lulus; detekt dan typed melaporkan `captureRaw` kompleksitas 15 (batas 14) akibat `.also` pada 1.0.6. Dihapus, ditambah penghapusan `logBytes = r.bytes` yang redundan.
- Tes: `NeoBakeTest` +5 (jangkauan bayangan, margin bitmap, pemilih bingkai). Target CI: 234 tes.
- Belum dijalankan di CI dan belum diuji di perangkat. Sandbox tidak punya Compose, jadi kompilasi `NeoBake.kt` dan `NeoTheme.kt` baru terbukti di CI.

## Batch 1.0.6
- Laporan CI run 47 (229 tes): ArchUnit, SpotBugs, tes, build APK, dan lint (0 error) lulus. detekt melaporkan dua temuan dari saringan `LogLineTee` (Batch 1.0.3): `captureRaw` terlalu panjang (66 > 60 baris) dan konstruktor `RawOutcome` kelebihan parameter (8).
- Perbaikan di `LogcatSnapshot.kt`: hasil saringan dipindah dari dua field `RawOutcome` ke `CopyResult.filtered` (`TeeLines`), sehingga `RawOutcome` kembali 6 parameter; `captureRaw` dipangkas menjadi 59 baris kode; `LogLineTee.finish()` menjadi `result()` yang mengembalikan `TeeLines`. Perilaku tidak berubah. `LogLineTeeTest` mengikuti `result()`.
- Restrukturisasi `PROJECT_STATE.md`: urutan baru RESUME POINT, risiko terbuka, constraint aktif, identitas proyek, ATURAN BATCH TETAP (verbatim), arsip. Bukti terukur Batch 1.0.0-1.0.5 (CI, perangkat, frame metrics) dipindah ke `docs/archive/BUKTI_batch-1.0.0-1.0.5.md`.
- Belum dijalankan di CI (detekt dan typed untuk 1.0.6 belum terbukti).

## Batch 1.0.5
- Frame metrics perangkat (120 Hz, anggaran 8,3 ms): tema NEO rata-rata 22,3 ms/frame dengan GPU 12,7 ms dan 90,7% frame lebih dari 16,7 ms; tema Kaca 17,2 ms dengan GPU 8,6 ms dan 18,4% frame lebih dari 16,7 ms. Selisih sekitar 4,1 ms GPU per frame. Kedua tema tetap melewati anggaran 120 Hz, dan ekor p99 (sekitar 62-65 ms) sama di keduanya.
- Pengurangan beban NEO (`NeoTheme.kt`, konstanta saja): pita bayangan kartu 8+5 menjadi 5+3, kontrol 6+4 menjadi 4+3, knob 5+3 menjadi 3+2; goresan relief cekung 10 menjadi 6 dengan alpha per goresan 0,075 menjadi 0,12 (kepekatan tepi sama, sekitar 0,54). Jenjang bayangan sedikit lebih kasar.
- Belum diukur: penghematan GPU sebenarnya. Belum dijalankan di CI dan belum diuji di perangkat.

## Batch 1.0.4
- Snapshot perangkat 05:11 (Batch 1.0.3, buffer penuh): dump mentah terpotong di 192,0 MiB (`terpotong=true`) karena buffer logcat 16M yang penuh berisi main 107 + system 88 + crash 31 MiB terbaca; baris TERBARU hilang dari zip, dan karena dump tak utuh ringkasan kembali memakai pipeline shell sehingga bagian "Jejak fstrim" dan "Logcat terkait LagFix" kosong lagi.
- Perbaikan: pagar dump `RAW_CAP_BYTES` 192 -> 512 MiB (zip ~ 1/10-nya, tetap streaming). Komentar "<130 MiB" yang keliru diganti dengan data terukur.
- BUG_TARGET v147: tidak tereproduksi selama 12 jam (proses hidup 17:02 -> 05:11, hanya dihentikan oleh pasang ulang); dianggap tertutup untuk kondisi baterai tak dibatasi.
- Belum dijalankan di CI dan belum diuji di perangkat.

## Batch 1.0.3
- Snapshot logcat (laporan perangkat 18:46): bagian "Jejak fstrim oleh sistem" dan "Logcat terkait LagFix" kosong dengan "melewati batas waktu". Sebab: tiap bagian membaca ulang seluruh buffer logcat lewat `logcat -d | grep` (buffer sudah penuh, dump mentah 100,9 MiB) dan lewat batas 40 detik, sekaligus membebani perangkat.
- Perbaikan: `LogLineTee` menyaring baris dengan pola yang sama selagi dump mentah mengalir ke zip (satu kali baca buffer, tanpa pass logcat tambahan). Dua bagian itu kini terisi dari dump yang sama dan diawali `[disaring dari dump mentah yang sama]`. Bila dump terpotong/galat/habis waktu, ringkasan memakai pipeline shell lama.
- Tes: `LogLineTeeTest` +7. Target run berikutnya: 229 tes lulus.
- BUG_TARGET v147: tidak tereproduksi pada snapshot 18:46 (proses dan notifikasi bertahan 103 menit di latar, baterai tak dibatasi); dianggap tertutup untuk kondisi itu.
- Belum dijalankan di CI dan belum diuji di perangkat.

## Batch 1.0.2
- Laporan CI run 43 (commit Batch 1.0.1): hijau penuh — ArchUnit (7 aturan), SpotBugs, detekt, detekt typed 0 temuan; lint 0 error (sisa hint informational `compose-bom`); 222 tes lulus; kompilator 0 peringatan; APK debug terbentuk.
- Perbaikan widget ramping sebaris (laporan perangkat, tangkapan layar): teks status terpotong ellipsis ("Bersih ✓ · 1/12 4:…") karena tombol terlalu lebar. `widget_lagfix_slim.xml`: padding tombol dipaksa 10dp kiri-kanan dan 6dp atas-bawah (sebelumnya 18dp dari drawable), teks tombol 12sp, margin 6dp; teks status memakai auto-ukuran 12sp ke 9sp agar muat satu baris pada 4 sel. `ellipsize=end` tetap sebagai pengaman.
- Terbukti: CI run 44 hijau penuh (222 tes, lint 0 error) dan di perangkat status widget tampil utuh satu baris; berkas log di disk sudah maks 50 (FIFO bekerja).

## Batch 1.0.1
- Laporan CI run 42 (commit Batch 1.0.0): ArchUnit (7 aturan), SpotBugs, detekt, detekt typed 0 temuan; 222 tes lulus; kompilator 0 peringatan; APK debug terbentuk. Perbaikan FIFO log dan widget ramping lolos build dan analisis statis (perilaku di perangkat belum diuji).
- Lint: 3 `UnusedAttribute` pada `widget_lagfix_slim_info.xml` (targetCellWidth, targetCellHeight, previewLayout = API 31+) dikecualikan per-berkas di `app/lint.xml`, pola sama dengan `widget_lagfix_info.xml`; API 26-30 mengabaikannya dan memakai minWidth/minHeight/resizeMode.
- Lint `NewerVersionAvailable`: `mockito-core` 5.24.0 -> 5.25.0 di `app/build.gradle.kts` (nilai dari pesan lint; hanya classpath tes).
- ArchUnit: `LagFixSlimWidgetProvider` didaftarkan di `NON_COMPOSE_FILES` (celah dari Batch 1.0.0 tertutup).
- Hint `compose-bom` 2026.11.01 tidak disentuh (informational). Lint sesudah perbaikan belum dibuktikan CI.

## Batch 1.0.0
- Label Batch baru dimulai dari 1.0.0 (konstitusi mikro v1.0); label vNNN di bawah = riwayat. `versionCode`/`versionName` tidak berubah. Basis: `LagFix-build-162.zip` (isi = v189).
- Widget baru: **LagFix (fstrim) · Ramping** (`LagFixSlimWidgetProvider`) — satu baris: ikon, status terakhir (`Bersih ✓ · d/M h:mm a`), tombol "Jalankan". Ukuran 1x4 sel, lebar bisa diubah. Memakai jalur dan sumber data yang sama dengan widget biasa; setelah trim selesai kedua widget disegarkan bersama (`Scheduler.notifyChanged` -> `LagFixWidgetProvider.pushUpdate`; sebelumnya hanya widget biasa).
- Perbaikan log menumpuk (batas FIFO 50 dilanggar): batas 50 dulu hanya memotong tampilan daftar di app, berkas `LagFix_*.txt` dan `LagFix_diag_logcatraw_*.zip` di `Documents/LagFix` dan folder files aplikasi tidak pernah dihapus sehingga menumpuk dan membebani MediaStore/I-O. Kini sesudah tiap penulisan log berkas tertua dihapus hingga tersisa 50 (MediaStore + cadangan dihitung bersama; tulisan crash dikecualikan agar handler tetap cepat). Daftar di app juga tak membuat entri melebihi 50.
- Tes: `CrashLoggerFifoTest` +7. Target run berikutnya: 222 tes lulus (215 pada v189 belum terbukti).
- Belum dijalankan di CI dan belum diuji di perangkat. Pemangkasan pertama sesudah pasang menghapus seluruh tumpukan lama.
## v189
- Perintah user: "Fokus perburuan cacat yang lain!!". Unggahan: `LagFix_diag_persistent_service_20261121_173516.txt`. Laporan CI v187/v188 belum ada.
- Dump logcat mentah ("Ambil logcat sistem") kini berbatas waktu 120 detik. Sebelumnya dibaca tanpa batas: `logcat` yang macet menahan snapshot dan kunci "sedang berjalan" selamanya, sehingga tombol mengambang dan ketukan berikutnya ditolak. Kini pengawas menghentikan proses pada batas; ringkasan memuat `Galat shell: Waktu habis 120000 ms (dump dihentikan)` dan jumlah byte logcat yang sudah tertulis dicatat jujur.
- Kartu "Paksa trim saat reboot" dan baris `fstrim_mandatory_interval` di snapshot: perintah `settings get/put/delete` kini berbatas waktu 10 detik (sebelumnya tanpa batas; Shizuku macet membuat kartu sibuk selamanya dan snapshot ikut menggantung). Timeout ditampilkan sebagai "waktu habis" (data mentah); penulisan tetap dibuktikan lewat baca ulang.
- Tes: `BoundedShellTest` +2 tes (`ProcessWatchdog`: proses macet dihentikan pada batas dan `timedOut`; `cancel()` sebelum batas tidak menyentuh proses). Target run berikutnya: 215 tes lulus (213 pada v188 belum terbukti).
- Data baru dicatat untuk BUG_TARGET v147 (tidak ada perubahan kode): start dari latar pada 17:35 gagal lagi; saat start `importance=125` lalu 6 detik kemudian `importance=300` dan `foreground=false`, `isBackgroundRestricted=true`.
- Belum dijalankan di CI dan belum diuji di perangkat.

## v188
- Perintah user: "Fokus ke hal lain yang bisa diperbaiki langsung!!" (di luar notifikasi persisten). Unggahan: `LagFix_diag_persistent_service_20261121_124201.txt` dan `LagFix_diag_process_catch_20261121_124437.txt`. Laporan CI v187 belum ada.
- Pemasangan senyap (Shizuku): pengaliran APK ke stdin `pm` kini berbatas waktu. Sebelumnya `writeAll` berjalan sebelum batas waktu `BoundedShell` dimulai, sehingga bila `pm` tidak membaca stdin penulisan memblokir tanpa batas dan "Update sekarang" menggantung tanpa jatuh ke installer sistem. Kini APK dialirkan di thread daemon dan ditunggu maksimal 120 detik; lewat batas proses dihentikan dan hasilnya galat pengaliran (`feed=IOException: Pengaliran APK melewati ... ms`), sehingga pemasangan jatuh ke installer sistem seperti kegagalan lain. Galat non-IO di thread dibungkus agar tidak menjadi uncaught exception. Perilaku normal tidak berubah. Belum teramati di perangkat; semantik `destroy()` pada pipa Shizuku belum terbukti (hanya memengaruhi pembersihan thread).
- Tes: `SilentInstallerTest` +4 tes (Process palsu): APK terkirim utuh dan stdin ditutup; stdin macet kembali pada batas waktu dan proses dihentikan; `IOException` dikembalikan apa adanya; galat non-IO dibungkus. Target run berikutnya: 213 tes lulus (209 pada v187 belum terbukti).
- Data baru dicatat untuk BUG_TARGET v147 (tidak ada perubahan kode): saat app di depan notifikasi foreground service asli tampil (`flags=0x2006a`, `foreground=true`) walau `isBackgroundRestricted=true`; pada start dingin, notifikasi tampil bersamaan dengan `startForeground` kedua (dari `onResume`), bukan yang pertama.
- Belum dijalankan di CI dan belum diuji di perangkat.

## v187
- Unggahan user: `LagFix_diag_persistent_service_20261121_123223.txt` + `LagFix_v186.zip` (tanpa teks). Laporan CI run 38 (v186) belum ada; kompilasi v186 terbukti tak langsung (baris `lateState` muncul di diag).
- Diag notifikasi persisten (X6855, 12:32:23): kejadian kedua berturut-turut dengan pola sama. Start dari latar, `startForeground` tanpa exception, id 42 belum ada 1,5 detik sesudahnya, lalu ada sesudah `notify()` (flags `0x2000a`, tanpa flag foreground service). Baris `lateState`: umur proses 3422 ms, `importance` 300, servis `foreground=false`. `isBackgroundRestricted = true`. Sebab belum terbukti; ketahanan notifikasi hasil repost dalam jangka panjang belum terbukti.
- Temuan audit statis (belum teramati di perangkat): (1) `shown` mensyaratkan flag foreground service, jadi notifikasi hasil repost selalu tercatat `shown=false` dan tidak bisa dibedakan dari notifikasi yang absen. (2) `repostAndRead` berjalan di coroutine IO yang lepas dari lifecycle servis: bila `stop()`/`onDestroy()` terjadi dalam jeda 1,5 detik sebelum `notify()`, notifikasi diposting sesudah pembatalan dan tertinggal.
- `PersistentTrimService`: flag `destroyed` (diset di awal `onDestroy`); `repostAndRead` tidak memanggil `notify()` bila servis sudah destroyed dan membatalkan id 42 bila destroyed terlihat sesudah `notify()`. `ensureShowing` membaca `activeNotifications` sekali dan mencatat `present=<true|false|null>` (id 42 ada tanpa syarat flag; `null` = pembacaan gagal).
- `CatchJournal` + `ProcessCatcher`: log `catch` dan kunci jurnal `observations` kini memuat `shown=` dan `present=`. Baris jurnal lama (tanpa `present`) tetap terbaca dan tidak dilipat dengan baris baru.
- Tes: `CatchJournalTest` disesuaikan + 4 tes murni (`formatNotifState`, `notificationPresent`). Target run berikutnya: 209 tes lulus (205 pada v186 belum terbukti).
- Belum dijalankan di CI dan belum diuji lama di perangkat. BUG_TARGET v147 tetap terbuka sampai `process_catch` jangka panjang tiba.

## v186
- Unggahan user: `LagFix_diag_persistent_service_20261121_122444.txt` (tanpa teks). Laporan CI run 37 (v185) belum ada; kompilasi v185 terbukti tak langsung (baris `repost` muncul di diag).
- Diag notifikasi persisten (X6855, 12:24:44): start dari latar, `startForeground` tanpa exception, notifikasi id 42 belum ada 1,5 detik sesudahnya. Percobaan v185 bekerja pada kejadian ini: `notify()` tanpa exception dan 1,5 detik sesudahnya id 42 ada (flags `0x2000a`, tanpa flag foreground service). Belum terbukti notifikasi itu bertahan lama di latar.
- `PersistentTrimService.stop()`: sesudah menghentikan servis, notifikasi id 42 dibatalkan eksplisit. Temuan audit statis atas repost v185 (belum teramati di perangkat): notifikasi hasil `notify()` dari instans servis yang sudah mati tidak dibatalkan `onDestroy()`, jadi bisa tertinggal sesudah toggle dimatikan.
- Diag `persistent_service`: baris baru `lateState` di akhir berkas (umur proses, `importance`, flag `foreground` servis menurut `getRunningServices`; `null` bila tak terbaca). Importance sampel awal berbeda antar diag (125 pada 12:14, 300 pada 12:24) untuk gejala yang sama; baris ini membaca keadaan sesudah jeda.
- Tes: `FormatActiveNotificationsTest` +2 tes murni untuk `formatLateState`. Target run berikutnya: 205 tes lulus (203 pada v185 belum terbukti).
- Belum dijalankan di CI dan belum diuji lama di perangkat. BUG_TARGET v147 tetap terbuka sampai diag/`process_catch` jangka panjang tiba.

## v185
- Unggahan user: `LagFix_v184.zip` + `LagFix_diag_persistent_service_20261121_121434.txt` (tanpa teks). Laporan CI run 36 (v184) belum ada: kompilasi v184 terbukti tak langsung (baris konteks baru muncul di diag), tes/detekt/lint belum terverifikasi.
- Diag notifikasi persisten (X6855, 12:14:34): `startForeground` tidak melempar exception, importance proses 125 (foreground service tanpa Activity di atas, artinya start dari latar), `isBackgroundRestricted = true`, dan notifikasi id 42 tetap belum ada 1,5 detik sesudahnya. Pola sama dengan diag 11:52. Koreksi catatan v184: setelah `startForeground`, proses di latar terbaca 125, bukan 300/400.
- `PersistentTrimService`: percobaan perbaikan. Bila 1,5 detik sesudah `startForeground` notifikasi id 42 belum ada, notifikasi yang sama diposting lewat `notify()` (id sama, jadi menggantikan). Hasilnya dicatat mentah (exception `notify` apa adanya dan dump `activeNotifications` sesudah repost) di file diag atau logcat. `onDestroy` membatalkan notifikasi hasil repost. Urutan `startForeground`, channel, dan isi notifikasi tidak berubah.
- Tes: `FormatActiveNotificationsTest` +4 tes murni untuk keputusan repost. Target run berikutnya: 203 tes lulus.
- Belum dijalankan di CI dan belum terbukti di perangkat; belum boleh disebut sembuh. BUG_TARGET v147 tetap terbuka sampai diag berikutnya memuat baris `repost`.

## v184
- Unggahan user: `LagFix_laporan-untuk-claude_run35.zip` + `LagFix_diag_persistent_service_20261121_120020.txt` (tanpa teks). Laporan run 35 untuk v183: semua hijau (assembleDebug exit 0, 197 tes lulus, detekt 0, detekt typed 0, SpotBugs 0, ArchUnit 7 aturan 0 pelanggaran, lint hanya hint compose-bom).
- Diag notifikasi persisten (X6855, 12:00:20): notifikasi aplikasi diizinkan, channel importance 4 (HIGH), `startForeground` tidak melempar exception, tetapi notifikasi belum ada 1,5 detik sesudahnya. Berkas itu belum mencatat pemicu start dan keadaan proses.
- `PersistentTrimService`: log diag `persistent_service` kini memuat satu blok konteks start (data mentah): pid, umur proses, `startId`/`flags`/`intentNull`, `importance` proses, dan `isBackgroundRestricted`. Hanya pencatatan sesudah `startForeground()`; alur servis dan notifikasi tidak berubah. Diag berikutnya bisa membedakan start dari latar vs depan.
- Tes: `FormatActiveNotificationsTest` +2 tes murni untuk format baru. Target run berikutnya: 199 tes lulus.
- Belum dijalankan di CI. BUG_TARGET v147 (notifikasi persisten di latar) tetap terbuka.

## v183
- Unggahan user: `LagFix_laporan-untuk-claude_run34.zip` + `LagFix_diag_process_catch_20261121_115212.txt` (tanpa teks). Laporan run 34 untuk v182: semua hijau (assembleDebug exit 0, 196 tes lulus, detekt 0, detekt typed 0, SpotBugs 0, ArchUnit 7 aturan 0 pelanggaran, lint hanya hint compose-bom).
- `ArchitectureTest`: kelas alur pembaruan (`UpdateHttp`, `UpdateWebFallback`, `ReleaseRef`, `SilentInstaller`, `SilentInstallResult`) kini terdaftar di dua daftar aturan arsitektur (bebas Compose dan bebas kelas UI) sehingga ikut diperiksa; sebelumnya luput. Tes baru `coreLists_coverUpdateFlowClasses` menjaga pendaftaran itu. Target run berikutnya: 197 tes lulus. Perilaku aplikasi tidak berubah.
- Diag notifikasi persisten (X6855): stempel `startHistory` kini terbaca (perbaikan v147 terbukti di perangkat). Notifikasi baru muncul setelah `startForeground` kedua dari `onResume`; selama aplikasi di latar tetap `shown=false` dan `isBackgroundRestricted=true`. Sebab pastinya belum terbukti, `PersistentTrimService` tidak diubah. BUG_TARGET v147 tetap terbuka.
- Belum dijalankan di CI.

## v182
- Unggahan user: `LagFix_laporan-untuk-claude_run33.zip` (tanpa teks). Laporan run 33 untuk v181: semua hijau (assembleDebug exit 0, 193 tes lulus, detekt 0, detekt typed 0, SpotBugs 0, ArchUnit 7 aturan 0 pelanggaran, lint hanya hint compose-bom).
- Audit statis alur pasang senyap (`SilentInstaller`): bila `pm install` menolak sebelum membaca stdin, penulisan APK gagal (EPIPE) dan dulu hanya "IOException: Broken pipe" yang tercatat; alasan penolakan dari `pm` hilang. Kini galat pengaliran dilaporkan, proses tetap dibaca, dan log memuat keluaran mentah `pm` ditambah baris `feed=`. Pemasangan yang pengaliran APK-nya gagal tidak pernah dianggap sukses; tetap jatuh ke installer sistem seperti sebelumnya.
- Teks log/detail untuk jalur normal (tanpa galat pengaliran) sama persis dengan v181.
- Tes: `SilentInstallerTest` +3 tes murni (format detail, baris `feed=`, penilaian sukses). Target run berikutnya: 196 tes lulus.
- Belum dijalankan di CI. Temuan terbuka (tak diubah, perlu bukti perangkat): pengaliran APK ke stdin `pm` belum punya batas waktu. BUG_TARGET v147 (notifikasi persisten) tetap terbuka.

## v181
- Unggahan user: `LagFix_v180.zip` + `LagFix_laporan-untuk-claude_run32.zip` (tanpa teks). Laporan run 32: build debug v180 terkompilasi (`assembleDebug` exit 0), 190 tes lulus, ArchUnit 7 aturan 0 pelanggaran, SpotBugs 0; sisanya gagal di detekt (1 temuan), detekt typed (5 temuan), dan lint (1 error).
- `SilentInstaller.kt`: `install` kini punya 2 `return` (batas detekt 2; sebelumnya 3). Dua pengaman awal digabung: Shizuku harus siap, lalu paket APK harus sama dengan paket aplikasi; pemeriksaan paket dipindah ke fungsi murni baru `packageMismatch` (urutan tetap: paket APK hanya dibaca bila Shizuku siap).
- Typed `NullableToStringCall` x4 (`SilentInstaller.kt` 3 tempat, `UpdateChecker.kt:161`): nilai nullable di templat string kini diberi `?: "null"` eksplisit. Teks log dan teks detail hasil sama persis dengan sebelumnya (templat nullable mencetak "null"); yang berubah hanya penanganannya jadi eksplisit.
- Lint `NewerVersionAvailable`: `com.squareup.okio:okio` 3.18.1 -> 3.18.2 di `app/build.gradle.kts` (versi dari pesan lint CI). Hint `compose-bom` 2026.09.00 -> 2026.11.01 tidak disentuh (disengaja; BOM baru hanya setelah cek visual).
- Tes: `SilentInstallerTest` +3 tes murni untuk `packageMismatch` (paket sama, paket lain, paket tak terbaca). Target run berikutnya: 193 tes lulus, detekt 0, detekt typed 0, lint hanya hint compose-bom.
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs, lint). Perilaku runtime tidak berubah; BUG_TARGET v147 (notifikasi persisten) tetap terbuka dan tak disentuh.

## v180
- Perintah user: "Perbaiki dan terapkan OkHttp+Okio" (unggahan: `LagFix_v179.zip`, `LagFix-fail-log-152.zip`, `LagFix_diag_process_catch_20261121_062959.txt`).
- Bukti (log build gagal run 152): `:app:compileDebugKotlin` gagal di `UpdateWebFallback.kt:38:72` ("Missing '}'"), `:78:1` ("Unclosed comment"), dan 3 "Unresolved reference" (`latestTag`, `apkHref`, `pageText`) yang hanya akibat. Akar: KDoc `apkHref` (v178) memuat pola berkas APK yang berisi garis miring lalu bintang; Kotlin mendukung komentar bersarang, jadi urutan itu membuka komentar baru yang tak pernah tertutup dan sisa berkas ikut menjadi komentar. Build v178 dan v179 tidak pernah terkompilasi di CI (run 29 = v177 adalah yang terakhir hijau).
- Perbaikan: KDoc `apkHref` diganti kata-kata tanpa urutan itu. Pemindaian seluruh `app/` dan `config/` menemukan tidak ada komentar bersarang atau tak tertutup lain.
- OkHttp+Okio: `UpdateHttp.kt` (baru) menjadi satu-satunya pintu jaringan pembaruan, menggantikan `HttpURLConnection`. Klien malas: cek rilis sambung 6 + baca 8 dtk (nilai v174), jalur cadangan tanpa mengikuti pengalihan, unduh 15 + 15 dtk (nilai v171); ketiganya berbagi pool koneksi. Pesan galat "HTTP <kode>" identik, jadi deteksi rate limit 403/429 dan pemetaan `friendlyError` tak berubah.
- Unduh APK: `ResponseBody.source()` dialirkan ke berkas lewat `sink().buffer().use {}`; tiap putaran memindahkan maksimal 8 KiB lalu `emitCompleteSegments()`, jadi memori tidak menampung seluruh APK dan `bytes()` tidak dipakai. `Accept-Encoding: identity` tetap, supaya Content-Length = ukuran APK dan bilah progres akurat.
- Teks kecil (JSON rilis, CHANGELOG, halaman daftar aset) dibaca lewat aliran Okio dengan batas 4 MiB; lebih dari itu menjadi galat, bukan dimuat utuh.
- `SilentInstaller.kt`: APK dialirkan ke stdin `pm install` lewat Okio (`writeAll`), menggantikan `buffered()` + `copyTo`; perilaku sama.
- `app/build.gradle.kts`: `com.squareup.okhttp3:okhttp:5.5.1` (rilis stabil terbaru, 22 Okt 2026) dan `com.squareup.okio:okio:3.18.1` (versi yang ditarik OkHttp 5.5.x).
- Tes: `DownloadProgressTest` dialihkan ke Okio (`Buffer`/`Source`, asersi lama sama) + 1 tes baru (maks 8 KiB per putaran, urutan byte terjaga); `UpdateHttpTest` (baru, 6 tes: kode 2xx dan galat 199/300/403/429, pemetaan rate limit, teks UTF-8, batas teks, header permintaan, header unduhan).
- Berkas diag `LagFix_diag_process_catch_*` diterima tetapi tidak diproses di batch ini; BUG_TARGET v147 (notifikasi persisten) tetap terbuka dan tak disentuh.
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs, lint); v178 dan v179 juga belum pernah terkompilasi, jadi run berikutnya bisa memunculkan galat kompilasi lanjutan di berkas v178/v179. Target run berikutnya: 190 tes lulus dan semua alat tetap 0 temuan.

## v179
- Perintah user: "Adaptasi maksimal ke Lagfix!!" dengan berkas `update/` dari SONIX (`GitHubReleaseChecker`, `UpdateDownloader`, `UpdateManager`).
- Diadopsi: pasang senyap lewat Shizuku. Bila Shizuku siap dan APK memang paket aplikasi ini, "Update sekarang" memasang APK dengan `pm install -r` di proses Shizuku, tanpa dialog installer; APK dialirkan lewat stdin secara buffered. Bila Shizuku belum siap atau pemasangan gagal, dipakai installer sistem seperti sebelumnya, dan keluaran mentah kegagalan dicatat ke log (tag `SilentInstaller`).
- Diadopsi: keadaan "Memasang" di UI. Bilah di kartu Pembaruan berganti judul menjadi "Memasang pembaruan…" dengan bilah tak tentu selama pemasangan senyap berjalan.
- `SilentInstaller.kt` (baru), `MainViewModel.kt` (properti `installing`, `installUpdate` mencoba pasang senyap dulu), `UpdateProgressBar.kt`, `MainActivity.kt` (parameter `installing`), `SilentInstallerTest` (3 tes baru).
- Tidak diadopsi: OkHttp/Okio (dependensi baru, tak bisa diverifikasi di sini), catatan rilis dari field `body` (workflow rilis LagFix tidak mengisinya), singleton `UpdateManager` (keadaan update sudah di `MainViewModel`), token GitHub (jalur web cadangan v178 sudah menangani rate limit).
- Batas yang diketahui: pemasangan sukses membuat sistem mematikan proses aplikasi, sehingga aplikasi tertutup tanpa dialog "Buka" dan perlu dibuka ulang manual (dugaan dari log SONIX, belum terbukti di LagFix).
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs, lint); laporan CI v178 juga belum dikirim. Target run berikutnya: 183 tes lulus dan semua alat tetap 0 temuan. Setelah memasang: uji "Update sekarang" dengan Shizuku aktif, lalu kirim Log diagnostik.

## v178
- Laporan user (tangkapan layar tanpa teks, terpasang v1.0.149): kartu Pembaruan menampilkan "Gagal memeriksa pembaruan: Terlalu banyak permintaan ke GitHub (rate limit), coba lagi nanti." Laporan CI run 29 (commit v177): semua alat lulus, 175 tes lulus, detekt polos dan typed 0 temuan, SpotBugs 0, ArchUnit 7 aturan tanpa pelanggaran, lint hanya 1 petunjuk (compose-bom, disengaja).
- Akar: pengecekan hanya memakai API GitHub tanpa token (60 permintaan per jam per alamat IP; IP seluler dipakai bersama), sehingga mudah mendapat HTTP 403.
- `UpdateWebFallback.kt` (baru): jalur cadangan tanpa API. `github.com/FDzaki-dev/LagFix/releases/latest` dialihkan ke `/releases/tag/<tag>`, lalu halaman daftar aset rilis dibaca untuk menemukan tautan APK.
- `UpdateChecker.kt`: API tetap jalur utama; hanya bila API menjawab HTTP 403 atau 429, pengecekan jatuh ke jalur cadangan. Galat 429 kini juga dipetakan ke pesan rate limit.
- `MainActivity.kt`: error di kartu Pembaruan jadi dua tingkat: "Gagal memeriksa pembaruan" (judul kecil) dan sebabnya (teks kecil), keduanya berwarna error; dulu satu kalimat panjang yang tampak lebih besar dari judul kartu.
- `UpdateWebFallbackTest`: 5 tes baru (urai tag dari Location, urai tautan APK, pemetaan 403/429).
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs, lint). Target run berikutnya: 180 tes lulus dan semua alat tetap 0 temuan. Asumsi belum terbukti di perangkat: format halaman daftar aset GitHub.

## v177
- Laporan user: "Ripple effect yang bertumpuk-tumpuk dengan desain pil tidak lu fix?!!" (merujuk rekaman layar Pengaturan yang disertai "Kurang finishing!!"; v176 tidak menyentuh ripple).
- Akar (dari kode, belum terbukti di perangkat): pil header lipat v175 digambar lewat latar di luar tombol, sehingga ada dua lapis pil dengan tinggi berbeda (latar luar setinggi area sentuh minimum, permukaan tombol beserta ripple di dalamnya).
- `Design.kt`: `foldBar()` dihapus, diganti `foldBarColors()` yang memberi tombol warna wadah (onSurface alpha 8%) sehingga latar pil adalah wadah tombol itu sendiri.
- `MainActivity.kt`: `FoldHeader` memakai `foldBarColors()` tanpa latar luar; keterangan status Terbuka/Tertutup dan aksi tidak berubah. Elemen lain (sakelar, baris tautan, bilah navigasi) tidak disentuh.
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs, lint); laporan CI v175 dan v176 juga belum dikirim. Target run berikutnya: 175 tes lulus dan semua alat tetap 0 temuan.

## v176
- Laporan user: "Kurang finishing!!" (rekaman layar Pengaturan dan diag frame; tanpa laporan CI baru, jadi v175 belum terbukti di CI).
- Bukti rekaman: lima chip interval ditaruh satu baris yang bisa digeser, sehingga "3 hari" terpotong di tepi kartu dan "7 hari" tidak terlihat. Keterangan kolom Kustom ("Interval aktif: 15 menit") dan judul sakelar ("Interval radikal (< 15 menit)") membungkus dengan kata "menit" sendirian di baris kedua. Nama berkas log terputus di tengah angka. Teks baris tautan menjorok sekitar 12 dp dari judul kartu dan garis sekat.
- `MainActivity.kt`: chip interval jadi baris berisi 3 chip berlebar sama (baris terakhir diisi pengisi), semua preset terlihat tanpa menggeser; aksi chip tidak berubah. Keterangan kolom Kustom jadi "Aktif: ...". Label sakelar jadi "Interval radikal" (rentang 1-14 menit sudah ada di keterangannya).
- `MainActivity.kt`: teks baris tautan dan aksi (Unduh rilis terbaru, Lihat kode sumber, Laporkan masalah, Tentang aplikasi, tautan Info Aplikasi/Autostart/baterai, tombol Muat ulang/Tes tulis log/Ambil logcat sistem, baris berkas log) kini rata dengan judul kartu dan garis sekat; area sentuh tetap selebar baris.
- `MainActivity.kt`: baris berkas log jadi dua baris: nama (putus hanya sesudah garis bawah) dan sumber di baris kecil berwarna redup.
- Metrik frame tema Glass (120 Hz): median 15,0 ms, p99 25,3 ms, rata-rata GPU 8,77 ms per frame; hambatan GPU masih ada dan tidak disentuh batch ini.
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs, lint). Target run berikutnya: 175 tes lulus dan semua alat tetap 0 temuan.

## v175
- Laporan user: "Masih nyaru dan kurang sekat pemisah!!" (rekaman layar Pengaturan, diag frame, laporan CI run 27). Laporan CI run 27 (commit v174): semua alat lulus. 175 tes lulus (target v174 tercapai: 169 + 6), detekt polos dan typed 0 temuan, SpotBugs 0, ArchUnit 7 aturan tanpa pelanggaran, peringatan kompilator 0, deprecated 0, lint hanya 1 petunjuk (compose-bom, disengaja).
- Bukti rekaman: di Pengaturan, baris Baterai, peringatan merah, tombol tautan, header lipat beserta isinya, sakelar, dan daftar tautan Info & diagnostik menyatu dalam satu kartu tanpa garis pemisah. Header lipat berupa teks biru tanpa latar. Tepi bawah kartu kaca nyaris tak tampak (border alpha 5%).
- `Design.kt`: `SectionDivider` baru (garis 1 dp, warna isi alpha 18%, ikut kedua tema) dan `Modifier.foldBar` (latar pil tipis alpha 8%). Border kartu kaca bagian tengah/bawah dinaikkan dari 12%/5% ke 20%/14%; tepi atas tetap.
- `MainActivity.kt`: 11 garis pemisah: kartu Jadwal (sebelum Interval, sebelum mode radikal), Keandalan latar belakang (sebelum panduan, sebelum sakelar layanan persisten), Paksa trim saat reboot (sebelum nilai sistem + aksi), Info & diagnostik (di bawah judul dan di antara tiap baris), Pembaruan (di antara status versi dan bagian unduhan/aksi). `FoldHeader` memakai `foldBar` sehingga header lipat tampak sebagai bilah.
- Metrik frame tema Glass (120 Hz): p99 26,9 ms (sebelumnya 49,6 ms), median 14,9 ms, rata-rata GPU 8,78 ms per frame; hambatan GPU masih ada dan belum ditangani.
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs, lint). Target run berikutnya: 175 tes lulus dan semua alat tetap 0 temuan.

## v174
- Laporan user: "Periksa pembaruan aja lama banget. Hierarki, penanda juga masih kurang jelas!!" (rekaman layar, diag frame, laporan CI run 26). Laporan CI run 26 (commit v173): semua alat lulus. 169 tes lulus, detekt polos dan typed 0 temuan, SpotBugs 0, ArchUnit 7 aturan tanpa pelanggaran, peringatan kompilator 0, deprecated 0, lint hanya 1 petunjuk (compose-bom, disengaja).
- Bukti rekaman: spinner "Memeriksa pembaruan…" berputar minimal 41 detik; "Menghubungkan ke GitHub…" sekitar 10 detik per percobaan; dua kali muncul "Tidak ada koneksi internet" padahal Wi-Fi aktif, percobaan ketiga berhasil. Metrik frame tema Glass (120 Hz): 1110 dari 1114 frame melewati anggaran 8,33 ms, rata-rata GPU 8,66 ms per frame (hambatan GPU, belum ditangani).
- `UpdateChecker.kt`: changelog tidak lagi diambil di dalam `check` (dulu permintaan kedua berurutan sebelum hasil tampil); fungsi baru `fetchChangelog`. Batas sambung/baca API 10/10 dtk jadi 6/8 dtk. `friendlyError`: batas waktu kini "GitHub tidak merespons (waktu habis), coba lagi." dan gagal tersambung "Tidak bisa terhubung ke GitHub, coba lagi."; "Tidak ada koneksi internet." hanya untuk host tak terjangkau. Durasi tiap tahap (cek, changelog, sambung/selesai unduh) dan pengecualian mentah dicatat ke logcat dengan tag `UpdateChecker`.
- `MainViewModel.kt`: `checkUpdate` menampilkan hasil dulu, lalu changelog menyusul dan hanya dipasang bila hasil masih objek yang sama. `installUpdate` mencatat pengecualian mentah.
- `MainActivity.kt`: kartu Pembaruan: nama rilis tidak diulang ("build 147 (LagFix build 147)" jadi "build 147"); galat unduhan tepat di bawah status versi dengan label "Gagal memperbarui" (dulu terselip di antara tombol); "Cek ulang" jadi tombol teks saat hasil ada, jadi tiga tingkat jelas (Update terisi, Lihat changelog tonal, Cek ulang teks). Legenda grafik: spasi di dalam satu butir diganti NBSP sehingga "•" tidak lagi terpisah dari "titik = dipicu manual" saat baris turun.
- `Design.kt`: pilihan tema di Pengaturan > Tampilan diberi centang ✓ pada tema terpilih.
- `UpdateCheckerErrorTest`: 6 tes baru (pemetaan galat jaringan, rate limit, galat tanpa pesan, kontrak salinan changelog).
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs, lint). Target run berikutnya: 175 tes lulus dan semua alat tetap 0 temuan. Setelah memasang: tekan "Cek pembaruan", lalu kirim Log diagnostik (baris tag `UpdateChecker`) untuk membuktikan tahap yang lambat.

## v173
- Laporan CI run 25 (commit v172): semua alat lulus. 169 tes lulus, detekt polos dan typed 0 temuan, SpotBugs 0, ArchUnit 7 aturan tanpa pelanggaran, peringatan kompilator 0, deprecated 0, lint hanya 1 petunjuk (compose-bom 2026.09.00 ke 2026.11.01, disengaja). Pelipatan penjelasan kartu Info & diagnostik (v172) lolos kompilasi, tes, detekt, SpotBugs, dan lint; tampilannya di perangkat belum dinilai.
- Hierarki kartu Statistik: baris ringkasan hasil ("Dari N proses terakhir: ... berhasil · ... gagal") kini gaya `titleSmall` sebagai baris utama kartu; dulu `bodySmall` sama kecil dengan catatan rata-rata di bawahnya. Teks dan logika tidak berubah.

## v172
- Laporan CI run 24 (commit v171): semua alat lulus. 169 tes lulus (target v171 tercapai: 160 + 9), detekt polos dan typed 0 temuan, SpotBugs 0, ArchUnit 7 aturan tanpa pelanggaran, peringatan kompilator 0, deprecated 0, lint hanya 1 petunjuk (compose-bom 2026.09.00 ke 2026.11.01, disengaja). Bilah progres unduhan dan penataan hierarki v171 lolos kompilasi, tes, detekt, SpotBugs, dan lint; tampilannya di perangkat belum dinilai.
- Hierarki kartu Info & diagnostik (lanjutan keluhan UI/UX v171): pembaca log dulu menyelipkan 3 paragraf penjelasan di antara tombol (tombol, paragraf, tombol, paragraf). Kini tombol Muat ulang, Tes tulis log, dan Ambil logcat sistem berkumpul di atas, dan ketiga paragraf dilipat di bawah "Penjelasan tombol" (kalimatnya tidak diubah). Logika dan callback tidak berubah.

## v171
- Laporan user (tanpa laporan CI baru; basis ZIP `LagFix_v170.zip`, CI run 23 hijau untuk v170): (1) unduhan pembaruan aplikasi tidak punya bilah progres; (2) tampilan keseluruhan dinilai kurang profesional dan hierarkinya membingungkan.
- Bilah progres unduhan: kartu Pembaruan kini menampilkan bilah, persen, dan "x MB dari y MB" selama mengunduh (bilah tak tentu bila server tak memberi ukuran, "Menghubungkan ke GitHub…" sebelum ada data). Tombol berubah "Mengunduh…" (dulu "Memasang…"), dan Cek ulang dinonaktifkan saat mengunduh. `UpdateChecker.download` menerima callback progres (opsional), laporan dibatasi sekitar 100 kali per unduhan, dan header `Accept-Encoding: identity` dikirim supaya ukuran akurat. Kemajuan disimpan di state terpisah `MainViewModel.downloadProgress` dan dibaca hanya oleh bilah, jadi layar tidak direkomposisi tiap laporan.
- Hierarki tampilan: tiap kartu punya judul + keterangan satu baris; judul bilah atas mengikuti layar aktif ("LagFix (fstrim)" / "Pengaturan"). Utama: hero hanya punya satu aksi primer (belum siap = aksi status, siap = Jalankan), judul "Siap dijalankan", dan baris ringkasan jadwal otomatis; Riwayat menampilkan hasil terakhir berwarna status lalu daftar "Proses terbaru"; Cek pembaruan selalu tombol sekunder. Pengaturan diurutkan Jadwal, Keandalan latar belakang (kini memuat status baterai yang dipindah dari Jadwal), Tampilan, Paksa trim saat reboot, Info & diagnostik; sakelar punya keterangan di bawah label; penjelasan panjang dilipat (kalimatnya tidak diubah). Logika, callback, dan state tidak berubah.
- `DownloadProgressTest`: 9 tes baru (persen/pecahan, format MB, jarak laporan, salinan berlapor, galat baca diteruskan).

## v170
- Laporan CI run 22 (commit v169): semua alat lulus. 158 tes lulus (target v169 tercapai), detekt polos dan typed 0 temuan, SpotBugs 0, ArchUnit 7 aturan tanpa pelanggaran, peringatan kompilator 0, deprecated 0, lint hanya 1 petunjuk (compose-bom 2026.09.00 ke 2026.11.01, disengaja). Pembanding stempel logcat yang sadar pergantian tahun (v169) lolos kompilasi, tes, detekt, SpotBugs, dan lint; efeknya hanya pada log diagnostik dan belum diamati di perangkat.
- Audit kode (tanpa bukti perangkat baru): `LogcatSnapshot` dibaca penuh. Proses dump mentah logcat (`captureRaw`, tombol "Ambil logcat sistem") dibuat langsung lewat Shizuku, tidak lewat `BoundedShell`. Hanya aliran keluarannya yang ditutup; aliran masukan dan galat tidak pernah ditutup, dan proses tidak dihentikan di jalur normal maupun saat penulisan zip gagal, sehingga satu pegangan pipa dan proses jauh Shizuku tertinggal per penekanan tombol. Cacat yang sama dengan `FstrimExecutor.sh` (v165) dan `BoundedShell.run` (v167); dampaknya di perangkat masih dugaan. Ini juga mengoreksi catatan v167 yang menyebut semua proses sudah dibereskan.
- `LogcatSnapshot.kt`: `captureRaw` kini selalu membereskan proses di blok `finally`, sesudah kode keluar dibaca. `BoundedShell.kt`: `release` dijadikan `internal` (isi tidak berubah). Hasil snapshot, isi zip, dan pesan galat tetap sama.
- `BoundedShellReleaseTest`: 2 tes baru untuk `release` yang dipanggil langsung: menutup kedua aliran dan menghentikan proses, serta galat `destroy` ditelan dan aman dipanggil dua kali.
- Audit selesai tanpa perubahan: `copyCapped`, pemformat, `capture`, `writeRawZip`, `section`, `appSideState`, `exitReasons`. Catatan kandidat (belum dikerjakan): `capture` membaca `BootTrimSetting.read()` tanpa batas waktu; bila menggantung, snapshot berikutnya ditolak sampai proses app mati.
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs, lint). Target run berikutnya: 160 tes lulus dan semua alat tetap 0 temuan.

## v169
- Laporan CI run 21 (commit v168): semua alat lulus. 154 tes lulus (target v168 tercapai), detekt polos dan typed 0 temuan, SpotBugs 0, ArchUnit 7 aturan tanpa pelanggaran, peringatan kompilator 0, deprecated 0, lint hanya 1 petunjuk (compose-bom 2026.09.00 ke 2026.11.01, disengaja). Penangkapan penolakan start layanan saat boot (`BootReceiver.startAfterBoot`) lolos kompilasi, tes, detekt, SpotBugs, dan lint; efeknya di perangkat belum diamati.
- Audit kode (tanpa bukti perangkat baru), mengerjakan kandidat dari v168: stempel logcat `MM-dd HH:mm:ss.SSS` tidak memuat tahun, tetapi `KillCatcher.inWindow` dan `selectNearDeath` membandingkannya sebagai teks polos. Jendela waktu yang melintasi 31 Des ke 1 Jan (awal jendela lebih besar dari akhir) tidak mencocokkan satu baris pun, sehingga berkas diagnostik kill dan seksi logcat Shizuku kosong (sekitar 25 detik per tahun). Bila kematian proses jatuh sesudah pergantian tahun, baris sebelum pergantian juga salah dihitung sebagai sesudah kematian. Kegagalan ini belum teramati di perangkat dan hanya memengaruhi log diagnostik.
- `KillCatcher.kt`: fungsi baru `compareStamps` mengurutkan stempel dengan sadar pergantian tahun (stempel yang lebih kecil dari awal jendela dihitung sesudah pergantian). `inWindow` dan `selectNearDeath` memakainya; `selectNearDeath` kini menerima awal jendela (`from`). `shizukuLogcatItems` ikut sembuh karena memakai `inWindow`. Untuk jendela biasa (tanpa pergantian tahun) hasilnya identik dengan sebelumnya.
- `KillCatcherTest`: 3 pemanggilan lama diberi argumen awal jendela (asersi tidak berubah) dan 4 tes baru ditambahkan: `inWindow` lintas pergantian tahun, `selectNearDeath` dengan kematian sebelum dan sesudah pergantian, serta `shizukuLogcatItems` lintas pergantian.
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs, lint). Logika tes baru diperiksa dengan emulasi di sandbox (gagal pada logika lama, lulus pada logika baru). Target run berikutnya: 158 tes lulus dan semua alat tetap 0 temuan.

## v168
- Laporan CI run 20 (commit v167): semua alat lulus. 150 tes lulus (target v167 tercapai), detekt polos dan typed 0 temuan, SpotBugs 0, ArchUnit 7 aturan tanpa pelanggaran, peringatan kompilator 0, deprecated 0, lint hanya 1 petunjuk (compose-bom 2026.09.00 ke 2026.11.01, disengaja). Pembersihan proses `BoundedShell.run` v167 lolos kompilasi, tes, detekt, SpotBugs, dan lint; efeknya di perangkat belum diamati.
- Audit kode (tanpa bukti perangkat baru): `BootReceiver.onReceive` memanggil `PersistentTrimService.start()` tanpa penangkap pengecualian. Di Android 12 ke atas OS bisa menolak start layanan latar depan dari proses latar (snapshot v95: pembatasan latar menolak), dan tiga pemanggil lain (`startIfEnabled`, `ensureShowing`, tile) sudah menangkap penolakan itu. Saat boot, `LagFixApp.startIfEnabled` menangkapnya, tetapi `BootReceiver` yang berjalan di proses dan kondisi yang sama melemparnya, sehingga proses jatuh saat boot. Kegagalan ini belum teramati di perangkat; perbaikannya defensif.
- `BootReceiver.kt`: fungsi baru `startAfterBoot` menjalankan start hanya bila toggle aktif dan mengembalikan kegagalan apa pun apa adanya (tidak dilempar). Bila ditolak, dicatat satu baris logcat mentah (kata kunci `LIFECYCLE`, pengecualian apa adanya, plus stacktrace). Jalur sukses identik dengan sebelumnya; dua start per boot (`BootReceiver` dan `LagFixApp`) sengaja tidak diubah.
- Tes baru `BootReceiverStartTest` (4 tes, tanpa Android): toggle mati tidak memulai apa pun, toggle hidup memulai tepat sekali, pengecualian yang ditolak dikembalikan sama persis dan tidak dilempar, `SecurityException` juga tertangkap.
- Audit selesai tanpa perubahan: `ProcessCatcher` (seluruh isi coroutine IO sudah dibungkus `runCatching`), `CatchJournal`, `LogBuffer`, `RecentsExclusion`/`LeaveGuard` (pasangan `beginWork`/`endWork` seimbang), `UpdateChecker`, widget, tile, dan `PersistentTrimService` (bug notifikasi persisten tetap terbuka dan tidak disentuh).
- Catatan kandidat (belum dikerjakan, dampak sangat kecil): `KillCatcher.inWindow`/`selectNearDeath` dan `shizukuLogcatItems` membandingkan stempel logcat `MM-dd HH:mm:ss.SSS` sebagai teks, sehingga jendela yang melintasi 31 Des ke 1 Jan tidak mencocokkan satu baris pun (sekitar 25 detik per tahun, hanya log diagnostik).
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs, lint). Target run berikutnya: 154 tes lulus dan semua alat tetap 0 temuan.

## v167
- Laporan CI run 19 (commit v166): semua alat lulus. 146 tes lulus (target v166 tercapai), detekt polos dan typed 0 temuan, SpotBugs 0, ArchUnit 7 aturan tanpa pelanggaran, peringatan kompilator 0, deprecated 0, lint hanya 1 petunjuk (compose-bom 2026.09.00 ke 2026.11.01, disengaja). Perbaikan `refresh()`/`runNow()` v166 lolos kompilasi dan tes; efeknya di perangkat belum diamati.
- Audit kode (tanpa bukti perangkat baru): `BoundedShell.run` hanya memanggil `destroy()` saat batas waktu terlewati. Pada jalur normal proses tidak dihentikan dan aliran masukan/galatnya tidak ditutup, sehingga satu pegangan pipa (dan, lewat Shizuku, satu proses jauh) tertinggal pada setiap pemanggilan. `BoundedShell` dipakai `ProcessCatcher`/`OwnLogcat` (tiap capture), `LogcatSnapshot`, `KillCatcher`, dan `LogBuffer`. Ini cacat yang sama dengan `FstrimExecutor.sh` pada v165. Dugaan (belum terbukti di perangkat): proses jauh Shizuku menahan pegangan sampai `destroy()` atau proses aplikasi mati.
- `BoundedShell.kt`: `run` kini membungkus pekerjaannya dengan `try/finally` yang memanggil fungsi privat `release` (tutup masukan, tutup galat, `destroy()`). Kode keluar tetap dibaca lebih dulu, hasil dan exception asli tidak berubah, galat saat bersih-bersih ditelan. Dengan ini semua titik pembuatan `Process` di aplikasi (`FstrimExecutor.sh`, `LogcatSnapshot.shizukuProcess`, `OwnLogcat`) selalu dibereskan.
- Tes baru `BoundedShellReleaseTest` (4 tes, proses tiruan tanpa Shizuku): jalur normal membereskan proses setelah kode keluar dibaca, jalur batas waktu menghentikan pembaca dan membereskan proses, `destroy()` yang gagal tidak mengubah hasil, dan exception dari `start` tetap diteruskan.
- Audit `LagFixTileService.captureListening` selesai tanpa perubahan: `CrashLogger.logDiagnostic` membungkus tulisnya dengan `runCatching`, jadi coroutine lepas di sana tidak bisa menjatuhkan aplikasi.
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs, lint). Target run berikutnya: 150 tes lulus dan semua alat tetap 0 temuan.

## v166
- Laporan CI run 18 (commit v165): semua alat lulus. 141 tes lulus (target v165 tercapai), detekt polos dan typed 0 temuan, SpotBugs 0, ArchUnit 7 aturan tanpa pelanggaran, peringatan kompilator 0, deprecated 0, lint hanya 1 petunjuk (compose-bom 2026.09.00 ke 2026.11.01, disengaja). Pembersihan proses Shizuku v165 lolos kompilasi dan tes; efeknya di perangkat belum diamati.
- Audit kode (tanpa bukti perangkat baru): `MainViewModel.refresh()` membaca status "sedang berjalan" sebelum pembacaan lambat (binder Shizuku dan PackageManager) lalu menulisnya kembali sesudahnya. Bila `runNow()` selesai di jendela itu, `refresh()` (dipanggil tiap aplikasi dibuka kembali) menimpa status selesai dengan status "sedang berjalan" yang basi. Tidak ada tempat lain yang mengembalikannya, jadi tombol Jalankan macet dan ketukan berikutnya ditolak sampai proses aplikasi mati. Peluangnya kecil (selebar lama pembacaan), tetapi akibatnya menetap.
- Audit kode (defensif, kegagalan belum teramati): `runNow()` tidak punya penangkap pengecualian di coroutine IO, sehingga kegagalan tak terduga (mis. dari `Scheduler.notifyChanged`) menjatuhkan aplikasi dan status "sedang berjalan" tak pernah dikembalikan.
- `MainViewModel.kt`: fungsi top-level baru `mergeUiState` menggabungkan hasil baca dengan state saat ini pada saat penulisan (status berjalan, cek pembaruan, unduhan). `refresh()` kini membaca dulu, lalu menggabungkan. `runNow()` dibungkus `try/catch/finally`: kegagalan dicatat apa adanya (logcat dan satu baris Riwayat `<Kelas>: <pesan>`), pembatalan dilempar ulang, dan status berjalan selalu dikembalikan di `finally`. Jalur normal tidak berubah (urutan, hasil, Riwayat, dan toast sama).
- Tes baru `UiStateMergeTest` (5 tes, tanpa Android): hasil baca dari data baru, field aksi dari state saat ini, status basi diabaikan, parameter `running` memaksa nilai, dan data baru null.
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs, lint). Target run berikutnya: 146 tes lulus dan semua alat tetap 0 temuan.

## v165
- Laporan CI run 17 (commit v164): semua alat lulus. 137 tes lulus (target v164 tercapai), detekt polos dan typed 0 temuan, SpotBugs 0, ArchUnit 7 aturan tanpa pelanggaran, peringatan kompilator 0, deprecated 0, lint hanya 1 hint compose-bom (disengaja). Efek perbaikan latar Glass v164 pada kelancaran belum terukur karena belum ada berkas diag frame metrics dari APK v164.
- Audit kode (tanpa bukti perangkat baru): `FstrimExecutor.sh` membaca keluaran lalu menunggu proses selesai, tetapi proses Shizuku tidak pernah dihentikan dan aliran masukan/galatnya tidak ditutup, baik pada jalur normal maupun saat pembacaan gagal di tengah (pipa putus, thread dihentikan). Akibatnya shell bisa tertinggal dan pegangan pipa menumpuk satu per `sm fstrim` (pada mode radikal: tiap menit).
- `FstrimExecutor.kt`: pembacaan dipindah ke fungsi `collect(Process)` yang selalu menutup masukan/galat dan memanggil `destroy()` di `finally`. Hasil (kode keluar dan teks) serta exception aslinya tidak berubah; galat saat bersih-bersih ditelan. Bacaan tanpa batas waktu sengaja tidak diubah (tidak dipindah ke `BoundedShell`, karena kode keluar proses Shizuku hilang di v135).
- Tes baru `FstrimExecutorCollectTest` (4 tes, proses tiruan tanpa Shizuku): hasil dan kode keluar, kode keluar non-nol, exception asli tetap dilempar dan proses tetap dibereskan, serta `destroy()` yang gagal tidak menutupi hasil.
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs, lint). Target run berikutnya: 141 tes lulus dan semua alat tetap 0 temuan.

## v164
- Laporan CI run 16 (commit v163): semua alat lulus. 135 tes lulus (target v163 tercapai), detekt polos dan typed 0 temuan, SpotBugs 0, ArchUnit 7 aturan tanpa pelanggaran, peringatan kompilator 0, deprecated 0, lint hanya 1 hint compose-bom (disengaja).
- Diag frame metrics 20 Nov 2026 (INFINIX X6855, tema Glass, 944 frame): semua frame melewati anggaran 8,3 ms pada 120 Hz; p50 total 23,2 ms, p99 60,8 ms; rerata tahap menggambar 3,0 ms, perintah GPU 3,4 ms, swap buffer 4,0 ms. Pola yang sama muncul pada sesi 18 Nov 2026 (704 frame, p50 23,1 ms).
- `Design.kt`: latar tema Glass sebelumnya menggambar empat lapis gradien layar penuh (satu vertikal, tiga radial) pada setiap frame saat layar bergerak. Kini digambar sekali ke bitmap kecil (1/8 resolusi, parameter gradien sama persis) lalu satu kali menggambar bitmap per frame, dengan pola yang sama seperti latar Neo sejak v145. Tampilan dimaksudkan identik; periksa dengan mata apakah ada pita warna atau pergeseran cahaya.
- `FrameJank.kt`: berkas diag frame metrics kini juga mencatat durasi GPU per frame (tahap `gpu`, Android 12 ke atas), rerata total (`avg`), dan jumlah frame di atas 16,667 ms (`over60hz`, tidak bergantung pada refresh rate yang terbaca). Dengan itu dugaan beban GPU bisa dibuktikan atau dibantah dari angka mentah di HP.
- `FrameJankTest.kt`: dua tes baru (`over60hz`, `gpu` sebagai tahap terakhir) dan tiga asersi disesuaikan dengan format baru.
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs, lint). Target run berikutnya: 137 tes lulus dan semua alat tetap 0 temuan. Efek pada kelancaran baru terbukti setelah APK dipasang dan diag frame metrics baru dikirim.

## v163
- Laporan CI run 15 (commit v162): semua alat lulus. detekt typed turun dari 17 ke 0 temuan (target v162 tercapai), detekt polos 0, SpotBugs 0, ArchUnit 7 aturan tanpa pelanggaran, 131 tes lulus, peringatan kompilator dan deprecated 0, APK terbentuk; lint hanya satu hint (compose-bom, disengaja).
- Atas izin pemilik proyek untuk menyentuh semua berkas (termasuk yang dilindungi) dalam beberapa batch yang wajar, batch ini memperbaiki cacat nyata hasil audit kode latar; tidak ada bukti perangkat baru, jadi bug notifikasi persisten belum disentuh.
- `TrimWorker.kt`: run manual dari widget saat Shizuku belum siap dulu berakhir dengan `Result.retry()`, sehingga WorkManager mengulangnya tanpa batas (toast dan satu baris Riwayat "dilewati" tiap ulang, bahkan berjam-jam kemudian). Kini run manual cukup satu catatan dan satu toast; rantai interval radikal tetap lanjut ke tik berikutnya dan jadwal periodik tetap `retry` seperti semula.
- `TrimWorker.kt`: pengecualian tak terduga di dalam worker kini ditangkap di batas `doWork()` (pembatalan WorkManager tetap dilempar ulang), dicatat apa adanya di logcat dan Riwayat, dan rantai interval radikal tetap dijadwalkan; sebelumnya rantai itu bisa berhenti diam-diam.
- `Scheduler.runOnce`: kerja manual dibuat unik (kebijakan KEEP), jadi ketukan ganda pada widget tidak lagi memulai dua `sm fstrim` paralel.
- `Prefs.kt`: `record()` dikunci (`synchronized`) karena membaca lalu menulis ulang log riwayat; worker dan ViewModel yang menulis bersamaan bisa menghilangkan satu baris. Format baris, kunci, dan nilai bawaan tidak berubah.
- `CrashLogger.kt`: bila penulisan lewat MediaStore gagal sesudah baris dibuat, baris `IS_PENDING` 0 byte kini dibuang (dulu tertinggal yatim); exception aslinya tetap dilempar ulang ke jalur cadangan seperti sebelumnya.
- Tes baru `TrimWorkerPolicyTest` (4 tes) mengunci kebijakan akhir worker saat Shizuku belum siap.
- Belum dijalankan di CI (kompilasi, tes, detekt, SpotBugs). Target run berikutnya: 135 tes lulus dan semua alat tetap 0 temuan.

## v162
- Laporan CI run 14 (commit v161): SpotBugs kembali berjalan (SARIF terbentuk, 0 temuan), jadi perbaikan jalur kelas v161 terbukti. detekt typed turun dari 41 ke 17 temuan persis seperti diperkirakan, tanpa temuan baru; 131 tes lulus, peringatan kompilator dan deprecated 0, APK terbentuk.
- Atas izin pemilik proyek, 17 temuan sisa ditutup di 8 berkas: `CatchJournal`, `KillCatcher`, `LogBuffer`, `MainActivity`, `RecentsExclusion`, serta tiga berkas yang biasanya dilindungi (`PersistentTrimService`, `FstrimExecutor`, `UpdateChecker`). Pola sama seperti v161: template log yang menyisipkan nilai nullable kini memakai `?: "null"` eksplisit, keluaran identik; rule `NullableToStringCall` tetap aktif.
- `PersistentTrimService` hanya berubah pada string log setelah `startForeground()`; alur, channel, dan keputusan servis tidak disentuh. `UpdateResult` (`UpdateChecker.kt`) menjadi `sealed interface`; pemakaian `is` dan `when` tidak berubah.
- `MainActivity.kt`: teks error daftar log memakai `loadError.orEmpty()` karena properti delegasi tidak bisa di-smart-cast; cabang itu hanya dimasuki saat nilainya tidak null, jadi tampilan sama.
- Belum dijalankan di CI (kompilasi, tes, detekt typed). Target run berikutnya: detekt typed 0 temuan. Perilaku aplikasi tidak berubah.

## v161
- Laporan CI run 13 (commit v160): Tahap D2 terbukti. Pesan deprecated Gradle/AGP/plugin 0, peringatan kompilator 0, detekt polos 0 temuan, 131 tes lulus, APK terbentuk, lint hanya satu hint (compose-bom, disengaja). Dua hal tersisa: SpotBugs `NOT VERIFIED` dan `detektDebug` (jaring typed) yang kini berjalan dan melaporkan 41 temuan pertama.
- SpotBugs: dengan Kotlin bawaan AGP 9 kelas hasil kompilasi tidak lagi ada di `build/tmp/kotlin-classes/debug`, sehingga SpotBugs berhenti dengan "No files to analyze could be opened". `config/spotbugs/spotbugs.gradle.kts` kini mengambil direktori kelas dari keluaran task `compileDebugKotlin` (dengan jalur cadangan dan pindai `MainActivity.class`) dan mencatat jalur nyatanya sebagai `SPOTBUGS_DIAG` di log laporan.
- detekt typed: 39 temuan `NullableToStringCall` adalah template log/diagnostik yang menyisipkan nilai nullable; teks "null" memang keluaran mentah yang diinginkan. Diperbaiki di sumber dengan `?: "null"` eksplisit (keluaran identik) di `OwnLogcat.kt` (4), `ProcessCatcher.kt` (7), `LogcatSnapshot.kt` (10) dan `BootTrimSetting.kt` (2). Rule tidak dimatikan.
- `BootTrimReading` (`BootTrimSetting.kt`) menjadi `sealed interface` (temuan `AbstractClassCanBeInterface`); pemakaian `is`, `==` dan `when` tidak berubah. Di `LogcatSnapshot.kt` blok catch dump mentah memakai variabel lokal `failure` alih-alih membaca ulang `shellError`.
- Belum diperbaiki (sengaja): 8 temuan di `CatchJournal`, `KillCatcher`, `LogBuffer`, `MainActivity`, `RecentsExclusion` (batas jumlah berkas per batch) dan 9 temuan di berkas yang dilindungi (`PersistentTrimService`, `UpdateChecker`, `FstrimExecutor`; butuh keputusan pengguna).
- Belum dijalankan di CI (kompilasi, tes, SpotBugs, detekt typed). Perilaku aplikasi tidak berubah.

## v160
- Laporan CI run 12 (commit v159): detekt 2.0.0-alpha.6 berjalan (0 temuan), pesan deprecated `ReportingExtension.file` hilang, 131 tes lulus, APK terbentuk. `detektDebug` gagal validasi config: rule set `standard-library` ada di panduan migrasi "Next" tetapi belum ada di alpha.6. Lint melaporkan dua hint baru karena ada rilis baru (compose-bom 2026.11.01, lifecycle-viewmodel-ktx 2.11.1).
- `config/detekt/detekt-typed.yml`: tiga rule (`ArrayPrimitive`, `ForEachOnRange`, `MapGetWithNotNullAssertionOperator`) dikembalikan ke rule set aslinya; rename `UnusedImport` dipertahankan karena diterima alpha.6.
- Tahap D2: `gradle.properties` tidak lagi mematikan Kotlin bawaan AGP dan DSL baru (`android.builtInKotlin=false`, `android.newDsl=false` dihapus). Plugin `org.jetbrains.kotlin.android` dilepas dari `build.gradle.kts` akar dan `app/build.gradle.kts`; versi Kotlin dipatok lewat classpath `kotlin-gradle-plugin:2.4.10`. Skrip laporan membaca versi Kotlin dari plugin compose.
- `lifecycle-viewmodel-ktx` naik ke 2.11.1. compose-bom sengaja tetap 2026.09.00: 2026.11.01 membawa Compose 1.13 dan Material 3 1.5, perlu keputusan dan cek visual tersendiri.
- Belum dijalankan di CI. Build utama kini memuat perubahan toolchain, jadi hasil run berikutnya menentukan. Aplikasi tidak berubah selain patch lifecycle.

## v159
- Laporan CI run 11 (commit v158): semuanya hijau dan Tahap C terbukti: compileSdk dan targetSdk 37, lint tanpa isu (tujuh hint hilang), 131 tes unit lulus, peringatan kompilator 0, APK debug terbentuk, detekt/detekt typed/ArchUnit/SpotBugs 0 temuan. Sisa target: tiga pesan deprecated (`android.newDsl=false`, `android.builtInKotlin=false`, `ReportingExtension.file`).
- Tahap D1: detekt dimigrasikan dari 1.23.8 ke 2.0.0-alpha.6 (plugin `dev.detekt`; sejak alpha.3 mendukung built-in Kotlin AGP 9, dan alpha.4 dibangun dengan Kotlin 2.4). `build.gradle.kts` dan `app/build.gradle.kts` memakai impor, ekstensi lazy, dan laporan `checkstyle` baru (laporan txt dihapus di detekt 2). Plugin tetap hanya dipasang saat `-Plagfix.detekt=true`, jadi build dan rilis tidak bergantung padanya.
- `config/detekt/detekt.yml`: `ForbiddenImport` memakai kunci `forbiddenImports`. `config/detekt/detekt-typed.yml`: `UnusedImports` menjadi `UnusedImport`; tiga rule stdlib (`ArrayPrimitive`, `ForEachOnRange`, `MapGetWithNotNullAssertionOperator`) pindah ke rule set `standard-library`. Aturan tidak dilonggarkan.
- `.github/scripts/laporan-untuk-claude.sh`: versi detekt dibaca dari id plugin baru.
- Belum dijalankan di CI (resolusi plugin, konfigurasi detekt 2, dan validasi config belum terverifikasi). Aplikasi tidak berubah. Pecahan Tahap D berikutnya (D2): hapus opt-out `newDsl`/`builtInKotlin` dan plugin `kotlin.android`.

## v158
- Build run 131 (v157) merah di langkah tes unit: satu galat kompilasi di `RecentsExclusion.kt` baris 48. Dengan compileSdk 37, `ActivityManager.AppTask.getTaskInfo()` ditandai nullable di android.jar, sehingga `it.taskInfo.baseIntent.flags` ditolak. Resolusi dependensi dan pemeriksaan metadata AAR untuk Tahap C lolos.
- Perbaikan: `recentsReadBack` kini memakai `it.taskInfo?.baseIntent?.flags`. Fungsi `recentsReadBackLine` sudah menangani nilai null ("baseIntent=null"), jadi jalur normal identik dan tes tidak berubah. Tidak ada pemakaian `taskInfo` lain di sumber.
- Belum dijalankan di CI. Build berhenti di kompilasi Kotlin, jadi kompilasi tes, tes, APK, dan lint belum terlihat; galat atau peringatan baru dari compileSdk 37, Compose 1.12, atau Material 3 1.4.0 masih mungkin muncul.

## v157
- Laporan CI run 9 (commit v156): semuanya hijau (122 tes unit lulus, APK debug terbentuk, detekt/detekt typed/ArchUnit/SpotBugs 0 temuan, peringatan kompilator 0). Perbaikan v156 terbukti: tujuh UseKtx di `Prefs.kt` hilang, lint tanpa error dan tanpa warning. Sisa target: tujuh hint lint (enam GradleDependency, satu OldTargetApi) dan tiga pesan deprecated.
- Tahap C: `app/build.gradle.kts` menaikkan compileSdk dan targetSdk dari 35 ke 37, compose-bom 2024.10.01 ke 2026.09.00, core-ktx 1.13.1 ke 1.19.1, activity-compose 1.9.3 ke 1.13.0, lifecycle-viewmodel-ktx 2.8.7 ke 2.11.0, work-runtime-ktx 2.9.1 ke 2.12.0 (angka sesuai saran lint di laporan). Compose 1.12 mewajibkan compileSdk 37 dan AGP 9.2.0 ke atas; AGP proyek 9.5.0. Kode produksi (`app/src/main`) tidak diubah. Perilaku API 37 hanya aktif di Android 17 ke atas, jadi perangkat Android 16 tidak terpengaruh oleh targetSdk 37; telaah sumber untuk perubahan API 37 tidak menemukan paparan.
- `config/spotbugs/spotbugs.gradle.kts`: classpath `android.jar` untuk SpotBugs kini mencoba `android-37.0`, `android-37`, lalu `android-35`, supaya selaras dengan compileSdk baru.
- `app/lint.xml`: hanya komentar yang diperbarui; aturan tidak berubah (GradleDependency dan OldTargetApi tetap informational).
- Tes baru `LogLineParserTest` (9 tes): mengunci kontrak baris riwayat antara `Prefs.record()` dan `parseLogLine` (token trigger, token telat, baris lama tanpa trigger, pesan kosong, baris tak terbaca) serta `formatInterval`. Audit statis tidak menemukan cacat pada format tulis dan baca riwayat.
- Belum dijalankan di CI (kompilasi, resolusi dependensi, lint, tes, SpotBugs belum terverifikasi). Risiko visual: Compose 1.7 ke 1.12 dan Material 3 1.3 ke 1.4.0 dapat menggeser tampilan bawaan; perlu dicek di perangkat. Tahap D (detekt 2.x dan penghapusan opt-out `newDsl`/`builtInKotlin`) belum dikerjakan.

## v156
- Laporan CI run 8 (commit v155): build hijau (122 tes unit lulus dengan mockito 5.24.0, APK debug terbentuk, detekt/detekt typed/ArchUnit 1.5.1/SpotBugs 0 temuan). Perbaikan v155 terbukti: deprecated `Task.project` dan dua NewerVersionAvailable hilang. Lint tinggal tujuh error, semuanya UseKtx di `Prefs.kt`.
- Atas perintah user ("Prefs boleh"), `Prefs.kt` diperbaiki hanya pada baris yang dilaporkan lint: enam setter (`themeMode`, `enabled`, `intervalMinutes`, `radicalInterval`, `scheduleAnchorMs`, `persistentServiceEnabled`) dan `record()` kini memakai `SharedPreferences.edit { ... }`. Perilaku identik (`edit {}` = `edit()` + aksi + `apply()`); kunci, nilai default, urutan penulisan, dan format log tidak berubah.
- Peringatan kompilator `Project.android(...)` deprecated di `app/build.gradle.kts` bersifat intermiten (run 6 dan 8 ada, run 7 tidak) dan berakar pada `android.newDsl=false`; hilang di Tahap D.
- Belum dijalankan di CI. Perilaku aplikasi tidak berubah.

## v155
- Laporan CI run 7 (commit v154): build hijau (122 tes unit lulus, APK debug terbentuk, detekt/detekt typed/ArchUnit/SpotBugs 0 temuan, peringatan kompilator 0). Perbaikan v154 terbukti: lima flag AGP yang dihapus tak lagi dicetak sebagai deprecated, dan UseKtx turun dari 16 menjadi 10.
- Tiga UseKtx tersisa di berkas non-terlarang diperbaiki dengan `SharedPreferences.edit { ... }` (apply di akhir, perilaku identik): `CatchJournal.kt`, `KillCatcher.kt`, dan `RecentsExclusion.kt` baris 161 (tiga `put*` dalam satu apply; pembacaan `getInt` terjadi sebelum apply, sama seperti sebelumnya).
- `config/spotbugs/spotbugs.gradle.kts`: `project.configurations` di dalam `CommandLineArgumentProvider` (dijalankan saat eksekusi, dihitung `Task.project` saat eksekusi, deprecated dan gagal di Gradle 10) diganti dengan `projectConfigurations` yang dibaca saat konfigurasi. Skrip diuji terkompilasi di Gradle 8.14.3.
- `app/build.gradle.kts`: dependensi tes `mockito-core` 5.23.0 menjadi 5.24.0 dan `archunit` 1.3.0 menjadi 1.5.1 (menghapus dua NewerVersionAvailable; hanya classpath tes).
- Belum dikerjakan: tujuh UseKtx di `Prefs.kt` (DO-NOT-TOUCH, perlu perintah user), sehingga lint tetap merah dengan 7 error. Sisa deprecated bergantung Tahap D.
- Belum dijalankan di CI. Perilaku aplikasi tidak berubah.

## v154
- Laporan CI run 6 (commit v153): build hijau (122 tes unit lulus, APK debug terbentuk, detekt/detekt typed/ArchUnit/SpotBugs 0 temuan), jadi perbaikan plugin Kotlin v153 berhasil. Temuan baru dari lint AGP 9.5.0: 16 UseKtx dan 2 NewerVersionAvailable (semua dihitung error karena warning dianggap error).
- Tujuh dari enam belas isu UseKtx (di empat berkas) diperbaiki di sumbernya dengan padanan KTX yang perilakunya identik: `SharedPreferences.edit { ... }` (apply di akhir, sama seperti `.edit()...apply()`) di `Design.kt` dan `RecentsExclusion.kt` (dua tempat), `String.toUri()` di `MainActivity.kt` (dua tempat) dan `MainViewModel.kt`, serta `Int.toDrawable()` di `Design.kt`. Impor yang tak terpakai (`ColorDrawable`, `Uri` di `MainViewModel.kt`) dihapus. `RecentsExclusion.checkBreaker` tetap menulis dua kunci secara atomik dalam satu apply; bila pembacaan kill timestamp melempar galat, tidak ada yang ditulis (sama seperti sebelumnya).
- `gradle.properties`: lima flag AGP yang dicetak "deprecated" oleh laporan dihapus karena proyek tak memakainya (tak ada resValue, targetSdk eksplisit 35, R tak dipakai di const/when/anotasi/tes, tak ada uses-sdk di manifest, R8 mati): defaults.buildfeatures.resvalues, sdk.defaultTargetSdkToCompileSdkIfUnset, enableAppCompileTimeRClass, usesSdkInManifest.disallowed, r8.optimizedResourceShrinking.
- Belum diselesaikan (dicatat di PROJECT_STATE): 7 UseKtx di `Prefs.kt` (DO-NOT-TOUCH, perlu perintah user), 2 UseKtx lain (`CatchJournal.kt`, `KillCatcher.kt`) karena batas 5 berkas per batch, 2 NewerVersionAvailable (mockito, archunit), serta deprecated yang bergantung pada Tahap D (`android.builtInKotlin`, `android.newDsl`, `ReportingExtension.file` dari detekt 1.23.8, peringatan `Project.android`) dan satu `Task.project` di skrip SpotBugs.
- Belum dijalankan di CI. Perilaku aplikasi tidak berubah.

## v153
- Build v152 gagal di `build.yml` (run 126) sebelum satu pun kode dikompilasi: Gradle tidak menemukan plugin `org.jetbrains.kotlin.android` versi 2.4.10 di Google, Maven Central, maupun Plugin Portal (yang dicari adalah artefak marker plugin, bukan modul Kotlin-nya). Penyebab marker tidak ditemukan belum terbukti karena sandbox tidak bisa menjangkau repositori. Modul `kotlin-gradle-plugin:2.4.10` tercantum di Maven Central (rilis 14 Juli 2026), jadi `settings.gradle.kts` kini mengarahkan plugin `org.jetbrains.kotlin.android` dan `org.jetbrains.kotlin.plugin.compose` langsung ke modulnya (`kotlin-gradle-plugin` dan `compose-compiler-gradle-plugin`) lewat `resolutionStrategy.eachPlugin`, sehingga tidak lagi bergantung pada marker. Hanya berlaku untuk permintaan berversi di `build.gradle.kts` akar; versi Kotlin tetap 2.4.10 dan tetap diatur di satu tempat.
- Diuji lokal dengan Gradle 8.14.3 secara offline: skrip settings terkompilasi, dan Gradle kini meminta `org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.10` (sebelumnya marker). Resolusi nyata dan kompilasi tetap belum terbukti sampai CI berjalan.
- Tidak ada perubahan kode aplikasi (`app/src`), tampilan, atau versi toolchain. Lanjutan pengecualian toolchain v152. Belum dijalankan di CI.

## v152
- Migrasi toolchain tahap B (perintah user "Lanjut B"): Android Gradle plugin 8.7.3 menjadi 9.5.0, Gradle 8.9 menjadi 9.6.0 (kedua workflow), Kotlin dan plugin Compose 2.0.21 menjadi 2.4.10. Perilaku build lama dipertahankan: Kotlin bawaan AGP dan DSL baru dimatikan (`android.builtInKotlin=false`, `android.newDsl=false`), dan semua default yang berubah di AGP 9.0 dikembalikan ke nilai lama di `gradle.properties`. Heap Gradle naik ke 3 GB. Library (Compose, core, activity, lifecycle, work), compileSdk 35, dan targetSdk 35 belum berubah, jadi 6 info lint versi usang masih tampil.
- `android.kotlinOptions {}` diganti `kotlin { compilerOptions { jvmTarget } }` (nilai sama, JVM 17); sejak Kotlin 2.2 cara lama menjadi galat.
- Plugin detekt 1.23.8 belum resmi mendukung AGP 9, jadi kini dipasang hanya bila `-Plagfix.detekt=true` (dipakai workflow laporan). `build.yml` tidak memuat detekt lagi, sehingga bila detekt bermasalah di toolchain baru, build dan rilis tidak ikut gagal; laporan mencatat `NOT VERIFIED`.
- Laporan: hitungan "info" lint sebelumnya selalu 0 karena salah baca tingkat keparahan (laporan run4 menunjukkan 6 isu tapi 0 info); sudah diperbaiki, dan awalan path runner dibuang dari baris lint.
- Tidak ada perubahan kode aplikasi (`app/src`) dan tampilan. Belum dijalankan di CI.

## v151
- Lint dan detekt dipindah total dari `build.yml` ke workflow laporan `android-artifact.yml` (perintah user). `build.yml` kini hanya menjalankan tes unit dan build; gerbang lint+detekt yang memblokir build dihapus, begitu juga artifact `LagFix-lint-detekt`. Log kegagalan `build.yml` kini hanya berisi galat tes/build.
- Artifact laporan kini satu berkas `laporan-untuk-claude.txt` yang lengkap: penanda proyek, data lingkungan runner (JDK, Gradle, platform SDK, versi AGP/Kotlin/SDK), ArchUnit, SpotBugs, detekt, detekt typed, dan lint dengan rincian penuh (bukan lagi kutipan), tes unit beserta stack tes yang gagal, peringatan kompilator Kotlin, pesan deprecated dari Gradle/AGP/plugin, dan hasil `assembleDebug`. Cukup unggah satu berkas ini ke Claude. Perakit laporan dipindah ke `.github/scripts/laporan-untuk-claude.sh` dan sudah diuji lokal dengan berkas tiruan.
- Deprecated: `MainViewModel.checkUpdate` memakai `PackageInfoCompat.getLongVersionCode` sehingga satu `@Suppress("DEPRECATION")` untuk `versionCode` hilang (nilai sama). Dua `getRunningServices` di `ProcessCatcher` dan `LogcatSnapshot` tetap, karena tidak ada API pengganti untuk membaca layanan milik sendiri. `gradle/actions/setup-gradle` dinaikkan dari v4 (Node.js 20, anotasi deprecated di tiap run) ke v5 di kedua workflow.
- Lint: `GradleDependency` dan `OldTargetApi` dikembalikan dari `ignore` ke `informational` supaya tampil apa adanya di laporan. Naik versi library dan targetSdk belum dilakukan: rilis terbaru lifecycle butuh compileSdk 37 dan AGP 9.2 ke atas, jadi itu migrasi toolchain tersendiri.
- Tidak ada perubahan tampilan. Belum dijalankan di CI.

## v150
- Build v149 gagal di gerbang detekt: aturan `ThrowsCount` menolak fungsi `download` di `UpdateChecker` karena v149 menambah satu `throw` sehingga jadi tiga (maksimal dua). Pembuatan folder unduhan dan pengecekan kode HTTP kini dipindah ke dua fungsi privat (`prepareUpdateDir`, `ensureHttpOk`). Urutan langkah, pesan galat, dan perilaku unduhan sama seperti v149.
- Laporan CI run 2: ArchUnit lulus (0 pelanggaran), tes unit lulus (122 tes), peringatan kompilator Kotlin 0. SpotBugs turun dari 40 ke 1 temuan; sisanya (`PersistentTrimService.kt:116`) lolos dari filter karena letaknya di kelas lambda, bukan di kelas utama; filter kini mencakup kelas dalam. `PersistentTrimService` tidak diubah.
- Detekt typed: 17 temuan `InjectDispatcher` masih muncul walau dimatikan di `detekt-typed.yml`. Rule itu kini dimatikan juga di `detekt.yml` (berkas yang terbukti terbaca), karena menolak `Dispatchers.IO` yang diwajibkan aturan proyek. `detektDebug` kini mencetak berkas konfigurasi yang dipakainya (`DETEKT_TYPED_DIAG`) untuk membuktikan apakah berkas typed ikut terbaca.
- Lint: cek `GradleDependency` dan `OldTargetApi` (6 isu informational) kini diabaikan di `lint.xml` dengan alasan tertulis. Naik versi library dan targetSdk tidak dilakukan karena butuh naik AGP, Gradle, Kotlin, detekt, dan compileSdk bersamaan dan tidak bisa diverifikasi tanpa build; itu menjadi batch tersendiri atas perintah user.
- Tidak ada perubahan tampilan. Belum dijalankan di CI.

## v149
- Laporan CI pertama (workflow laporan v148, run 1) ditindaklanjuti sampai tuntas. Tes unit lulus (122 tes), detekt 0 temuan, peringatan kompilator Kotlin 0. Sisanya dibereskan satu per satu.
- Kode: pembuatan folder unduhan update kini memakai hasil `mkdirs()` (gagal membuat folder = galat jelas) dan penghapusan APK parsial memakai hasil `delete()` (gagal hapus dilampirkan sebagai suppressed, exception asli tetap dilempar ulang). `Prefs`: pembacaan tema tanpa `!!` dan pembacaan log memakai `orEmpty()`. `RecentsExclusion`: safe call yang tidak perlu dihapus. `LogcatSnapshot`: `orEmpty()`. Perilaku normal tidak berubah.
- Aturan ArchUnit "kelas non-UI tidak bergantung pada Compose" memberi 18 pelanggaran palsu karena anotasi `StabilityInferred` yang disisipkan Compose compiler ke setiap kelas; anotasi itu kini dikecualikan. Daftar rincian pelanggaran di laporan dinaikkan dari 8 ke 25 baris.
- Filter SpotBugs: 40 temuan ditriase per titik terhadap sumber. Semuanya artefak kompilator Kotlin/Compose (delegasi state `by rememberSaveable`, fungsi suspend, objek singleton, fire-and-forget di IO), disaring per kelas saja; temuan serupa di kelas lain tetap dilaporkan. Detekt typed: rule `InjectDispatcher` dimatikan karena bertentangan dengan aturan proyek yang mewajibkan `Dispatchers.IO`.
- Tidak dikerjakan: 6 info lint (`OldTargetApi` dan 5 `GradleDependency`). Itu butuh naik AGP, compileSdk, dan Kotlin, tidak bisa dicek tanpa build, dan memang sengaja informational di `lint.xml`.
- Tidak ada perubahan tampilan. Belum dijalankan di CI.

## v148
- Konfigurasi CI/analisis dari proyek Boomly diadaptasi ke LagFix. Workflow baru "Android CI Artifact for Claude" berjalan paralel dengan build dan menghasilkan satu berkas `laporan-untuk-claude.txt` (artifact `LagFix_laporan-untuk-claude_run<N>`, retensi 7 hari) berisi ArchUnit, SpotBugs, detekt, detekt typed (`detektDebug`), lintDebug, tes unit, dan peringatan kompilator Kotlin. Semua langkahnya tidak menggagalkan build; alat yang tidak jalan dicatat `NOT VERIFIED`, bukan lulus.
- `build.yml`: runner dipin ke `ubuntu-24.04` (GitHub memindah `ubuntu-latest` ke Ubuntu 26.04 sampai 19 Nov 2026), ditambah Stale Run Guard (run usang tidak mem-publish rilis), publish rilis berlapis (action lalu cadangan `gh release create` sampai 5 kali), ringkasan run di tab Summary, versi action dinaikkan (checkout v7, setup-java v6, upload-artifact v7, action-gh-release v3). Gerbang lint dan detekt tetap BLOCKING dan tidak diubah; tag, nama rilis, dan nama berkas APK sama seperti sebelumnya.
- Berkas baru: `config/spotbugs/spotbugs.gradle.kts` + `exclude.xml` (hanya aktif dengan `-Plagfix.spotbugs=true`), `config/detekt/detekt-typed.yml` (hanya dibaca `detektDebug`), `ArchitectureTest.kt` (7 aturan arsitektur, hanya melaporkan, tidak pernah menggagalkan tes). `app/build.gradle.kts`: dependency tes ArchUnit 1.3.0, laporan detekt xml/txt dinyalakan, config typed khusus `detektDebug`.
- Tidak ada perubahan tampilan atau perilaku aplikasi. Belum dijalankan di CI.

## v147
- Perbaikan pembaca riwayat start proses di berkas `process_catch`: baris `timestamps` selalu gagal (`UnsupportedOperationException`) di dua HP uji, karena cara mengurutkan peta stempel waktu dari sistem tidak didukung `ArrayMap` milik Android. Kini peta disalin dulu ke daftar biasa sehingga stempel waktu start terbaca; bila masih gagal, barisnya memuat frame penyebabnya, bukan hanya nama kelas galat.
- Berkas `process_catch` kini punya dua bagian baru yang tidak butuh Shizuku. `powerState` mencetak status pengecualian optimasi baterai dan bucket standby app. `observations` adalah jurnal keadaan tiap pengamatan (notifikasi persisten tampil atau tidak, importance proses, status dibatasi di latar belakang), tersimpan lintas proses dan dilipat per keadaan (maksimal 12 baris), sehingga terlihat kapan notifikasi hilang walau buffer logcat sudah tertimpa. Sebabnya: pada berkas 18 Nov di Infinix X6855, proses sudah hidup 20 jam dengan servis tanpa notifikasi, tetapi log hanya menyisakan 3 baris dan Shizuku mati.
- Tidak ada perubahan tampilan. Ditambah 8 tes unit. Belum diuji di perangkat.

## v146
- Tambah pengukur kelancaran layar bawaan untuk membuktikan apakah scroll tema Neumorphism masih tersendat. Saat app dipakai (mis. menggulir Pengaturan), app mencatat waktu render tiap frame, lalu menulis ringkasan angkanya (persentil waktu, jumlah frame yang melewati anggaran waktu, rerata tiap tahap render) ke `Documents/LagFix/LagFix_diag_frame_metrics_*.txt` ketika layar app berhenti terlihat, tema diganti, atau layar diputar. Berkas hanya ditulis bila sesi merekam minimal 120 frame dan maksimal 3 berkas per proses, jadi folder tidak penuh. Isi berkas hanya angka mentah. Tidak ada perubahan tampilan, izin, atau dependency; tema Glassmorphism dan Neumorphism tampil sama seperti v145. Belum diuji di perangkat.

## v145
- Polishing dan optimalisasi lanjutan tema Neumorphism untuk mengurangi scroll yang masih tersendat: bayangan di bawah pelat tidak lagi digambar penuh, latar digambar sekali ke bitmap kecil, dan dekorasi tiap kartu punya layer sendiri sehingga animasi satu kartu tidak menggambar ulang kartu lain. Tombol dan chip kini tenggelam dan timbul secara mulus saat ditekan atau dipilih. Snackbar mengikuti warna anggur. Tema Glassmorphism tidak berubah.

## v144
- Polishing dan optimalisasi tema Neumorphism: bayangan kartu, tombol, chip, dan switch kini digambar sebagai pita tipis yang tidak bertumpuk, jadi jauh lebih ringan di GPU saat menggulir (tampilan tetap sama). Latar jendela kini mengikuti tema, sehingga tema Neumorphism tidak lagi berkedip biru sesaat saat start dingin atau rotasi layar. Tema Glassmorphism tidak berubah.

## v143
- Perbaikan build CI v142: lint menolak posisi knob switch tema Neumorphism yang dianimasikan lewat `Modifier.offset` biasa. Posisi knob kini dihitung di fase layout; tampilan dan animasi tidak berubah.

## v142
- Tambah opsi tema ke-2 "Neumorphism" (hanya mode gelap) di Pengaturan > Tampilan; tema Glassmorphism tetap default dan tampil sama seperti v141. Tema baru memakai burgundy sebagai warna utama dengan sage yang tenang sebagai pendamping dan champagne sebagai aksen tipis. Kartu, tombol, chip, dan switch timbul dari latar yang nadanya beda, dengan dua lapis bayangan gelap, tepi berkilau di kiri-atas, serta sumur cekung untuk lencana status, trek switch, chip terpilih, dan tombol yang sedang ditekan. Judul memakai huruf kaligrafi TeX Gyre Chorus dan isi memakai Caladea (font disertakan di aplikasi, lisensi di `docs/licenses/`). Pilihan tema tersimpan dan langsung berlaku.

## v141
- Uji v140 di Infinix X6850 menunjukkan penutupan layar saat meninggalkan app tidak pernah tercatat ketika Recents dibuka dari dalam app, sehingga kartu LagFix masih bisa digeser pembersih bawaan HP dan prosesnya mati. Kini penutupan juga dipicu saat layar app berhenti terlihat (selain saat tombol Home ditekan), dengan pengaman yang sama; tambahan: tidak menutup saat layar HP dimatikan atau saat layar diputar. Catatan diagnostik `recentsReadBack` kini memuat jumlah panggilan per pemicu, panggilan terakhir, dan teks galat mentah bila ada. Belum diuji di perangkat.

## v140
- Saat layanan latar depan persisten aktif, meninggalkan app (tombol Home atau membuka Recents dari dalam app) kini menutup layar app dan menghapus tasknya, supaya tidak ada kartu LagFix yang bisa digeser pembersih bawaan HP. Efeknya: saat dibuka lagi, app mulai dari tab awal. Penutupan ditahan saat ada proses berjalan (fstrim manual, cek atau unduh update, boot-trim, snapshot logcat), saat app membuka layar lain (setelan, izin, installer), dan di mode multi-window. Ada pemutus otomatis: bila proses mati dalam 10 detik setelah penutupan, fitur ini mati sendiri. Catatan diagnostik `recentsReadBack` kini memuat jumlah dan keputusan terakhirnya. Belum diuji di perangkat.

## v139
- Tidak ada perubahan pada aplikasi. Uji v138 di Infinix X6850 berhasil: berkas `kill_context` kini terbit untuk kematian swipe-up clean. Log menunjukkan LagFix mati sekitar 1 detik setelah dibuka ke Recents langsung dari dalam app (tanpa lewat Home); penyembunyian dari Recents (v133) belum melindungi jalur itu. Keputusan cara menutup celah ini menunggu persetujuan pengguna.

## v138
- Pencatat penyebab kematian proses (`kill_context`) kini juga memeriksa kematian yang dicatat sistem sebagai "OTHER", tidak hanya "SIGNALED". Sebabnya: di Infinix X6850 kematian karena swipe-up clean (pembersih bawaan HP) dicatat sebagai OTHER, sehingga berkas ini tidak pernah terbit di HP itu. Berkas diagnostik 7 Okt malam juga menunjukkan (satu sampel) swipe-up clean masih mematikan LagFix walau app sudah disembunyikan dari Recents (v133).
- Tidak ada perubahan tampilan. Belum diuji di perangkat.

## v137
- Tidak ada perubahan pada aplikasi. Perapian dokumen proyek: riwayat batch v94 sampai v136 dipindah dari `PROJECT_STATE.md` ke `docs/archive/PROJECT_STATE_v94-v136.md` (isi identik, tidak ada yang dibuang) sehingga `PROJECT_STATE.md` susut dari sekitar 297 KB menjadi sekitar 14 KB. Catatan lanjutan untuk sesi berikutnya dibawa ke entri v137.

## v135
- Kode keluar (exit) perintah yang dijalankan lewat Shizuku kini terbaca. Di berkas diagnostik 7 Okt, seksi `logcatShizuku`, `logcatInfo`, dan "Jejak fstrim" selalu menulis `exit=null` walau perintah selesai (perintah lokal tetap `exit=0`), sehingga tak bisa dibedakan dari proses yang tak sempat selesai. Penyebab yang diduga: `exitValue()` proses Shizuku melempar jenis galat yang tak ditangani `waitFor(timeout)` bawaan; kini `exitValue()` dipoll sampai 2 detik. Seharusnya ikut memperbaiki percobaan perbesar buffer logcat (v132), yang sebelumnya tak pernah dianggap sukses karena exit tak terbaca sehingga diulang di tiap pembukaan app.
- Tidak ada perubahan tampilan. Ditambah satu tes unit. Belum diuji di perangkat.

## v134
- Ringkasan snapshot logcat dan berkas diagnostik `process_catch` kini memuat status Recents: jumlah task LagFix dan flag `baseIntent`-nya dibaca balik langsung dari sistem, sehingga terlihat apakah penyembunyian dari Recents (v133) benar-benar terpasang. Sebabnya: pada dump 7 Okt, logcat di HP uji tidak memuat satu pun baris milik app (hanya 11 tag sistem), jadi baris log `RecentsExclusion` tidak bisa dijadikan bukti.
- Tidak ada perubahan perilaku app. Ditambah tiga tes unit. Belum diuji di perangkat.

## v133
- Selama toggle "Layanan latar depan persisten" menyala, LagFix kini disembunyikan dari daftar aplikasi terbaru (Recents). Sebabnya: log mentah menunjukkan pada 3 dari 3 kematian yang tertangkap, menggeser LagFix dari Recents memicu pembunuhan proses oleh modul OEM `TranManualCleanMgr`, lalu notifikasi persisten dibatalkan dan servis tidak dipulihkan. Tanpa kartu di Recents, tidak ada yang bisa digeser. Toggle dimatikan, LagFix kembali tampil di Recents. Penyembunyian diterapkan saat toggle diubah dan setiap kali app dibuka, jadi tetap berlaku walau task baru lahir dari notifikasi, tile, atau widget. Buka LagFix lewat ikon, widget, tile, atau ketuk notifikasi. Teks bantu di bawah toggle ikut diperbarui.
- Efektivitasnya di HP uji belum terbukti: pembersih OEM lain masih bisa membunuh lewat jalur berbeda. Hasil tiap penerapan dicatat apa adanya di logcat (tag `RecentsExclusion`). Ditambah dua tes unit. Belum diuji di perangkat.

## v132
- App kini memperbesar buffer logcat sistem ke 16M secara otomatis (perlu Shizuku aktif), tidak lagi menunggu tombol "Ambil logcat sistem" ditekan. Sebabnya: pada berkas 6 Okt baris logcat yang dibutuhkan pencatat kill untuk dua kematian proses (pid 31286 dan 9172) tidak ada lagi saat dibaca, dan pada snapshot v84 buffer bawaan hanya mencakup sekitar 30 detik. Penyebab pasti hilangnya baris itu belum terbukti. Perbesar dijalankan sekali per proses, sesudah app selesai membaca logcat untuk berkas catcher; perintahnya sama dengan tombol snapshot dan bersifat sementara (kembali normal saat HP dihidupkan ulang). Hasilnya dicatat apa adanya di logcat (tag `LogBuffer`).
- Tidak ada perubahan tampilan. Ditambah empat tes unit. Belum diuji di perangkat.

## v130
- Berkas `process_catch` kini punya dua bagian baru. `logcatInfo` (perlu Shizuku aktif) mencetak apa adanya ukuran buffer logcat (`logcat -g`), dua baris paling tua yang masih ada di buffer, dan dua baris pertama sejak awal jendela waktu, tanpa saringan nama app. Gunanya membedakan apakah buffer log sudah tertimpa atau pembacaan berdasarkan waktu meleset, karena pada HP uji bagian `logcatShizuku` hanya memuat 16 baris yang mulai 3,4 detik setelah proses lahir. `appVersion` mencetak nama dan kode versi APK yang membuat berkas, supaya jelas versi mana yang diuji.
- Tidak ada perubahan perilaku lain. Ditambah empat tes unit. Belum diuji di perangkat.

## v129
- Perbaikan pencatat kill (`kill_context`). Pada berkas 6 Okt, dua dari tiga kematian proses tidak memuat baris yang menunjukkan siapa pembunuhnya, karena app menyimpan 150 baris PERTAMA dari jendela 25 detik dan jatah itu habis sebelum waktu kematian (satu kematian berhenti 10 detik sebelum mati, satu lagi 0,6 detik sebelumnya). Kini app membaca sampai 3000 baris dari logcat dan menyimpan baris yang paling dekat dengan waktu kematian: 100 baris terakhir sampai waktu mati ditambah 50 baris sesudahnya. Isi baris tidak diubah. Baris judul tiap kematian kini juga mencantumkan jumlah baris yang cocok (`matched`) di samping jumlah yang disimpan (`lines`), jadi terlihat bila ada yang terpotong.
- Tidak ada perubahan perilaku lain. Ditambah tiga tes unit dan satu tes diperbarui (batas baris perintah 300 menjadi 3000). Belum diuji di perangkat.

## v128
- Berkas `process_catch` kini punya bagian `logcatShizuku` (perlu Shizuku aktif): baris logcat sistem yang menyebut LagFix atau pid proses itu, mulai satu detik sebelum proses lahir (maksimal 150 baris, disalin apa adanya). Gunanya melihat siapa yang meminta notifikasi layanan persisten tampil dan kapan. Bagian `ownLogcat` kini mencoba lagi tanpa filter pid bila percobaan pertama kosong (di HP uji percobaan pertama mengembalikan 0 baris). Tidak ada perubahan perilaku lain. Ditambah empat tes unit. Belum diuji di perangkat.

## v127
- Berkas `process_catch` kini punya bagian baru `ownLogcat`: baris logcat milik app sendiri yang bertanda `LIFECYCLE`, disalin apa adanya dengan urutan waktu aslinya (maksimal 200 baris terbaru), ditambah satu baris angka mentah di depannya. Dengan begitu terbaca komponen mana yang memulai notifikasi layanan persisten dan apa yang melahirkan proses, tanpa perlu menekan "Ambil logcat sistem" dan tanpa Shizuku. Widget kini juga menulis satu baris logcat tiap menerima broadcast. Tidak ada perubahan perilaku lain. Ditambah lima tes unit. Belum diuji di perangkat.

## v125
- Berkas `process_catch` kini mencantumkan pid, nama proses, dan stempel waktu start pada tiap baris riwayat start proses, ditambah satu baris jangkar waktu. Dengan begitu tiap baris bisa dicocokkan dengan proses tertentu, tidak lagi ambigu. Tidak ada perubahan perilaku lain. Ditambah tiga tes unit. Belum diuji di perangkat.

## v124
- Pencatat baru untuk mencari pelaku yang mematikan app. Setiap kali app menyimpan berkas keadaan prosesnya (`process_catch`), app juga memeriksa kematian proses terbaru yang disebabkan sinyal SIGKILL (maksimal 3, hanya yang belum pernah diperiksa dan masih dalam 12 jam terakhir). Untuk tiap kematian, app menyalin dari logcat sistem (lewat Shizuku) baris yang menyebut nama app, pid, atau kata kunci kill dalam rentang 20 detik sebelum sampai 5 detik sesudah waktu kematian, lalu menyimpannya di `LagFix_diag_kill_context_*.txt` di Documents/LagFix.
- Perlu Shizuku aktif. Kill yang barisnya sudah tertimpa di buffer logcat tidak bisa dibongkar; tombol "Ambil logcat sistem" memperbesar buffer sementara sampai perangkat dihidupkan ulang. Ditambah enam tes unit. Belum diuji di perangkat.

## v123
- Pencatat gabungan untuk semua kondisi notifikasi persisten yang masih belum jelas. Saat panel Quick Settings dibuka, app dibuka, atau jadwal berjalan, app mencatat 1 baris di logcat. Berkas `LagFix_diag_process_catch_*.txt` di Documents/LagFix disimpan hanya pada dua keadaan: (1) proses app baru lahir saat panel QS dibuka atau app dibuka (sekali per proses), atau (2) proses app masih hidup tetapi notifikasi persisten tidak ada padahal toggle menyala (paling sering sekali per 30 menit).
- Isi berkas adalah data mentah tanpa tafsiran: notifikasi aktif segera dan 1,5 detik kemudian, prioritas proses, status pembatasan latar belakang, daftar layanan app, lima riwayat start proses (Android 15 ke atas), dan lima riwayat kematian proses (Android 11 ke atas). Pencatat hanya merekam, tidak memulai atau menghentikan layanan. Ditambah empat tes unit. Belum diuji di perangkat.

## v121
- Perbaikan pemeriksaan kode (detekt) dari build v120: satu angka literal di pembaca baris Riwayat diganti konstanta bernama. Tidak ada perubahan perilaku.
- Pencatat baru untuk kejadian "panel Quick Settings dibuka". Tiap panel dibuka, app menulis 1 baris di logcat. Bila saat itu proses app baru saja lahir (umur kurang dari 10 detik), app juga menyimpan 1 berkas `LagFix_diag_tile_listening_*.txt` di Documents/LagFix, maksimal 1 berkas per proses. Isinya data mentah: pid, umur proses, status toggle layanan persisten, dan dua dump notifikasi aktif (segera dan 1,5 detik kemudian). Pencatat ini hanya merekam, tidak memulai atau menghentikan layanan. Dipakai untuk membuktikan apakah notifikasi persisten muncul lagi karena panel dibuka. Ditambah dua tes unit untuk format isi berkas. Belum diuji di perangkat.

## v120
- Riwayat kini menandai run Otomatis yang terlambat. Bila jarak ke run Otomatis sebelumnya melebihi interval (toleransi 5 menit atau seperlima interval, mana yang lebih besar), baris itu diberi tulisan amber "Terlambat N menit dari jadwal". Berguna saat Android menunda jadwal ketika Doze: run baru tercatat saat HP dinyalakan, dan sekarang keterlambatannya terlihat. Jam di Riwayat tetap waktu run yang sebenarnya. Run Manual tidak ditandai, dan baris lama tetap terbaca. Ditambah tiga tes unit untuk perhitungannya.

## v119
- Saat toggle "Interval radikal" aktif, muncul tiga chip preset cepat: 1 menit, 5 menit, 10 menit. Satu ketukan langsung menerapkan interval itu, jadi tidak perlu mengetik di kolom Kustom. Chip tersembunyi saat toggle mati. Tidak ada perubahan lain.

## v118
- Pengaturan > Jadwal: tambah toggle "Interval radikal (< 15 menit)". Saat aktif, kolom Kustom (menit) menerima nilai mulai 1 menit; interval di bawah 15 menit dijalankan lewat rantai WorkManager sekali-jalan yang menjadwalkan dirinya sendiri setelah tiap run (periodik WorkManager mentok 15 menit). Toggle bebas dinyalakan/dimatikan kapan saja tanpa batasan atau konfirmasi. Saat dimatikan, interval di bawah 15 menit otomatis dinaikkan ke 15 menit dan jadwal kembali periodik biasa. Android tetap bisa menunda jadwal saat Doze, jadi waktu tidak dijamin tepat. Belum diuji di perangkat.

## v116
- Notifikasi layanan persisten kini memakai importance TINGGI (di HP uji terbaca 3, sebelumnya kode meminta MIN). Android tidak mengizinkan app menaikkan importance channel yang sudah ada, jadi dibuat channel baru `lagfix_keep_alive_high` dan channel lama `lagfix_keep_alive` dihapus saat layanan dibuat. Suara, getar, dan lampu dimatikan di level channel (tetap senyap) dan notifikasi tetap tersembunyi di layar kunci. Deskripsi channel disesuaikan (tidak lagi "diminimalkan"). Konsekuensi: setelan channel lama yang pernah diubah di Setelan HP hilang; HP mungkin menampilkan banner pop-up (belum diuji di perangkat). Belum dibuktikan oleh CI dan belum diuji di perangkat.

## v114
- Tidak ada perubahan perilaku. Perbaikan satu temuan detekt dari build v113 (angka literal untuk format heksadesimal di dump log notifikasi diganti konstanta bernama). Isi log tetap sama.

## v113
- Isi file log layanan persisten (`diag_persistent_service`) kini data mentah saja, tanpa kalimat penjelasan atau kesimpulan dari aplikasi. Yang ditulis: status izin notifikasi, importance channel, exception `startForeground()` apa adanya, lalu dua dump mentah daftar notifikasi aktif milik LagFix (id, tag, channel, flags dalam heksadesimal, waktu posting), satu segera dan satu setelah jeda 1,5 detik. Baris logcat `LIFECYCLE` juga memakai format mentah yang sama. Tidak ada perubahan perilaku notifikasi. Belum diuji di HP.

## v112
- Log diagnostik layanan persisten diperbaiki: pada v111 file `diag_persistent_service` memeriksa notifikasi terlalu cepat dan mencatat "TIDAK terlihat" walau notifikasi sebenarnya tampil. Sekarang file ditulis setelah pengecekan ulang 1,5 detik dan memuat kedua hasil (cek segera dan setelah jeda); hasil akhir mengikuti pengecekan terakhir. Bila HP mematikan proses sebelum 1,5 detik, file tidak sempat tertulis (catatan di logcat tetap ada). Tidak ada perubahan perilaku notifikasi. Belum diuji di HP.

## v111
- Pengaturan > kartu Jadwal kini menampilkan peringatan merah bila Android membatasi LagFix berjalan di latar belakang. Status ini terpisah dari tanda centang "Baterai: berjalan tanpa batas" dan bisa membuat notifikasi layanan persisten gagal tampil atau hilang. Tersedia tombol langsung ke Info Aplikasi LagFix; peringatan hilang sendiri setelah pembatasan dicabut dan aplikasi dibuka lagi. Log layanan persisten juga dibuat jujur: tidak lagi mencatat "SUKSES" hanya karena `startForeground()` kembali tanpa error. Yang dicatat sekarang apakah notifikasi benar-benar terlihat (dicek segera, lalu sekali lagi 1,5 detik kemudian di logcat). Belum diuji di HP dan belum menjamin notifikasi tidak hilang lagi. Tanpa Firebase, tanpa dependency atau izin baru.

## v110
- Tidak ada perubahan pada aplikasi. Ditambahkan pemeriksaan pembaruan otomatis lewat Dependabot (`.github/dependabot.yml`): sebulan sekali GitHub membuka pull request bila ada versi baru library atau GitHub Actions. Hanya pemberitahuan: tidak menjalankan build dan tidak mengubah kode utama sampai pull request itu digabung manual. Pembaruan `dev.rikka.shizuku` perlu diverifikasi ulang dulu karena aplikasi memanggil bagian privat Shizuku lewat reflection. Belum terbukti GitHub sudah memprosesnya.

## v109
- Tidak ada perubahan pada aplikasi. Hasil CI v108 terkonfirmasi hijau: tes, lint, detekt, dan build lolos. Laporan lint kini 0 error dan 0 warning, dan temuan informasi `AutoboxingStateCreation` sudah hilang (sisa 6 item informasi yang memang sengaja dibiarkan: versi target Android dan 5 versi library yang lebih baru). Laporan detekt 0 temuan. Larangan impor `runBlocking` dan `GlobalScope` diterima konfigurasi tanpa error, tetapi belum teruji menangkap pelanggaran karena memang tidak ada yang melanggar. Perilaku di perangkat belum diuji. Seluruh antrean yang bisa diamati lint dan detekt kini selesai.

## v108
- Tidak ada perubahan perilaku yang terlihat. Pengawasan kode diperkuat lewat detekt: impor `runBlocking` dan `GlobalScope` kini ditolak (saat ini tidak ada yang memakainya). Penyimpan nomor tab aktif di layar utama memakai state khusus angka (`mutableIntStateOf`), sehingga satu temuan informasi lint (`AutoboxingStateCreation`) seharusnya hilang dari laporan. Belum dibuktikan oleh CI dan belum diuji di perangkat (tab aktif harus tetap bertahan saat layar diputar).

## v107
- Tidak ada perubahan pada aplikasi. Hasil CI v105 dan v106 terkonfirmasi hijau (tes, lint, detekt, build rilis dan debug lolos). Artifact baru `LagFix-lint-detekt-<nomor build>` terbukti terbit dan berisi laporan lengkap: lint melaporkan 0 error dan 0 warning, detekt melaporkan 0 temuan (berkas teksnya kosong karena memang tidak ada temuan; ringkasan metrik ada di `detekt.md`). Perilaku di perangkat belum diuji.

## v106
- Tidak ada perubahan pada aplikasi. Saat build hijau, GitHub Actions kini juga mengunggah laporan lint dan detekt (log mentah, laporan detekt, dan file hasil lint) sebagai artifact tersendiri bernama `LagFix-lint-detekt-<nomor build>`, selain dua artifact APK. Sebelumnya laporan itu hanya terunggah saat build gagal (di dalam `LagFix-fail-log-<nomor build>`, yang tidak berubah). Saat tidak ada temuan, isi laporan memang ringkas.

## v105
- Notifikasi layanan persisten kini memakai saluran berprioritas minimum dan disembunyikan dari layar kunci (sesuai dokumen konfigurasi kedua dari user). Di Pengaturan, kartu Keandalan latar belakang punya tombol baru yang membuka halaman Autostart atau baterai milik Xiaomi, Samsung, atau Huawei; merek lain membuka daftar pengecualian optimasi baterai Android. Bagian alarm 60 detik pada dokumen itu sengaja tidak diterapkan karena melanggar aturan baterai proyek. Perilaku di perangkat belum diuji.

## v104
- Notifikasi layanan latar depan persisten disesuaikan dengan dokumen konfigurasi standar yang diberikan: notifikasi tidak hilang saat diketuk, berkategori layanan, berprioritas rendah, tidak bunyi atau getar ulang saat diperbarui; saluran notifikasi punya nama dan deskripsi yang jelas di Setelan; di Android 14 ke atas tipe layanan diberikan eksplisit. Bagian yang khusus kebijakan Google Play sengaja tidak diterapkan. Perilaku di perangkat belum diuji, dan ini belum terbukti memperbaiki masalah notifikasi yang hilang.

## v103
- Tidak ada perubahan pada aplikasi. Pengawasan kualitas kode kini dipusatkan di lintDebug dan detekt saja: dokumen rencana dan `.cursorrules` disesuaikan, pemeriksaan yang tidak bisa diamati kedua alat itu tidak lagi jadi syarat, dan satu kandidat penguatan (larangan impor `runBlocking` dan `GlobalScope` lewat detekt) dicatat tanpa diaktifkan.

## v102
- Tidak ada perubahan pada aplikasi. Hasil CI v99 terkonfirmasi: rilis `build-84` terbit untuk commit v99, artinya tes, lint, dan detekt lolos dan APK berhasil dibuat (temuan detekt terakhir dari v98 sudah tertutup). Perilaku di perangkat belum diuji.

## v101
- Tidak ada perubahan pada aplikasi. Perapian dokumen proyek: riwayat batch v25 sampai v93 dipindah dari `PROJECT_STATE.md` ke `docs/archive/PROJECT_STATE_v25-v93.md` (isi identik, tidak ada yang dibuang) sehingga `PROJECT_STATE.md` susut dari sekitar 327 KB menjadi sekitar 45 KB, dan aturan kerja di `.cursorrules` disamakan dengan konstitusi pengembangan v3.5.

## v100
- Tidak ada perubahan pada aplikasi. Ditambahkan dokumen rencana `PENDING_CONSTITUTION_PLAN.md` berbasis konstitusi pengembangan yang berlaku: peta aturan ke proyek, audit pagar Android (crash, lifecycle, thread, baterai, keamanan, OOM) dari pembacaan kode, antrean batch berikutnya (cek CI v99, uji perangkat snapshot logcat, penyelidikan notifikasi persisten, perapian dokumen), dan daftar keputusan terbuka.

## v99
- Tidak ada perubahan perilaku aplikasi. Hasil CI v98: build, tes (termasuk tes batas waktu perintah shell baru), dan lint hijau; detekt menemukan 1 baris dokumentasi terlalu panjang pada berkas tes, kini dibungkus menjadi dua baris tanpa mengubah isi tes.

## v98
- Tombol "Ambil logcat sistem" tidak lagi bisa macet selamanya di "Mengambil…": tiap perintah sistem pada ringkasan kini dibatasi waktu (40 detik per perintah, 150 detik total), tombol dilepas otomatis oleh pagar waktu di layar (4 menit), dan ketukan kedua saat snapshot pertama masih berjalan ditolak dengan pesan jelas. Dump mentah (.zip) tetap diambil lebih dulu dan tidak dibatasi.
- Riwayat dan daftar log diagnostik kini hanya menampilkan 5 entri terbaru, sisanya lewat tombol "Tampilkan semua" / "Ringkas". Batas penyimpanan tidak berubah: Riwayat maksimal 30 baris dan daftar log maksimal 50 file terbaru (yang terlama jatuh lebih dulu).

## v97
- Tidak ada perubahan pada aplikasi. Pembetulan catatan v96: pengamatan di HP menunjukkan notifikasi layanan persisten tetap tidak muncul selama aplikasi masih hidup atau terlihat di Recents, walau dipicu dari luar (mis. QS tile); notifikasi hanya muncul bila aplikasi di-swipe/dimatikan lalu ada pemicu eksternal. Karena itu pemasangan ulang saat aplikasi dibuka (v96) belum terbukti membantu, dan penyebab pastinya masih diselidiki.

## v96
- Notifikasi layanan persisten kini dipasang ulang otomatis setiap aplikasi dibuka (bila toggle layanan persisten aktif dan notifikasinya sedang tidak tampil). Penyebabnya: HP membatasi LagFix di latar belakang sehingga Android menolak memunculkan notifikasi itu dari proses yang lahir di latar belakang (mis. setelah pasang pembaruan atau lewat widget), tetapi mengizinkannya saat aplikasi terlihat. Ini tidak menjamin notifikasi bertahan selamanya di latar belakang.

## v94
- Tidak ada perubahan perilaku aplikasi. Hasil CI v93: build, tes, dan lint hijau, dan detekt turun dari 14 ke 2 temuan. Batch penutup perapian detekt: pemecahan teks stempel jam pada `formatStamp12h` kini memakai tiga grup hasil pencocokan (tanggal, jam, menit) tanpa grup teks penuh sehingga tidak melewati batas jumlah elemen destructuring, dan satu baris panjang pada tes pemotongan log dibungkus menjadi beberapa baris tanpa mengubah angka maupun pemeriksaan.

## v93
- Tidak ada perubahan perilaku aplikasi. Hasil CI v92: build, tes, dan lint hijau, dan detekt turun dari 42 ke 14 temuan. Pengumpulan laporan lint dan detekt ke satu artifact log kegagalan terbukti berjalan (satu unduhan). Batch keempat perapian detekt: angka literal pada pencatat crash, daftar log, dan model tampilan diganti konstanta bernama atau konstanta versi Android, baris panjang dipecah, penanganan galat di batas shell dan unduhan diberi alasan tertulis, dan fungsi di model tampilan utama dikurangi dengan memindahkan fungsi yang tidak menyentuh state ke luar kelas. Fungsi pengatur tema yang tidak lagi dipanggil dari mana pun dihapus.

## v92
- Tidak ada perubahan perilaku aplikasi. Hasil CI v91: build dan tes hijau, lint 0 error, dan detekt turun dari 70 ke 42 temuan. Batch ketiga perapian detekt: angka literal pada cek update, pengaturan paksa trim saat reboot, penyimpanan riwayat, dan worker jadwal diganti konstanta bernama; fungsi cek update dan unduh APK dipecah agar tidak bersarang terlalu dalam; penanganan galat di batas jaringan dan shell diberi alasan tertulis.
- Di CI, laporan lint dan detekt kini digabung ke dalam satu artifact log kegagalan (`LagFix-fail-log-<nomor>`), sehingga saat build gagal cukup satu kali unduh. Artifact terpisah `LagFix-lint-detekt-report-<nomor>` dihapus.

## v91
- Tidak ada perubahan perilaku aplikasi. Hasil CI v90: build dan tes hijau, lint 0 error, dan detekt turun dari 134 ke 70 temuan. Batch kedua perapian detekt: angka literal pada format interval dan durasi diganti konstanta bernama, baris panjang di layar utama dan komponen desain dipecah, dan satu pesan galat tes tulis dipisah ke variabel tanpa mengubah teksnya.

## v90
- Tidak ada perubahan perilaku aplikasi. Pemeriksaan lint dibereskan dengan menambahkan aturan backup untuk Android 11 ke bawah (hasilnya tetap tanpa backup). Batch pertama perapian detekt pada kode snapshot logcat: angka literal diganti konstanta bernama, baris panjang dipecah, penangkapan galat di batas shell/I-O diberi alasan tertulis, dan fungsi `capture` dipecah menjadi bagian-bagian lebih kecil dengan isi dan urutan keluaran yang sama.

## v89
- Tidak ada perubahan perilaku aplikasi. Pemeriksaan lint dibereskan: ikon peluncur dipindah ke folder `mipmap-anydpi`, aturan ekstraksi data Android 12+ ditambahkan (hasilnya tetap tanpa backup), dan pengecualian lint yang disengaja kini tercatat beralasan di `app/lint.xml`. Konfigurasi detekt disesuaikan untuk fungsi Compose.

## v88
- Tidak ada perubahan pada aplikasi. Pemeriksaan kualitas kode otomatis (lint dan detekt) di CI kini wajib lolos sebelum APK dibuat dan dirilis; temuannya menggagalkan build dan rinciannya ikut masuk ke log kegagalan.

## v87
- Tidak ada perubahan pada aplikasi. Build v85 gagal di CI karena kode tes tidak terkompilasi (konstanta pola filter belum dikualifikasi nama object); perbaikannya sudah ada di v86 dan rilis ini memastikan perbaikan tersebut ikut dipublikasikan.

## v86
- Snapshot logcat dibuat totalitas, bukan sekadar ringkasan terfilter. Tombol "Ambil logcat sistem" kini menyimpan 2 berkas di Documents/LagFix: ringkasan (.txt) dan dump mentah logcat lengkap tanpa filter (.zip, main+system+events+crash) yang dialirkan langsung ke zip sehingga tidak ada filter yang bisa menyembunyikan bukti dan tidak memenuhi memori. Kegagalan salah satu bagian tidak lagi menggagalkan bagian lain, dan kegagalan dump mentah selalu dilaporkan.
- Ringkasan kini memuat status saat ini yang tidak ikut berputar seperti logcat: status sisi-aplikasi (toggle persisten, notifikasi aktif, servis berjalan, pengecualian baterai, standby bucket), jadwal WorkManager (jobscheduler), notifikasi, servis, appops, baterai, Doze, dan waktu `last-fstrim` dengan presisi detik. Catatan proses mati diperluas dari 10 ke 30.
- Setelah dump, buffer logcat diperbesar ke 16M (sementara, kembali normal saat reboot). Sebelumnya buffer hanya menyimpan sekitar 30 detik terakhir sehingga kejadian beberapa menit lalu sudah hilang. Tekan tombol sekali sebelum menguji dan sekali lagi sesudahnya.
- Perbaikan tes: konstanta pola filter di tes v85 belum dikualifikasi nama object sehingga tes tidak akan terkompilasi.

## v85
- Tombol "Ambil logcat sistem" diperbaiki: bagian "Jejak fstrim oleh sistem" dan "Logcat terkait LagFix" sebelumnya terisi ratusan baris derau karena kata "fstrim"/"lagfix" juga cocok dengan nama paket aplikasi sendiri (com.lagfix.fstrim), sehingga baris yang dicari tergeser. Kini baris yang menyebut nama paket dibuang dari bagian fstrim, dan bagian LagFix hanya memuat baris peristiwa (lifecycle servis persisten, start proses, kill, FGS stop, job). Header snapshot kini mencantumkan zona waktu aplikasi supaya jam `dumpsys mount` (UTC) mudah dibandingkan dengan jam lokal.

## v84
- Pengaturan > Info & diagnostik > Log diagnostik: tombol baru "Ambil logcat sistem". Menyimpan 1 file di Documents/LagFix berisi: alasan proses LagFix terakhir dimatikan Android (Android 11+, tanpa Shizuku), jejak fstrim yang dijalankan sistem (mis. saat boot), serta baris logcat terkait LagFix (siklus layanan persisten, proses dimatikan, FGS dihentikan). Bagian logcat butuh Shizuku siap; tanpa Shizuku, file tetap dibuat dengan bagian alasan proses mati saja. File hanya dibuat saat tombol ditekan (tidak otomatis).
- Kartu "Paksa trim saat reboot": ditambah catatan bahwa trim oleh sistem tidak masuk Riwayat (karena dijalankan Android sendiri), beserta petunjuk mencari jejaknya lewat tombol di atas.

## v83
- Pengaturan: kartu baru "Paksa trim saat reboot". Mengatur setting sistem Android `fstrim_mandatory_interval` ke 1 ms lewat Shizuku supaya Android menjalankan fstrim sendiri saat boot (cara kerja dari aplikasi mFSTRIM; efeknya BELUM diverifikasi di HP ini). Nilai sistem saat ini dibaca dan ditampilkan lebih dulu (tidak menimpa diam-diam), hasil perubahan dibuktikan dengan membaca ulang, dan tombol "Reset ke default Android" menghapus nilainya (nilai ini tetap ada di sistem walau LagFix di-uninstall). Shizuku hanya dibutuhkan untuk membaca/mengubah. Jadwal otomatis tidak berubah.

## v82
- Aksesibilitas (TalkBack): setiap saklar di Pengaturan kini terbaca lengkap dengan namanya dan seluruh barisnya bisa diketuk (minimal 48dp); grafik Statistik punya satu ringkasan yang dibaca TalkBack; judul kartu bisa dilompati sebagai heading; lipatan mengumumkan status terbuka/tertutup; simbol hias (panah, titik, centang) tidak lagi dibacakan. Tampilan hampir tidak berubah (baris saklar sedikit lebih tinggi).

## v81
- Layar saat aplikasi baru dibuka (termasuk splash bawaan Android 12 ke atas) dikunci ke warna gelap midnight yang sama dengan latar aplikasi, supaya tidak ada kilatan warna lain sebelum tampilan utama muncul. Tidak ada perubahan fitur.

## v80
- Riwayat dan Statistik dipoles: garis dasar grafik dibuat lebih terang agar jelas terlihat, garis putus-putus rata-rata kini tetap terlihat saat melintasi batang, batang bersudut membulat, dan ukuran garis mengikuti kepadatan layar sehingga tidak terlalu tipis di HP beresolusi tinggi. Baris Riwayat yang dilewati kini berlabel SKIP (sebelumnya FAIL) agar sesuai dengan legenda Statistik. Data dan format riwayat tidak berubah.

## v79
- Tab Pengaturan dirapikan: 5 kartu menjadi 3 bagian (Jadwal, Keandalan latar belakang, Info & diagnostik). Panduan agar jadwal tetap jalan kini digabung ke Keandalan latar belakang dan Log diagnostik digabung ke Info & diagnostik; keduanya bisa dilipat (tertutup secara bawaan) dengan tombol di dalam kartu. Isi, teks, dan semua tombol tidak berubah.

## v78
- Notifikasi "Layanan latar depan persisten" kini dipulihkan otomatis saat jadwal interval berjalan: di awal dan akhir tiap run, bila toggle aktif tetapi notifikasi tidak tampil (hilang atau diturunkan sistem), notifikasi dimunculkan lagi. Tidak ada timer, alarm, atau file log tambahan. Ini upaya mitigasi, bukan jaminan: ROM tetap bisa mencabutnya lagi atau mematikan proses.

## v77
- Pindah tab dengan geser (swipe): geser ke kiri membuka Pengaturan, geser ke kanan kembali ke Utama, tanpa harus menekan ikon di bawah. Animasi ganti tab sama seperti saat menekan ikon. Menggeser baris chip interval tetap menggulir chip, bukan pindah tab.
- Semua jam kini memakai format 12 jam (AM/PM), mis. "02/10 07:05 PM": Riwayat, sumbu waktu grafik Statistik, ringkasan terakhir dijalankan, dan widget (widget memakai "2/10 7:05 PM" agar baris status tidak terpotong). Riwayat lama tetap terbaca. Nama file log (mis. LagFix_diag_..._073121.txt) tetap 24 jam karena itu nama file, bukan tampilan jam.

## v76
- Perpindahan tab: layar tidak lagi kosong sesaat di antara fade-out dan fade-in. Tab tujuan disiapkan lebih dulu selagi tab lama masih tampil, baru kemudian tab lama memudar dan tab baru muncul. Sentuhan ditahan selama transisi (sekitar 0,3 detik). Hanya animasi ganti tab yang berubah.

## v75
- Perpindahan tab diperbaiki berdasarkan rekaman layar: sebelumnya layar sempat membeku sesaat lalu tab baru muncul tiba-tiba tanpa fade. Sekarang tab lama memudar dulu, baru tab baru disiapkan saat layar tak terlihat berubah, lalu memudar masuk. Hanya animasi ganti tab yang berubah.

## v74
- Perpindahan tab Utama/Pengaturan diperhalus: tab lama memudar dulu, lalu tab baru muncul (total 300 ms), jadi tidak ada lagi isi dua tab yang bertumpuk di tengah transisi. Hanya animasi ganti tab yang berubah.

## v73
- Perbaikan build: v71 dan v72 gagal dikompilasi sehingga tidak ada APK. Fitur M4 (tab memudar, kartu menyesuaikan tinggi, getaran konfirmasi) tetap sama; hanya cara progress "Menjalankan…" memudar yang diganti.

## v71
- Perpindahan tab Utama/Pengaturan kini memudar halus (200 ms). Tiap tab punya posisi gulir sendiri dan selalu mulai dari atas.
- Kartu Status, Riwayat, Statistik, dan Pembaruan menyesuaikan tinggi dengan halus saat isinya berubah (mis. baris Riwayat baru muncul setelah run). Progress "Menjalankan…" muncul dan hilang dengan fade.
- Tombol "Jalankan" di dialog konfirmasi memberi getaran ringan (mengikuti pengaturan sentuhan sistem; perangkat Android 8.0 tidak bergetar). Tidak ada animasi yang berputar terus-menerus.

## v70
- Ikon Quick Settings tile kini ikut desain baru: chip memori flash dengan kilau di tengah (sebelumnya masih petir lama). Ikon kecil notifikasi "Layanan latar depan persisten" memakai gambar yang sama, jadi ikut berganti. Perilaku tile tidak berubah.

## v69
- Widget: tampilan disamakan dengan gaya utama aplikasi — kartu kaca gelap midnight dengan cahaya biru/cyan/violet dan tepi bercahaya, ikon aplikasi + judul lavender-putih di bagian atas, teks status lembut, dan tombol "Jalankan Sekarang" berbentuk pil periwinkle (sebelumnya kartu mengikuti tema sistem/launcher dan tombol biru datar). Pratinjau di pemilih widget kini menampilkan isi, bukan kartu kosong. Isi status, interval, dan fungsi tombol tidak berubah.
- Ikon aplikasi dirombak total: petir putih di atas biru polos diganti chip memori flash dengan kilau "bersih" di tengah (menggambarkan trim/pembersihan penyimpanan), berlatar midnight berpendar yang selaras dengan UI. Mendukung ikon bertema Android 13+. Ikon tile Panel Cepat tidak berubah.

## v68
- Tab Utama: status Shizuku dan tombol "Jalankan fstrim sekarang" kini satu kartu utama (hero) — lencana bulat berikon (centang mint saat siap, peringatan amber saat belum), judul & penjelasan di tengah, tombol aksi selebar kartu. Saat fstrim berjalan muncul bilah progres di atas tombol. Kartu Riwayat yang masih kosong kini menampilkan ikon dan petunjuk ("Ketuk tombol Jalankan di atas, atau nyalakan Jadwal otomatis di tab Pengaturan."). Teks status, kondisi tombol aktif/nonaktif, dan fungsi tidak berubah.

## v67
- Quick Settings tile dialihfungsikan: ketuk tile sekarang langsung menyalakan notifikasi "Layanan latar depan persisten" saat itu juga (label tile: "Layanan persisten"). Tile tidak lagi menjalankan fstrim — fstrim manual tetap lewat tombol di app dan widget. Tile hanya memicu servis; saklar di Pengaturan tidak berubah. Kalau Android menolak menyalakan servis dari tile, muncul pesan singkat (aplikasi tidak crash).

## v66
- Kartu status Shizuku (tab Utama): kini ada ikon status di samping judul — centang hijau-mint saat "Siap", segitiga peringatan amber saat Shizuku belum terpasang / tidak aktif / butuh izin. Ikon punya label aksesibilitas (TalkBack: "Status: baik" / "Status: perlu tindakan"). Teks, tombol, dan fungsi tidak berubah.

## v65
- Kartu Pembaruan (tab Utama): tombol aksi disusun simetris. Saat ada versi baru, "Update sekarang" (utama), "Lihat changelog", dan "Cek ulang" kini selebar kartu dan setinggi sama (sebelumnya berdampingan dengan ukuran berbeda: "Update sekarang" membungkus 2 baris dan "Lihat changelog" menjorok ke dalam). Fungsi update dan cek versi tidak berubah.

## v64
- Pengaturan > Jadwal: label kolom interval kustom dipersingkat menjadi "Kustom (menit)" dan dipaksa satu baris, sehingga tidak lagi membungkus dan merusak bingkai kolom. Fungsi interval tidak berubah.

## v62
- Tampilan: ikon bilah navigasi bawah (Utama, Pengaturan) kini ikon vektor bergaya garis-solid yang ikut warna tema (sebelumnya emoji berwarna yang tidak serasi dengan gaya kaca). Tidak ada perubahan fungsi, jadwal fstrim, widget, tile, maupun layanan latar depan.

## v61
- Tampilan: aplikasi kini HANYA mode gelap dan seluruh tema, tipografi, serta bentuk memakai gaya Glassmorphism & Glow. Latar midnight blue berpendar lembut (biru, cyan, violet), kartu berupa panel kaca translusen dengan tepi bercahaya, bilah atas/bawah transparan, sudut lebih membulat, dan judul berbobot tebal dengan cahaya halus. Warna teks lavender-putih (bukan putih murni) agar nyaman di mata. Kartu \"Tema\" (Ikuti sistem/Terang/Gelap) dihapus dari Pengaturan; ikon bar status & navigasi selalu terang apa pun mode sistem. Tidak ada perubahan fungsi, jadwal fstrim, widget, tile, maupun layanan latar depan.

## v60
- Tampilan: palet warna dirapikan. Status Riwayat & Statistik (berhasil / dilewati / gagal) kini terbaca jelas di tema gelap (sebelumnya terlalu redup), batas kolom/chip/switch lebih terlihat, dan warna kartu, bilah bawah, serta notifikasi singkat (snackbar) kini seragam dengan palet calm. Di tema terang, kartu berwarna putih. Judul kartu sedikit lebih tebal. Tidak ada perubahan fungsi, jadwal fstrim, widget, tile, maupun layanan latar depan.

## v57
- Dicabut: layanan Aksesibilitas "LagFix (penjaga proses)" dan tombol "Buka Pengaturan Aksesibilitas" (v55). Uji logcat di HP ini menunjukkan sistem tidak menyambungkan ulang layanan itu setelah LagFix digeser dari Recents, jadi tidak mempercepat kembalinya notifikasi permanen. Kalau layanan sudah kamu aktifkan, matikan manual di Setelan > Aksesibilitas (otomatis hilang dari daftar setelah update). Tidak ada perubahan pada jadwal fstrim, widget, tile, maupun layanan latar depan persisten.

## v55
- Pengaturan > Keandalan latar belakang: tombol baru "Buka Pengaturan Aksesibilitas" untuk mengaktifkan layanan "LagFix (penjaga proses)". Layanan ini kosong (tidak membaca layar maupun ketikan); gunanya membantu sistem menghidupkan lagi proses LagFix lebih cepat setelah dimatikan (mis. digeser dari Recents), sehingga notifikasi permanen bisa kembali tanpa menunggu interval jadwal. Harus diaktifkan sendiri di Setelan Aksesibilitas; di Android 13+ untuk aplikasi di luar Play Store mungkin perlu "Izinkan pengaturan terbatas" lebih dulu. Belum ada jaminan di semua HP.

## v51
- Log crash dan diagnostik kini disimpan di folder Documents/LagFix (sebelumnya Download/LagFix), jadi folder Download tidak lagi terisi file log. Kartu "Log Diagnostik" di Pengaturan membaca kedua lokasi. File lama di Download/LagFix tidak dipindah otomatis; hapus manual bila tak diperlukan.

## v49
- Pengaturan: kartu baru "Agar jadwal tetap jalan" berisi panduan singkat (jangan geser LagFix dari Recents, kunci di Recents bila ada, izinkan Autostart/Latar belakang) plus tombol ke Info Aplikasi. Paragraf Autostart lama di kartu Jadwal dipindah ke kartu ini.
- Layanan latar depan persisten kini mencatat siklus hidupnya ke logcat (kata kunci LIFECYCLE) untuk membantu diagnosis saat dimatikan sistem. Tidak ada perubahan perilaku.

## v48
- Dihapus juga: batasan "baterai tidak rendah" pada jadwal otomatis. Sekarang jadwal murni mengikuti interval, tanpa syarat apa pun (sebelumnya masih ditunda saat baterai sangat rendah).
- Jalur penyegaran satu kali dari v47 dicabut. Setelah memasang v48, matikan lalu nyalakan lagi "Jadwal otomatis" (atau tekan "Terapkan" pada interval) satu kali supaya jadwal lama yang masih membawa syarat baterai digantikan jadwal baru.

## v47
- Dihapus: opsi "Hanya saat mengisi daya" dan "Hanya saat perangkat idle" di Pengaturan > Jadwal, berikut keterangan "Menunggu: ..." di kartu Riwayat, tab Pengaturan, dan widget (v46). Jadwal kini murni mengikuti interval yang kamu atur, plus tombol manual.
- Pembaruan ini otomatis menyegarkan jadwal lama satu kali saat aplikasi dibuka, supaya syarat mengisi daya/idle versi lama benar-benar hilang (bukan cuma tombolnya).
- Catatan: jadwal otomatis tetap ditunda kalau baterai sedang sangat rendah (pengaman lama, tidak termasuk opsi yang dihapus).

## v46
- Jadwal otomatis: saat toggle "Hanya saat mengisi daya" / "Hanya saat perangkat idle" aktif dan jadwal sedang ditahan, sekarang tertulis jelas "Menunggu: mengisi daya" / "menunggu: perangkat idle" — di kartu Riwayat (tab Utama), tab Pengaturan, dan baris kedua widget.
- Kalau syaratnya sudah terpenuhi, tab Pengaturan menegaskan "Syarat terpenuhi — jadwal akan jalan sesuai interval." supaya jelas fiturnya memang bekerja, bukan diam tanpa keterangan.

## v45
- Widget layar utama: baris kedua kini menampilkan interval jadwal yang aktif (mis. "Tiap 15 menit"), dan baris status menyebut apakah proses terakhir dari jadwal Otomatis atau dijalankan Manual.
- Kartu "Statistik" di app: ringkasan kini merinci berapa dari proses terakhir yang Otomatis vs Manual, dan grafik menandai batang hasil "Manual" dengan titik kecil di atasnya (kalau ada campuran keduanya) supaya jelas kedua jenis pemicu sama-sama terhitung.

## v44
- Pengaturan > Jadwal: interval kustom. Isi sendiri angka dalam menit (minimal 15 menit) lalu tekan "Terapkan" atau tombol selesai di keyboard; pilihan cepat 6 jam – 7 hari tetap ada.
- Teks di bawah kolom menampilkan interval yang sedang aktif (mis. "1 jam 30 menit"). Pilihan interval lama tetap terbawa saat pembaruan.
- Catatan: 15 menit adalah batas terkecil penjadwal Android (WorkManager), jadi nilai lebih kecil ditolak. Opsi "Hanya saat mengisi daya"/"idle" tetap berlaku dan bisa menunda jalannya jadwal.

## v40
- Perbaikan notifikasi "Layanan latar depan persisten": layanan sekarang otomatis dinyalakan lagi setiap aplikasi dibuka kembali setelah dimatikan sistem (mis. digeser dari Recents), sehingga notifikasinya muncul lagi.
- Notifikasi layanan kini ditampilkan langsung, tidak lagi tertunda beberapa detik di Android 12+ (sebelumnya bisa keburu terbunuh sebelum sempat muncul).
- Catatan: di HP dengan sistem yang agresif (mis. Infinix XOS), aplikasi tetap bisa dimatikan saat digeser dari Recents; notifikasi akan kembali begitu aplikasi dibuka lagi. Tidak ada jaminan 100%.

## v1 — 1.0.0
- Initial scaffold: Compose M3 UI, integrasi Shizuku, penjadwal WorkManager, CrashLogger (MediaStore), CI GitHub Actions.

## v2
- UI: card "Tautan" (rilis terbaru, source, lapor masalah) + label versi aplikasi.
- CI: build sukses → GitHub Release otomatis dengan APK terlampir (`/releases/latest` selalu terbaru). Build gagal → log diunggah, nama file diakhiri nomor run (`LagFix_build_fail_log_<run_number>.txt`).

## v4
- Fitur pembaruan dalam-app: card "Pembaruan" mengecek rilis GitHub terbaru + menampilkan changelog (dari `CHANGELOG.md`).
- Compare versi before/after riil: versi terpasang (build number = versionCode) vs versi tersedia (run_number dari tag rilis CI).
- Tombol unduh langsung ke APK rilis (atau halaman rilis kalau asset tak ditemukan).

## v5
- CI: nama file APK di GitHub Release sekarang unik per build (`LagFix_build-<n>_release/debug.apk`), bukan `app-release.apk` generik — mencegah unduhan bertumpuk dgn nama duplikat (`app-release (1).apk` dst) di browser/HP saat unduh beberapa rilis.

## v6
- Fix regresi: tombol pembaruan sebelumnya melempar ke browser & APK menumpuk di folder Download. Sekarang unduh ke cache privat app + langsung buka Package Installer (FileProvider) — tanpa browser, tanpa file menumpuk (sisa unduhan lama otomatis dihapus tiap update baru).
- Tambah izin `REQUEST_INSTALL_PACKAGES`; prompt "izinkan pasang dari sumber tak dikenal" akan muncul sekali di awal (standar keamanan Android, tak bisa dilewati tanpa root).

## v8
- Label versi di UI sekarang ikut nomor build CI (`v1.0.<run_number>`), bukan statis "1.0.0" tiap rilis. Build lokal/dev tampil "1.0.0-dev".
- Riwayat: tiap baris sekarang punya indikator visual (titik + teks berwarna) hijau untuk OK, merah untuk FAIL — bukan teks polos semua.

## v9
- Tambah dialog "Tentang" (tombol baru di card Tautan) — ringkasan aplikasi: deskripsi singkat, versi terpasang, package id, dan tautan source/developer, jadi info app tidak lagi cuma tersebar di label versi + card Tautan.

## v10
- Tambah tab "Pengaturan" (nav-bar bawah, 2 tab: Utama/Pengaturan) — jadwal otomatis, interval, dan opsi "hanya saat charging/idle" sekarang di tab tersendiri, bukan nebeng di layar utama.
- Tampilan berubah total: palet warna kustom "calm" bergaya Cupertino/iOS (bukan Material You dinamis lagi) + sudut kartu lebih membulat. Dark mode sekarang navy-charcoal lembut, bukan hitam pekat.
- Baru: pemilih tema manual di tab Pengaturan — "Ikuti sistem" / "Terang" / "Gelap".

## v11
- Tombol "Jalankan fstrim sekarang" sekarang minta konfirmasi dulu (dialog "Jalankan"/"Batal") sebelum benar-benar memicu operasi TRIM.
- Setelah fstrim selesai dijalankan, muncul notifikasi (toast) hasilnya (berhasil/gagal) — tak perlu scroll ke Riwayat untuk tahu.
- Tiap kontrol di tab Pengaturan (jadwal otomatis, interval, charging/idle, tema) sekarang menampilkan toast konfirmasi singkat tiap kali diubah.

## v12
- Fix: toast konfirmasi tidak lagi terasa delay saat mengganti beberapa pengaturan (tema/interval/dll) secara berurutan cepat — toast baru langsung menggantikan toast lama, tidak menumpuk antrean.
- Card "Tautan" (unduh rilis, kode sumber, lapor masalah, tentang aplikasi) dipindah dari tab Utama ke tab Pengaturan (paling bawah), supaya tab Utama lebih ringkas.

## v13
- Kalau Shizuku belum siap saat jadwal otomatis jalan, sekarang dicoba ulang otomatis (bukan nunggu jadwal penuh berikutnya yang bisa berhari-hari).
- Pesan error "Cek pembaruan"/"Update sekarang" sekarang lebih jelas untuk kasus tanpa koneksi internet dan rate-limit GitHub (bukan pesan teknis mentah).
- Kalau unduhan update APK putus di tengah jalan, file rusaknya otomatis dibersihkan.
- Riwayat sekarang membedakan entri "dilewati" (Shizuku belum siap, warna kuning) dari entri "gagal" beneran (warna merah).

## v19
- Baru: widget home screen — tampilkan status fstrim terakhir + tombol "Jalankan Sekarang" langsung dari layar utama, tanpa buka app.
- Baru: tile Quick Settings "LagFix" — tap untuk trigger fstrim manual dari panel Quick Settings (swipe dari atas layar).

## v20
- Tombol widget & tile sekarang kasih tahu hasilnya (notifikasi toast: berhasil/gagal/Shizuku belum siap) — sebelumnya tidak ada tanda apa-apa setelah ditekan.
- Teks status widget saat proses diganti "Sedang memproses…" (sebelumnya "Menjadwalkan…" yang membingungkan, bisa dikira fitur jadwal otomatis).
- Tampilan widget dirapikan: kartu bersudut membulat + tombol "Jalankan Sekarang" warna biru (sebelumnya kotak polos + tombol abu-abu sistem).

## v21
- Widget, tile Quick Settings, dan tampilan di dalam app sekarang saling sinkron otomatis — begitu fstrim selesai dijalankan dari mana pun (widget/tile/app), yang lain langsung ikut update. Sebelumnya widget bisa nyangkut di teks "Sedang memproses…" sampai lama.

## v22
- Baru: tombol "Izinkan berjalan tanpa batas" di tab Pengaturan (khusus HP yang baterainya masih dioptimasi sistem) — biar jadwal otomatis fstrim lebih diandalkan, terutama di HP dengan ROM yang agresif mematikan aplikasi latar belakang (mis. XOS, MIUI, ColorOS). Tombol otomatis hilang begitu sudah diizinkan.

## v25
- Warna icon tile Quick Settings diganti ke warna brand (biru) — percobaan lanjutan supaya lebih kelihatan di beberapa HP yang sebelumnya menampilkannya polos/putih.

## v23
- Tab Pengaturan sekarang menampilkan tanda centang "Baterai: berjalan tanpa batas ✓" setelah izin diberikan — sebelumnya tombolnya cuma hilang tanpa keterangan apa-apa.
- Tampilan status di widget dirapikan jadi lebih mudah dibaca: "Bersih ✓ · tanggal jam" / "Gagal ⚠ · tanggal jam" / "Shizuku belum siap · tanggal jam" — sebelumnya menampilkan baris log teknis mentah. Detail lengkap (durasi, exit code, dll) tetap bisa dilihat di Riwayat dalam aplikasi.

## v26
- Fix akar masalah icon tile Quick Settings yang tak pernah kelihatan mati/idle (selalu tampil menyala) — ternyata bukan soal warna icon (sudah dicoba v25), tapi status tile yang dulu selalu di-set "menyala" walau sedang tidak memproses apa pun. Sekarang icon benar-benar meredup saat idle dan menyala hanya saat sedang memproses. Tap tile tetap selalu berfungsi seperti biasa.

## v27
- Baru (opsional, nonaktif secara default): toggle "Layanan latar depan persisten" di tab Pengaturan — buat HP yang sangat agresif mematikan aplikasi latar belakang (mis. Infinix XOS) dan sudah dicoba opsi baterai/Autostart tapi jadwal otomatis masih belum jalan sendiri. Kalau diaktifkan, muncul notifikasi permanen (tak bisa disembunyikan selama aktif) yang menjaga aplikasi tetap hidup, dan otomatis menyala lagi setelah HP di-restart.

## v30
- Fix: catatan crash/diagnostik (folder Download/LagFix/) sebelumnya bisa gagal total tanpa jejak apa pun — foldernya tidak pernah muncul. Sekarang penulisan file dijamin diselesaikan dengan benar sesuai mekanisme resmi Android, dan kalau tetap gagal karena kondisi HP tertentu, catatannya otomatis disimpan sebagai cadangan di penyimpanan internal aplikasi supaya tidak pernah hilang tanpa jejak.

## v38
- Baru: Riwayat sekarang menunjukkan proses fstrim dipicu oleh apa — Manual (dijalankan sendiri lewat tombol, widget, atau tile) atau Otomatis (jadwal interval). Baris ringkasan di atas Riwayat juga menuliskannya dalam kalimat.
- Grafik Statistik lebih mudah dibaca: lama proses ditulis dalam detik, ada angka acuan di sisi grafik, tanggal awal dan akhir, garis putus-putus untuk rata-rata, dan keterangan warna batang.
- Catatan: riwayat lama (sebelum v38) tidak punya info pemicu, jadi tampil tanpa keterangan itu.

## v37
- Baru: kartu "Statistik" di tab Utama, di bawah Riwayat — ringkasan jumlah berhasil/dilewati/gagal, rata-rata durasi, dan grafik batang kecil yang menunjukkan durasi tiap proses fstrim dari waktu ke waktu (warna hijau/kuning/merah sesuai hasilnya).

## v35
- Percobaan perbaikan notifikasi "Layanan latar depan persisten" yang belum pernah tampil: layanan sekarang langsung menampilkan notifikasinya di baris kode paling pertama begitu dimulai (sebelumnya ada 2 pengecekan kecil yang jalan duluan). Belum tentu ini akar masalah sepenuhnya — investigasi masih berlanjut menunggu hasil test dari perangkat Anda.

## v31
- Baru: card "Log Diagnostik" di tab Pengaturan — baca catatan crash/diagnostik langsung di dalam aplikasi (tidak perlu buka file manager atau folder Download sama sekali). Tap salah satu untuk lihat isinya lengkap, plus tombol "Salin" untuk menyalin teksnya langsung dari aplikasi.
