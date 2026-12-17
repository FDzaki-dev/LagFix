package com.lagfix.fstrim

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.lagfix.fstrim.LagButton as Button // pembungkus tema (Glass = Material3 identik), sama dgn MainActivity
import com.lagfix.fstrim.LagTonalButton as FilledTonalButton

// Batch 1.3.7: tab ke-3 "Pembaruan" (permintaan user: "tambahkan tab ke-3 khusus update biar hierarchy app jelas dan
// profesional"). Hierarki 3 tab: Utama = operasi (status Shizuku, jalankan fstrim, Riwayat, Statistik); Pengaturan =
// konfigurasi (jadwal, keandalan, tampilan, info & diagnostik); Pembaruan = siklus hidup aplikasi (versi terpasang,
// cek, unduh, pasang, tautan rilis). Berkas UI (terdaftar `UI_FILES`). Logika pembaruan TIDAK berubah: `UpdateCard`
// dipindah dari MainActivity.kt apa adanya (callback, keadaan, dan teks sama), hanya aksi cek jadi primer di sini.

/**
 * Isi tab Pembaruan: SATU kartu (versi terpasang di atas, lalu status + aksi pembaruan). Callback = yang dulu dipakai
 * `MainTab`. Batch 1.4.17: dulu dua kartu bertumpuk (`InstalledVersionCard` + `UpdateCard`); isi keduanya tak berubah.
 */
@Composable
internal fun UpdateTab(
    ui: UiState,
    ctx: Context,
    versionName: String?,
    downloadProgress: () -> DownloadProgress?,
    installing: () -> Boolean,
    onCheckUpdate: () -> Unit,
    onInstallUpdate: (String) -> Unit
) {
    UpdateCard(
        packageName = ctx.packageName,
        versionName = versionName,
        checking = ui.updateChecking,
        result = ui.updateResult,
        downloading = ui.downloading,
        downloadProgress = downloadProgress,
        installing = installing,
        downloadError = ui.downloadError,
        onCheck = onCheckUpdate,
        onInstall = onInstallUpdate,
        onOpenReleases = { openUrl(ctx, AppLinks.releases) }
    )
}

/** Versi terpasang = penanda utama tab (dulu hanya label kecil di dasar tab Utama; 1.3.7-1.4.16 kartu sendiri). */
@Composable
private fun InstalledVersion(packageName: String, versionName: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(LagSpacing.xs)) {
        Text(
            "Versi terpasang",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            if (versionName.isNullOrBlank()) "Versi tidak diketahui" else "v$versionName",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            packageName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun UpdateCard(
    packageName: String,
    versionName: String?,
    checking: Boolean,
    result: UpdateResult?,
    downloading: Boolean,
    downloadProgress: () -> DownloadProgress?,
    installing: () -> Boolean,
    downloadError: String?,
    onCheck: () -> Unit,
    onInstall: (String) -> Unit,
    onOpenReleases: () -> Unit
) {
    var showChangelog by rememberSaveable { mutableStateOf(false) }

    GlassCard(Modifier.fillMaxWidth(), animateSize = true) { // v71 (M4): tinggi kartu halus saat isi berubah
        Column(Modifier.padding(LagSpacing.lg), verticalArrangement = Arrangement.spacedBy(LagSpacing.sm)) {
            CardTitle("Pembaruan", UPDATE_SUBTITLE)
            InstalledVersion(packageName, versionName)
            SectionDivider() // Batch 1.4.17: sekat antara versi terpasang dan status pembaruan (dulu dua kartu)

            when (result) {
                null -> Text(if (checking) "Memeriksa pembaruan…" else "Ketuk untuk memeriksa versi terbaru di GitHub.")
                is UpdateResult.UpToDate -> Text("Sudah versi terbaru (build ${result.installedBuild}).")
                is UpdateResult.Error -> {
                    // v178 (tangkapan layar user): satu kalimat error panjang bergaya isi biasa tampak lebih besar
                    // dan berat dari judul kartu. Kini 2 tingkat: ringkasan (titleSmall) + sebab (bodySmall).
                    Text(
                        "Gagal memeriksa pembaruan",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        result.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                is UpdateResult.Available -> {
                    // v171: versi tersedia = baris utama, versi terpasang = keterangan (dulu 2 baris teks sama berat).
                    // v174: nama rilis hanya tampil bila memuat info lain; "LagFix build 147" mengulang "build 147"
                    // (dulu "Pembaruan tersedia: build 147 (LagFix build 147)").
                    val releaseName = result.info.latestName
                        .takeUnless { it.contains("build ${result.info.latestBuild}", ignoreCase = true) }
                    Text(
                        "Pembaruan tersedia: build ${result.info.latestBuild}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (releaseName != null) {
                        Text(
                            releaseName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "Terpasang: build ${result.installedBuild}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // v174: galat unduhan kini tepat di bawah status versi (dulu terselip ANTARA tombol Lihat
                    // changelog dan Cek ulang, terbaca sbg milik tombol). Label netral: bisa juga galat pemasangan.
                    if (downloadError != null) {
                        Text(
                            "Gagal memperbarui: $downloadError",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    SectionDivider() // v175: sekat antara status versi dan bagian unduhan/aksi
                    // v171 (laporan user: unduhan tak punya bilah progres): bilah + persen + "x MB dari y MB".
                    if (downloading) DownloadProgressBar(downloadProgress, installing = installing)
                    // v65: aksi disusun simetris — semua tombol selebar kartu & setinggi sama (sebelumnya
                    // TextButton + Button berdampingan: teks Update membungkus 2 baris, tinggi tak sama,
                    // TextButton menjorok ke dalam). Hierarki: Update = primer (filled), changelog = tonal.
                    Button(
                        onClick = { onInstall(result.info.downloadUrl) },
                        enabled = !downloading,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (downloading) "Mengunduh…" else "Update sekarang") }
                    FilledTonalButton(
                        onClick = { showChangelog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Lihat changelog") }
                }
            }

            if (checking) {
                CircularProgressIndicator(Modifier.padding(top = 4.dp))
            } else {
                // v171: di tab Utama cek pembaruan = aksi sekunder (tonal) agar tak bersaing dgn "Jalankan fstrim
                // sekarang". Batch 1.3.7: kartu ini pindah ke tab Pembaruan sendiri -> di sini cek = aksi PRIMER
                // saat belum ada hasil. Nonaktif saat mengunduh: cek ulang mengosongkan hasil & bilah progres.
                // v174: bila hasil sudah ada, "Cek ulang" jadi aksi tersier (teks) -> 3 tingkat jelas: Update (terisi),
                // Lihat changelog (tonal), Cek ulang (teks); dulu 2 tombol tonal bertumpuk tampak setara.
                if (result == null) {
                    Button(onClick = onCheck, modifier = Modifier.fillMaxWidth()) { Text("Cek pembaruan") }
                } else {
                    TextButton(onClick = onCheck, enabled = !downloading, modifier = Modifier.fillMaxWidth()) {
                        Text("Cek ulang")
                    }
                }
            }
            SectionDivider() // Batch 1.3.7: tautan rilis (dulu di Pengaturan > Info & diagnostik) pindah ke sini
            LinkRow("Unduh rilis terbaru", onOpenReleases)
        }
    }

    if (showChangelog && result is UpdateResult.Available) {
        ChangelogSheet(result.info.latestName, result.info.changelog) { showChangelog = false }
    }
}

// Batch 1.4.31 (perintah user: isi sheet yang penuh dibagi per halaman, bukan menjalar/bergulir panjang): changelog
// rilis dulu = AlertDialog dgn `verticalScroll` (maks 400 dp). Kini `MenuSheet` berhalaman: baris changelog dipecah
// per halaman (`pageSlices`); satu baris changelog (monospace `bodySmall`) ~ separuh tinggi baris daftar, jadi
// kapasitas halaman = 2 x `rowsPerPage` (dinamis thd tinggi jendela & skala font). Baris panjang yg membungkus
// membuat halaman lebih tinggi dari perkiraan: pengaman guliran di dalam halaman (MenuSheet) menangkapnya.
private const val CHANGELOG_LINES_PER_ROW = 2

@Composable
private fun ChangelogSheet(releaseName: String, changelog: String, onDismiss: () -> Unit) {
    val rows = rowsPerPage(windowHeightDp(), LocalDensity.current.fontScale) * CHANGELOG_LINES_PER_ROW
    val lines = remember(changelog) { changelog.trimEnd().lines() }
    val pages = remember(lines, rows) {
        pageSlices(lines.size, rows, rows).map { slice ->
            val text = lines.slice(slice).joinToString("\n")
            val page: MenuPage = {
                Text(text, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
            }
            page
        }
    }
    MenuSheet("Changelog \u2014 $releaseName", onDismiss, pages)
}
