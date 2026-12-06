package com.lagfix.fstrim

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

// Batch 1.4.11 (laporan user, rekaman 10:49: layar tak menunjukkan pengambilan paket sedang berjalan, ketukan kedua
// memunculkan "Snapshot GAGAL: ... masih berjalan", tombol Bagikan/Salin tak pernah muncul). AKAR (log 10:47:59):
// user menekan Back (`wm_finish_activity app-request` 10:48:22) saat dump berjalan -> Activity hancur -> `scope`
// Compose batal -> hasil paket dibuang (file tetap ditulis, tapi `lastPackage` tak pernah terisi/tersimpan) dan
// Activity baru mulai dgn `capturing=false` padahal proses masih mengambil. Kini pekerjaan + status hidup di PROSES.

/** Status pengambilan paket yang sedang berjalan (null di [SnapshotRunner.progress] = tak ada yang berjalan). */
data class SnapshotProgress(val startedAtMs: Long, val stage: String)

/** Hasil pengambilan paket terakhir: [summary] terisi bila sukses, selain itu [error]. */
data class SnapshotOutcome(val summary: SnapshotSummary?, val error: String?, val finishedAtMs: Long)

/** Teks status utk UI: tahap sekarang + jam mulai + perkiraan lama (dump 1-2 menit di X6850). Murni -> bisa dites. */
internal fun snapshotProgressText(stage: String, startedAtMs: Long): String {
    val clock = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(startedAtMs))
    return "Tahap $stage. Mulai $clock; biasanya 1-2 menit. Tetap jalan di latar belakang bila layar ditinggalkan."
}

/**
 * Menjalankan [LogcatSnapshot.capture] di scope tingkat proses (bukan scope Compose) sehingga Back/pergi dari app
 * tidak membuang hasilnya: `Prefs.lastPackage` diisi DI SINI saat selesai, dan UI cukup mengamati [progress]/[outcome].
 */
object SnapshotRunner {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val progressFlow = MutableStateFlow<SnapshotProgress?>(null)
    private val outcomeFlow = MutableStateFlow<SnapshotOutcome?>(null)
    private val announcedAtMs = AtomicLong(0L) // Atomic (bukan synchronized+var): SpotBugs SSD/ST_WRITE pada `object`

    val progress: StateFlow<SnapshotProgress?> = progressFlow.asStateFlow()
    val outcome: StateFlow<SnapshotOutcome?> = outcomeFlow.asStateFlow()

    /** true = pengambilan dimulai; false = sudah ada yang berjalan (tak memulai yang kedua). */
    fun start(ctx: Context): Boolean {
        val app = ctx.applicationContext
        if (!progressFlow.compareAndSet(null, SnapshotProgress(System.currentTimeMillis(), SNAPSHOT_STAGE_START))) {
            return false
        }
        scope.launch {
            LeaveGuard.beginWork() // v140: selama snapshot jalan, leave TIDAK menghapus task
            try {
                val r = LogcatSnapshot.capture(app) { stage -> progressFlow.update { it?.copy(stage = stage) } }
                r.getOrNull()?.let { Prefs(app).lastPackage = it }
                outcomeFlow.value = SnapshotOutcome(
                    summary = r.getOrNull(),
                    error = r.exceptionOrNull()?.let { it.message ?: it.javaClass.simpleName },
                    finishedAtMs = System.currentTimeMillis()
                )
            } finally {
                LeaveGuard.endWork()
                progressFlow.value = null // sesudah outcome terisi: UI tak pernah melihat "tak berjalan" tanpa hasil
            }
        }
        return true
    }

    /** true tepat SEKALI per hasil (UI pertama yg melihatnya mengumumkan); cegah pengumuman ulang tiap buka tab. */
    fun claimAnnouncement(o: SnapshotOutcome): Boolean =
        announcedAtMs.getAndAccumulate(o.finishedAtMs) { a, b -> maxOf(a, b) } < o.finishedAtMs
}
