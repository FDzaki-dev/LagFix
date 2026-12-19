package com.lagfix.fstrim

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Batch 1.4.41 (permintaan user: "buatkan tab dashboard pemantauan perizinan app, ditaruh di navbar"): tab ke-4 "Izin".
// Memantau izin yang dipakai LagFix sendiri: Shizuku, notifikasi, bebas hemat baterai, alarm tepat waktu, dan pasang
// pembaruan. Status dibaca ulang tiap layar kembali aktif (ON_RESUME), jadi berubah sendiri setelah user mengatur di
// Pengaturan sistem. Berkas UI (terdaftar `UI_FILES`); model + aturan ringkasan murni (diuji `PermissionTabTest`).
// Batch 1.4.91: ubin kedua "Instrumentasi engine" = segmen uji mandiri `EngineProbe` (bukti R8/shrink di perangkat).

/** Izin yang dipantau; urutan = urutan baris di dashboard. */
internal enum class PermissionKey { SHIZUKU, NOTIFICATIONS, BATTERY, EXACT_ALARM, INSTALL_SOURCE }

/** Satu baris dashboard: [granted] = izin aktif; [actionLabel] = tombol bila belum aktif. */
@Immutable
internal data class PermissionRow(
    val key: PermissionKey,
    val title: String,
    val hint: String,
    val granted: Boolean,
    val actionLabel: String
)

/** Hasil baca izin sistem (selain Shizuku, yang datang dari `UiState.shizuku`). */
@Immutable
internal data class PermissionSnapshot(
    val notifications: Boolean,
    val batteryUnrestricted: Boolean,
    val exactAlarm: Boolean,
    val installSource: Boolean
)

/** Tingkat ringkasan: semua aktif / ada yang belum / izin utama (Shizuku) belum aktif. */
internal enum class PermissionLevel { ALL_OK, PARTIAL, CRITICAL }

private fun shizukuHint(state: ShizukuState): String = when (state) {
    ShizukuState.NOT_INSTALLED -> "Shizuku belum terpasang"
    ShizukuState.NOT_RUNNING -> "Layanan Shizuku belum dihidupkan"
    ShizukuState.NEED_PERMISSION -> "LagFix belum diberi izin"
    ShizukuState.READY -> "Siap merapikan penyimpanan"
}

private fun shizukuAction(state: ShizukuState): String = when (state) {
    ShizukuState.NOT_INSTALLED -> "Unduh"
    ShizukuState.NOT_RUNNING -> "Buka"
    ShizukuState.NEED_PERMISSION -> "Beri izin"
    ShizukuState.READY -> "Atur"
}

/** Baris dashboard untuk keadaan Shizuku [shizuku] dan hasil baca [snap]. Murni. */
internal fun permissionRows(shizuku: ShizukuState, snap: PermissionSnapshot): List<PermissionRow> = listOf(
    PermissionRow(
        PermissionKey.SHIZUKU, "Izin Shizuku", shizukuHint(shizuku),
        shizuku == ShizukuState.READY, shizukuAction(shizuku)
    ),
    PermissionRow(
        PermissionKey.NOTIFICATIONS, "Notifikasi", "Untuk penjaga jadwal dan kabar hasil",
        snap.notifications, "Atur"
    ),
    PermissionRow(
        PermissionKey.BATTERY, "Bebas hemat baterai", "Agar jadwal tidak dihentikan sistem",
        snap.batteryUnrestricted, "Atur"
    ),
    PermissionRow(
        PermissionKey.EXACT_ALARM, "Alarm tepat waktu", "Agar jadwal jalan pas waktunya", snap.exactAlarm, "Atur"
    ),
    PermissionRow(
        PermissionKey.INSTALL_SOURCE, "Pasang pembaruan", "Agar update bisa dipasang dari LagFix",
        snap.installSource, "Atur"
    )
)

/** Jumlah izin aktif pada [rows]. Murni. */
internal fun grantedCount(rows: List<PermissionRow>): Int = rows.count { it.granted }

/** Tingkat ringkasan: Shizuku belum aktif = CRITICAL (tanpa itu app tak bisa bekerja), sisanya PARTIAL/ALL_OK. */
internal fun permissionLevel(rows: List<PermissionRow>): PermissionLevel = when {
    rows.any { it.key == PermissionKey.SHIZUKU && !it.granted } -> PermissionLevel.CRITICAL
    rows.all { it.granted } -> PermissionLevel.ALL_OK
    else -> PermissionLevel.PARTIAL
}

private fun levelLabel(level: PermissionLevel): String = when (level) {
    PermissionLevel.ALL_OK -> "Semua izin aktif"
    PermissionLevel.PARTIAL -> "Ada izin yang belum aktif"
    PermissionLevel.CRITICAL -> "Izin utama belum aktif"
}

private const val STANDARD_NOTE = "Izin standar (internet, layanan latar, mulai saat HP menyala) aktif otomatis."

/** Baca izin sistem saat ini; murah (tanpa I/O), aman di thread utama. */
internal fun readPermissionSnapshot(ctx: Context): PermissionSnapshot {
    val power = ctx.getSystemService(PowerManager::class.java)
    val alarm = ctx.getSystemService(AlarmManager::class.java)
    return PermissionSnapshot(
        notifications = NotificationManagerCompat.from(ctx).areNotificationsEnabled(),
        batteryUnrestricted = power?.isIgnoringBatteryOptimizations(ctx.packageName) == true,
        exactAlarm = alarm?.canScheduleExactAlarms() == true,
        installSource = ctx.packageManager.canRequestPackageInstalls()
    )
}

/** Layar Pengaturan sistem untuk [key] (bukan Shizuku: itu lewat callback). */
private fun settingsIntent(key: PermissionKey, pkg: String): Intent = when (key) {
    PermissionKey.NOTIFICATIONS ->
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
    PermissionKey.BATTERY -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    PermissionKey.EXACT_ALARM -> Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:$pkg".toUri())
    PermissionKey.INSTALL_SOURCE -> Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:$pkg".toUri())
    PermissionKey.SHIZUKU -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$pkg".toUri())
}

/**
 * Dashboard pemantauan izin: SATU kartu berisi ringkasan (angka + meter segmen + tingkat), lalu satu baris per izin
 * (lampu status, nama, keterangan, tombol Atur bila belum aktif). [onShizukuAction] = aksi baris Shizuku (beri izin /
 * buka Shizuku, sama dengan hero tab Utama). Status dibaca ulang tiap ON_RESUME. Di bawahnya ubin [EngineTile].
 */
@Composable
internal fun PermissionTab(ui: UiState, ctx: Context, onShizukuAction: () -> Unit) {
    var snap by remember { mutableStateOf(readPermissionSnapshot(ctx)) }
    val owner = ctx as? LifecycleOwner
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) snap = readPermissionSnapshot(ctx)
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }
    val rows = permissionRows(ui.shizuku, snap)
    val level = permissionLevel(rows)
    val colors = LocalStatusColors.current
    val levelColor = when (level) {
        PermissionLevel.ALL_OK -> colors.success
        PermissionLevel.PARTIAL -> colors.warning
        PermissionLevel.CRITICAL -> MaterialTheme.colorScheme.error
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LagSpacing.md)) {
        GlassCard(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().padding(LagSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(LagSpacing.md)
            ) {
                Text(
                    "Pemantau izin",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() }
                )
                PermissionSummary(rows, levelLabel(level), levelColor)
                rows.forEach { row ->
                    PermissionRowItem(row, rowTint(row)) {
                        if (row.key == PermissionKey.SHIZUKU) {
                            onShizukuAction()
                        } else {
                            runCatching { ctx.startExternal(settingsIntent(row.key, ctx.packageName)) }
                        }
                    }
                }
                Text(
                    STANDARD_NOTE,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        EngineTile(ctx)
    }
}

@Composable
private fun rowTint(row: PermissionRow): Color = when {
    row.granted -> LocalStatusColors.current.success
    row.key == PermissionKey.SHIZUKU -> MaterialTheme.colorScheme.error
    else -> LocalStatusColors.current.warning
}

/** Angka "N dari M", teks tingkat, dan meter segmen (satu segmen per izin). Phosphor = `.crt-display`. */
@Composable
private fun PermissionSummary(rows: List<PermissionRow>, label: String, color: Color) {
    val phosphor = LocalAppTheme.current == AppTheme.PHOSPHOR
    val box = if (phosphor) {
        Modifier.fillMaxWidth().phosphorDisplay().padding(LagSpacing.md)
    } else {
        Modifier.fillMaxWidth()
    }
    Column(box, verticalArrangement = Arrangement.spacedBy(LagSpacing.sm)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(LagSpacing.sm)) {
            Text("${grantedCount(rows)}", style = MaterialTheme.typography.headlineMedium, color = color)
            Text(
                "dari ${rows.size} izin aktif",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = LagSpacing.xs)
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LagSpacing.xs)) {
            rows.forEach { row ->
                val tint = if (row.granted) color else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
                Box(
                    Modifier
                        .weight(1f)
                        .height(6.dp)
                        .background(tint, MaterialTheme.shapes.extraSmall)
                )
            }
        }
        Text(label, style = MaterialTheme.typography.bodySmall, color = color)
    }
}

@Composable
private fun PermissionRowItem(row: PermissionRow, tint: Color, onAction: () -> Unit) {
    val state = if (row.granted) "Aktif" else "Belum aktif"
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { stateDescription = state },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LagSpacing.md)
    ) {
        StatusDot(tint)
        Column(Modifier.weight(1f)) {
            Text(row.title, style = MaterialTheme.typography.bodyMedium)
            Text(
                row.hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (row.granted) {
            Text("Aktif", style = MaterialTheme.typography.labelMedium, color = tint)
        } else {
            TextButton(onClick = onAction) { Text(row.actionLabel) }
        }
    }
}

/** Lampu status: Phosphor CRT = `.crt-led`; tema lain = titik terisi. Dekoratif (arti ada di teks baris). */
@Composable
private fun StatusDot(tint: Color) {
    if (LocalAppTheme.current == AppTheme.PHOSPHOR) {
        PhosphorLed(tint)
    } else {
        Box(Modifier.size(14.dp).padding(3.dp).background(tint, CircleShape))
    }
}

/** Hasil uji engine yang dibungkus stabil untuk Compose (daftar mentah tak stabil). */
@Immutable
private data class EngineReport(val results: List<ProbeResult>)

private const val ENGINE_COLUMNS = 2

/** Keterangan di bawah segmen: baris Mode R8 (bila sehat) + satu baris per segmen gagal. Murni. */
private fun engineCaption(results: List<ProbeResult>): String {
    if (results.isEmpty()) return "Menguji jalur refleksi, komponen, dan resource..."
    val head = results.firstOrNull { it.key == ProbeKey.BUILD && it.ok }?.detail
    val bad = results.filter { !it.ok }.map { "\u2022 ${it.key.label}: ${it.detail}" }
    return (listOfNotNull(head) + bad).joinToString("\n")
}

/**
 * Ubin "Instrumentasi engine": uji mandiri [runEngineProbe] (refleksi Shizuku, WorkManager, pabrik ViewModel, komponen
 * manifest, widget, jaringan, jejak log, bukti R8) di thread latar saat tab dibuat; tombol "Uji ulang" mengulang.
 * Meter + sel segmen: satu segmen per uji (hijau sehat, merah bermasalah); alasan hanya ditulis untuk yang gagal.
 */
@Composable
private fun EngineTile(ctx: Context) {
    var report by remember { mutableStateOf<EngineReport?>(null) }
    var round by remember { mutableIntStateOf(0) }
    LaunchedEffect(round) {
        report = withContext(Dispatchers.Default) { EngineReport(runEngineProbe(ctx.applicationContext)) }
    }
    val results = remember(report) { report?.results.orEmpty() }
    val rows = remember(results) { results.chunked(ENGINE_COLUMNS) }
    val caption = remember(results) { engineCaption(results) }
    val healthy = remember(results) { results.count { it.ok } }
    val allOk = healthy == results.size
    val tint = if (allOk) LocalStatusColors.current.success else MaterialTheme.colorScheme.error
    GlassCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(LagSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(LagSpacing.md)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Instrumentasi engine",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                TextButton(onClick = { round++ }) { Text("Uji ulang") }
            }
            EngineMeter(results)
            Text(
                if (results.isEmpty()) "Menguji..." else "$healthy dari ${results.size} segmen sehat",
                style = MaterialTheme.typography.bodySmall,
                color = tint
            )
            rows.forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LagSpacing.md)) {
                    pair.forEach { EngineCell(it, Modifier.weight(1f)) }
                    if (pair.size < ENGINE_COLUMNS) Box(Modifier.weight(1f))
                }
            }
            Text(
                caption,
                style = MaterialTheme.typography.bodySmall,
                color = if (allOk) MaterialTheme.colorScheme.onSurfaceVariant else tint
            )
        }
    }
}

/** Meter segmen ubin engine: satu batang per uji; abu-abu selagi belum ada hasil. */
@Composable
private fun EngineMeter(results: List<ProbeResult>) {
    val idle = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
    val ok = LocalStatusColors.current.success
    val bad = MaterialTheme.colorScheme.error
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LagSpacing.xs)) {
        repeat(ProbeKey.entries.size) { index ->
            val tint = when (results.getOrNull(index)?.ok) {
                true -> ok
                false -> bad
                null -> idle
            }
            Box(Modifier.weight(1f).height(6.dp).background(tint, MaterialTheme.shapes.extraSmall))
        }
    }
}

@Composable
private fun EngineCell(result: ProbeResult, modifier: Modifier) {
    val tint = if (result.ok) LocalStatusColors.current.success else MaterialTheme.colorScheme.error
    val state = if (result.ok) "Sehat" else "Bermasalah"
    Row(
        modifier.semantics(mergeDescendants = true) { stateDescription = state },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LagSpacing.sm)
    ) {
        StatusDot(tint)
        Text(result.key.label, style = MaterialTheme.typography.bodySmall)
    }
}
