@file:Suppress("MagicNumber") // file UI baru: ukuran dp/alpha literal (pola sama dgn Design.kt)

package com.lagfix.fstrim

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import com.lagfix.fstrim.LagButton as Button // v142: pembungkus tema (Glass = Material3 identik)
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

// v68 (M3, additive): komposabel baru utk tab Utama. Visual-only: callback, kondisi `enabled`, dan
// teks (judul/isi/aksi/label tombol) dipindah PERSIS dari `StatusCard` + `Button` run di
// MainActivity.kt (v67). File ini tak mengakses state/Prefs/ViewModel: semua lewat parameter.
// v171 (laporan user: hierarki tampilan membingungkan): aksi primer HANYA satu per keadaan (belum siap = aksi status;
// siap = jalankan), judul "Siap dijalankan", dan baris ringkasan jadwal (dulu hanya terlihat di tab Pengaturan).

// Batch 1.4.14 (permintaan user: UI lebih premium dan lebih bisa diterima user awam): bahasa sehari-hari (Shizuku
// dijelaskan sbg aplikasi pendamping, "fstrim" jadi "merapikan penyimpanan"), langkah persiapan 1-2-3 selama Shizuku
// belum siap, dan baris hasil terakhir + "N menit lalu" langsung di kartu utama (dulu harus gulir ke Riwayat).
// Callback, kondisi `enabled`, dan alur Shizuku TIDAK berubah; hanya teks + dua parameter tampilan baru.

/** Jumlah langkah persiapan: pasang Shizuku, aktifkan layanannya, beri izin LagFix. */
internal const val SETUP_STEP_COUNT = 3

// Label langkah persiapan (privat tanpa getter: SpotBugs MS_EXPOSE_REP, pola sama `TAB_TITLE_LIST`).
private val SETUP_STEP_LABELS = listOf("Pasang", "Aktifkan", "Izinkan")

/** Berapa langkah persiapan yang SUDAH selesai (0..[SETUP_STEP_COUNT]) untuk keadaan Shizuku [state]. Murni. */
internal fun setupStepsDone(state: ShizukuState): Int = when (state) {
    ShizukuState.NOT_INSTALLED -> 0
    ShizukuState.NOT_RUNNING -> 1
    ShizukuState.NEED_PERMISSION -> 2
    ShizukuState.READY -> SETUP_STEP_COUNT
}

/** Hasil run terakhir utk baris ringkas di hero; urutan penentuan = Riwayat (dilewati, berhasil, sisanya gagal). */
internal enum class RunVerdict { SUCCESS, SKIPPED, FAILED }

/** [skipped] (Shizuku belum siap) menang atas [ok]; run yang dilewati tak pernah dihitung berhasil. Murni. */
internal fun runVerdict(skipped: Boolean, ok: Boolean): RunVerdict = when {
    skipped -> RunVerdict.SKIPPED
    ok -> RunVerdict.SUCCESS
    else -> RunVerdict.FAILED
}

/**
 * Hero status Shizuku + aksi utama dalam satu kartu kaca.
 * - Lencana bulat berikon (READY = centang mint, selain itu = peringatan amber; token `LocalStatusColors`).
 * - Aksi status (`Unduh Shizuku`/`Buka Shizuku`/`Beri izin`) hanya bila belum READY, seperti `StatusCard` lama.
 * - Tombol run SELALU ada (identik v67): `enabled = READY && !running`, `onClick = onRunNow`. v171: gaya primer
 *   (terisi) hanya saat READY; belum READY = tonal (sekunder, nonaktif) supaya aksi status di atasnya jadi satu-satunya
 *   primer.
 * - [scheduleLine] = ringkasan jadwal otomatis di bawah tombol run (teks dari pemanggil, mis. "Jadwal otomatis aktif").
 * - Batch 1.4.14: selama belum READY tampil langkah persiapan 1-2-3 ([SetupSteps]); [lastRunVerdict] + [lastRunAgo]
 *   (null = belum pernah jalan) = baris "Terakhir berhasil · 5 menit lalu" tepat di bawah tombol run.
 * - Progress indeterminate HANYA selama `running` (terikat state, bukan animasi abadi); slot 4dp
 *   dicadangkan supaya tata letak tak melompat saat run mulai/selesai.
 */
@Composable
internal fun HeroStatusCard(
    state: ShizukuState,
    running: Boolean,
    scheduleLine: String,
    onGrant: () -> Unit,
    onOpen: () -> Unit,
    onRunNow: () -> Unit,
    lastRunVerdict: RunVerdict? = null,
    lastRunAgo: String? = null
) {
    val (title, body, action) = when (state) {
        ShizukuState.NOT_INSTALLED -> Triple(
            "Pasang Shizuku dulu",
            "Shizuku adalah aplikasi pendamping gratis yang memberi LagFix izin khusus, tanpa root. " +
                "Aktifkan lewat Wireless debugging.",
            "Unduh Shizuku"
        )
        ShizukuState.NOT_RUNNING -> Triple(
            "Hidupkan Shizuku",
            "Buka Shizuku, lalu mulai layanannya. Setelah itu LagFix siap bekerja.",
            "Buka Shizuku"
        )
        ShizukuState.NEED_PERMISSION -> Triple(
            "Beri izin LagFix",
            "Izinkan LagFix memakai Shizuku supaya bisa merapikan penyimpanan.",
            "Beri izin"
        )
        ShizukuState.READY -> Triple(
            "Siap merapikan penyimpanan",
            "Semua sudah siap. Ketuk tombol di bawah kapan pun HP terasa lambat.",
            null
        )
    }
    val ready = state == ShizukuState.READY
    val statusColors = LocalStatusColors.current
    val tint = if (ready) statusColors.success else statusColors.warning
    // v71 (M4, fix v73): fade progress 150 ms lewat animateFloatAsState + alpha, BUKAN AnimatedVisibility
    // (di dalam Box, AnimatedVisibility jatuh ke ColumnScope.AnimatedVisibility milik Column di luarnya
    // -> error kompilasi "cannot be called in this context with an implicit receiver", CI run 58).
    // Indikator hanya dikomposisi saat alpha > 0 -> setelah fade-out selesai keluar dari komposisi,
    // animasi indeterminate berhenti. Tween finite, tak ada loop abadi.
    // Batch 1.4.54 (anti-jank): `progressAlpha` = State (tanpa delegasi) dibaca di fase gambar (`graphicsLayer`);
    // komposisi hanya mengamati `showProgress` (berubah 2x per siklus), bukan tiap frame fade 150 ms.
    val progressAlpha = animateFloatAsState(
        targetValue = if (running) 1f else 0f,
        animationSpec = tween(durationMillis = LagMotion.FADE_MS),
        label = "progressAlpha"
    )
    val showProgress by remember { derivedStateOf { progressAlpha.value > 0f } }
    GlassCard(Modifier.fillMaxWidth(), animateSize = true) { // v71 (M4): tinggi kartu halus saat status/aksi berganti
        Column(
            Modifier.fillMaxWidth().padding(LagSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LagSpacing.md)
        ) {
            // Batch 1.4.14: halo tipis (satu lingkaran terisi alpha 7%, tanpa blur/bayangan) di sekeliling lencana;
            // tema Neo sudah punya relief cekung sendiri, jadi tanpa halo.
            // Batch 1.4.39: Phosphor CRT = `.crt-badge` (kotak cekung bingkai warna status, tanpa halo bulat).
            val neo = LocalAppTheme.current == AppTheme.NEO
            val phosphor = LocalAppTheme.current == AppTheme.PHOSPHOR
            val screen = LocalRetroPreset.current.screenBg // Batch 1.4.96: layar lencana = profil layar terpilih
            val halo = if (neo || phosphor) Modifier else Modifier.background(tint.copy(alpha = 0.07f), CircleShape)
            val badge = if (phosphor) {
                Modifier.phosphorDisplay(tint.copy(alpha = 0.6f), screen)
            } else {
                Modifier.lagBadge(tint, neo)
            }
            Box(Modifier.size(92.dp).then(halo), contentAlignment = Alignment.Center) {
                Box(Modifier.size(72.dp).then(badge), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(if (ready) R.drawable.ic_status_ok else R.drawable.ic_status_warning),
                        contentDescription = stringResource(
                            if (ready) R.string.cd_shizuku_status_ready else R.string.cd_shizuku_status_action
                        ),
                        tint = tint,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() } // v82 (M9): judul hero = heading TalkBack
            )
            Text(body, textAlign = TextAlign.Center)
            if (!ready) SetupSteps(setupStepsDone(state))
            if (action != null) {
                Button(
                    onClick = if (state == ShizukuState.NEED_PERMISSION) onGrant else onOpen,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(action) }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LagSpacing.xs)) {
                Box(Modifier.fillMaxWidth().height(4.dp)) {
                    if (showProgress) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = progressAlpha.value }
                        )
                    }
                }
                val runLabel = if (running) RUNNING_LABEL else RUN_NOW_LABEL
                if (ready) {
                    Button(onClick = onRunNow, enabled = !running, modifier = Modifier.fillMaxWidth()) {
                        Text(runLabel, textAlign = TextAlign.Center)
                    }
                } else {
                    LagTonalButton(onClick = onRunNow, enabled = false, modifier = Modifier.fillMaxWidth()) {
                        Text(runLabel, textAlign = TextAlign.Center)
                    }
                }
                if (lastRunVerdict != null && lastRunAgo != null) {
                    val (verdictLabel, verdictColor) = when (lastRunVerdict) {
                        RunVerdict.SUCCESS -> "Terakhir berhasil" to statusColors.success
                        RunVerdict.SKIPPED -> "Terakhir dilewati (Shizuku belum siap)" to statusColors.warning
                        RunVerdict.FAILED -> "Terakhir gagal" to MaterialTheme.colorScheme.error
                    }
                    ReadoutLine(
                        text = "$verdictLabel \u00B7 $lastRunAgo",
                        color = verdictColor,
                        phosphor = phosphor,
                        led = true
                    )
                }
                ReadoutLine(
                    text = scheduleLine,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    phosphor = phosphor,
                    led = false
                )
            }
        }
    }
}

/**
 * Batch 1.4.39: satu baris keterangan kecil di hero (hasil run terakhir, ringkasan jadwal). Tema lain = teks biasa
 * (identik 1.4.38). Phosphor CRT = `.crt-display` (kotak cekung) dan, bila [led], lampu `.crt-led` sewarna [color]
 * di kirinya; arti status tetap ada di teks, lampu hanya penegas.
 */
private const val READOUT_EDGE_ALPHA = 0.35f // bingkai layar = tinta sekunder profil, redup (non-teks)

@Composable
private fun ReadoutLine(text: String, color: Color, phosphor: Boolean, led: Boolean) {
    if (!phosphor) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = color,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        return
    }
    // Batch 1.4.96 (fase 2): layar = profil terpilih (latar + scanline + bingkai dari tinta sekunder); teks kecil WAJIB
    // tinta utama profil (kontras >= 4,5 dijaga tes); baris status tetap berwarna status (arti ada di teks).
    val preset = LocalRetroPreset.current
    Row(
        Modifier
            .fillMaxWidth()
            .phosphorDisplay(
                edge = preset.secondaryInk.copy(alpha = READOUT_EDGE_ALPHA),
                screen = preset.screenBg,
                scanlineAlpha = preset.scanlineAlpha
            )
            .padding(horizontal = LagSpacing.md, vertical = LagSpacing.sm),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (led) {
            PhosphorLed(color)
            Spacer(Modifier.width(LagSpacing.sm))
        }
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = if (led) color else preset.primaryInk,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

/**
 * Batch 1.4.14: langkah persiapan 1-2-3 (Pasang, Aktifkan, Izinkan) selama Shizuku belum siap. [done] = jumlah langkah
 * selesai ([setupStepsDone]): selesai = mint + centang, berikutnya = amber, sisanya redup. Tiap langkah satu kelompok
 * TalkBack dengan keterangan status ("Selesai" / "Langkah berikutnya" / "Belum"); warna bukan satu-satunya penanda
 * (ada angka/centang).
 */
@Composable
private fun SetupSteps(done: Int) {
    val statusColors = LocalStatusColors.current
    val phosphor = LocalAppTheme.current == AppTheme.PHOSPHOR // Batch 1.4.39: penanda langkah = `.crt-display`
    val screen = LocalRetroPreset.current.screenBg // Batch 1.4.96: layar penanda = profil terpilih
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LagSpacing.sm)) {
        SETUP_STEP_LABELS.forEachIndexed { index, label ->
            val finished = index < done
            val current = index == done
            val tint = when {
                finished -> statusColors.success
                current -> statusColors.warning
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val stepState = when {
                finished -> "Selesai"
                current -> "Langkah berikutnya"
                else -> "Belum"
            }
            Column(
                Modifier.weight(1f).semantics(mergeDescendants = true) { stateDescription = stepState },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(LagSpacing.xs)
            ) {
                val lit = finished || current
                val marker = if (phosphor) {
                    Modifier.phosphorDisplay(tint.copy(alpha = if (lit) 0.7f else 0.3f), screen)
                } else {
                    Modifier.background(tint.copy(alpha = if (lit) 0.18f else 0.08f), CircleShape)
                }
                Box(Modifier.size(28.dp).then(marker), contentAlignment = Alignment.Center) {
                    Text(
                        if (finished) "\u2713" else "${index + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = tint
                    )
                }
                Text(label, style = MaterialTheme.typography.labelSmall, color = tint, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Empty state kartu Riwayat (belum ada run). Judul = copy lama "Belum pernah dijalankan" + petunjuk aksi. */
@Composable
internal fun HistoryEmptyState() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = LagSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LagSpacing.xs)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_empty_history),
            contentDescription = null, // dekoratif: judul di bawahnya sudah dibaca TalkBack
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(32.dp)
        )
        Text(stringResource(R.string.history_empty_title))
        Text(
            stringResource(R.string.history_empty_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
