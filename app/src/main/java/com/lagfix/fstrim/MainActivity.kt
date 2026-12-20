package com.lagfix.fstrim

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.material3.AlertDialog
// v142: alias ke pembungkus tema (Glass = Material3 identik; Neo = neumorphic). Call site tak berubah.
import com.lagfix.fstrim.LagButton as Button
import androidx.compose.material3.ExperimentalMaterial3Api
import com.lagfix.fstrim.LagChip as FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // v61: dark-only -> ikon status/navigasi bar SELALU terang, apa pun mode sistem (default auto
        // memakai ikon gelap saat sistem terang -> tak terbaca di latar midnight).
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        applyWindowBackground(this) // v144: latar jendela sesuai tema (tak berkedip biru di tema Neo)
        setContent {
            LagFixTheme { HomeScreen(vm) }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
        syncExcludeFromRecents(applicationContext) // v133: task bisa lahir baru (notifikasi/tile) -> terapkan ulang
        // v123: catcher dibaca SEBELUM `ensureShowing` di bawah (keadaan notifikasi sebelum re-assert).
        ProcessCatcher.capture(applicationContext, ProcessCatcher.SOURCE_ACTIVITY, allowCold = true)
        // v96: app terlihat = start FGS DIIZINKAN OS walau app dibatasi di background (snapshot v95: bg
        // restriction menolak start dari proses background). Idempoten: no-op bila toggle OFF / notif tampil.
        PersistentTrimService.ensureShowing(this, "onResume")
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // v140: celah excludeFromRecents (task di depan tetap tampil di Recents) -> hapus task saat user pergi.
        // Aturan & pengaman di LeaveGuard (RecentsExclusion.kt); di sini hanya pekerjaan ViewModel yg ikut mati.
        LeaveGuard.onUserLeave(this, leaveBusy(), LEAVE_SOURCE_HINT)
    }

    override fun onStop() {
        super.onStop()
        // Batch 1.4.93 (laporan user: info widget tak sinkron dgn app): jadwal/interval diubah di app tidak mendorong
        // widget (hanya hasil fstrim yg mendorong lewat `Scheduler.notifyChanged`), jadi widget memajang nilai usang
        // sampai 30 menit. Widget baru terlihat SESUDAH user meninggalkan app -> dorong refresh tepat di sini, SEBELUM
        // `LeaveGuard` (yg bisa menghapus task). `runCatching`: galat broadcast tak boleh mengganggu jalur keluar.
        runCatching { LagFixWidgetProvider.pushUpdate(applicationContext) }
        // v141: uji X6850 (APK 114) Recents dari dalam app -> `leaveGuard lastDecision=none` = `onUserLeaveHint` tak
        // mencatat apa pun. Pemicu kedua lewat `onStop`: keputusan & pengaman SAMA di `LeaveGuard.onUserLeave`.
        LeaveGuard.onUserLeave(this, leaveBusy(), LEAVE_SOURCE_STOP)
    }

    private fun leaveBusy(): Boolean = vm.ui.running || vm.ui.downloading || vm.ui.updateChecking || vm.bootTrim.busy
}

// v12 (fix delay toast): showSnackbar() bawaan ANTRE kalau dipanggil beruntun cepat (mis. user
// gonta-ganti tema/interval berturut-turut) — toast baru nunggu toast lama habis durasi penuh dulu,
// kerasa "lag". Fix: dismiss yg sedang tampil lebih dulu sebelum tampilkan yg baru, jadi toast
// selalu langsung reflect aksi TERAKHIR, tidak menumpuk antrean.
private suspend fun SnackbarHostState.showFeedback(message: String) {
    currentSnackbarData?.dismiss()
    showSnackbar(message, duration = SnackbarDuration.Short)
}

/** Batch 1.4.102 (perintah user): halaman PENUH (daftar vertikal) dari ubin navigasi; bukan sheet berhalaman. */
internal enum class DetailPage(val title: String) { HISTORY("Riwayat"), DIAGNOSTICS("Info & diagnostik") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(vm: MainViewModel) {
    val ui = vm.ui
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current // v71 (M4): tick ringan saat konfirmasi run
    val versionName = remember {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull()
    }
    var showAbout by rememberSaveable { mutableStateOf(false) } // v9 (E2)
    // Batch 1.3.9: tab aktif = halaman pager (`pagerState.currentPage`; 0=Utama, 1=Pengaturan, 2=Pembaruan; sebelumnya
    // `selectedTab`). `rememberPagerState` menyimpan halaman saat rotasi/pembuatan ulang proses.
    // Batch 1.4.13 (permintaan user: pulihkan tab terakhir): `LeaveGuard` menghapus task saat user pergi, sehingga
    // state tersimpan pager ikut hilang dan buka-ulang selalu di tab Utama. Halaman yang sudah DIAM (`settledPage`,
    // bukan di tengah geseran) ditulis ke `Prefs.lastTab`; dibaca SEKALI saat layar pertama dibuat dan dijepit ke
    // rentang tab (`restoredTab`). State tersimpan (rotasi/proses dimatikan) tetap menang atas `initialPage`.
    val prefs = remember { Prefs(ctx) }
    val pagerState = rememberPagerState(initialPage = remember { restoredTab(prefs.lastTab) }) { TAB_COUNT }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            if (page != prefs.lastTab) prefs.lastTab = page // tanpa tulis ulang nilai yang sama saat start
        }
    }
    // Batch 1.4.43 (pindah tab LEWAT NAVBAR = fade in-out, bukan geser): `TabFade` memudarkan halaman lama,
    // melompatkan pager, lalu memudarkan halaman tujuan. `targetTab` = tab yang diketuk/dilepas jari (langsung);
    // dipakai navbar hanya selama fade. Batch 1.4.44: geser jari di ISI tab tetap animasi pager bawaan.
    val fade = remember(pagerState) { TabFade(pagerState) }
    var targetTab by remember { mutableIntStateOf(pagerState.currentPage) }
    var showRunConfirm by rememberSaveable { mutableStateOf(false) } // v11: konfirmasi sebelum jalankan manual
    // Batch 1.4.102: halaman penuh aktif (null = tab). Back menutupnya lebih dulu; navbar disembunyikan selama terbuka.
    var detail by rememberSaveable { mutableStateOf<DetailPage?>(null) }
    BackHandler(enabled = detail != null) { detail = null }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val onFeedback: (String) -> Unit = { msg -> scope.launch { snackbarHostState.showFeedback(msg) } }

    // v11: toast hasil fstrim manual — hanya saat transisi running true->false (bukan komposisi
    // awal, biar tak muncul spontan dari riwayat lama saat app baru dibuka/rotasi).
    var wasRunning by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(ui.running) {
        if (wasRunning && !ui.running) {
            snackbarHostState.showFeedback(
                if (ui.lastOk) "Penyimpanan berhasil dirapikan." else "Gagal merapikan penyimpanan. Lihat Riwayat."
            )
        }
        wasRunning = ui.running
    }

    // Batch 1.3.9: transisi tab = slider `LagTabPager` (TabChrome.kt). Fade manual v76 (`tabAlphas`/`tabComposed`/
    // `transitioning`, pra-komposisi sebelum fade, pemblokir sentuhan) dan gestur geser v77 dihapus: pager membawa
    // halaman mengikuti jari dan menangani gulir anak sendiri.

    Scaffold(
        containerColor = Color.Transparent, // v61: backdrop berglow dari LagFixTheme tampil di belakang
        topBar = {
            TopAppBar(
                // v171: judul = layar aktif (dulu "LagFix (fstrim)" di kedua tab -> tak jelas sedang di layar mana).
                // Batch 1.3.7: + "Pembaruan" (indeks = `tabTitle`; Batch 1.4.1: daftar privat di TabChrome.kt).
                // Batch 1.3.9: judul mengikuti `pagerState.currentPage` (berganti di tengah geseran).
                title = { Text(detail?.title ?: tabTitle(pagerState.currentPage)) },
                navigationIcon = { if (detail != null) DetailBackButton { detail = null } },
                // Batch 1.3.8 (laporan user: header terlalu tebal): 64 dp (bawaan M3) -> 48 dp; 1.3.9 (user: "masih
                // bisa dibikin lebih slim lagi") -> `TOP_BAR_HEIGHT` 40 dp.
                expandedHeight = TOP_BAR_HEIGHT,
                colors = glassTopBarColors()
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            // Batch 1.3.8 (laporan user: bilah navigasi terlalu tebal): `LagNavBar` (TabChrome.kt), dulu
            // `NavigationBar` M3 80 dp; 1.3.9: 48 dp + inset gestur. Semantik tab, titik Badge tak berubah.
            // Batch 1.4.0: kapsul melayang + indikator meluncur; `position` = halaman + pecahan geser pager (dipakai
            // indikator saat user menggeser isi tab). Batch 1.4.43: ketuk/lepas jari di bilah = fade (`TabFade`).
            if (detail == null) LagNavBar(
                selectedTab = { if (fade.fading) targetTab else pagerState.currentPage }, // 1.4.46: dibaca lambat
                updateAvailable = ui.updateResult is UpdateResult.Available,
                position = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                onSelect = { tab ->
                    targetTab = tab
                    fade.select(tab, scope)
                }
            )
        }
    ) { pad ->
        // Batch 1.4.44: `LagTabPager` (TabChrome.kt): geser isi = pager bawaan; pindah via navbar = `TabFade`.
        // Callback/state/argumen tab identik 1.3.8.
        val openDetail = detail
        if (openDetail != null) {
            DetailScreen(
                page = openDetail,
                ui = ui,
                ctx = ctx,
                onFeedback = onFeedback,
                onAboutClick = { showAbout = true },
                modifier = Modifier.padding(pad).fillMaxSize()
            )
        } else LagTabPager(
            state = pagerState,
            alpha = { fade.alpha.value },
            swipeEnabled = { !fade.fading }, // 1.4.46: dibaca di LagTabPager, bukan di Scaffold
            modifier = Modifier.padding(pad).fillMaxSize()
        ) { tab ->
            when (tab) {
                0 -> MainTab(
                    ui = ui,
                    ctx = ctx,
                    onRunNow = { showRunConfirm = true }, // v11: minta konfirmasi dulu
                    onGrant = ::requestShizukuPermission,
                    onOpenDetail = { detail = it }
                )
                1 -> SettingsTab(
                    ui = ui,
                    ctx = ctx,
                    vm = vm,
                    onFeedback = onFeedback,
                    onOpenDetail = { detail = it }
                )
                TAB_UPDATE -> UpdateTab(
                    ui = ui,
                    ctx = ctx,
                    versionName = versionName,
                    downloadProgress = { vm.downloadProgress }, // v171: dibaca di bilah progres saja
                    installing = { vm.installing }, // v179
                    onCheckUpdate = vm::checkUpdate,
                    onInstallUpdate = vm::installUpdate
                )
                // Batch 1.4.41: dashboard pemantauan izin; baris Shizuku = aksi yang sama dgn hero tab Utama.
                else -> PermissionTab(
                    ui = ui,
                    ctx = ctx,
                    onShizukuAction = {
                        if (ui.shizuku == ShizukuState.NEED_PERMISSION) {
                            requestShizukuPermission()
                        } else {
                            openShizuku(ctx, ui.shizuku)
                        }
                    }
                )
            }
        }

        if (showAbout) {
            AboutDialog(
                versionName = versionName,
                packageName = ctx.packageName,
                onOpenSource = { openUrl(ctx, AppLinks.source) },
                onDismiss = { showAbout = false }
            )
        }

        if (showRunConfirm) { // v11 (tab konfirmasi): konfirmasi sebelum memicu operasi TRIM
            AlertDialog(
                onDismissRequest = { showRunConfirm = false },
                confirmButton = {
                    TextButton(onClick = {
                        showRunConfirm = false
                        // v71 (M4): tick ringan; ikut pengaturan sentuhan sistem
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.runNow()
                    }) { Text("Rapikan") }
                },
                dismissButton = {
                    TextButton(onClick = { showRunConfirm = false }) { Text("Batal") }
                },
                // Batch 1.4.14: bahasa awam; Batch 1.4.22: kata fstrim hilang dari isi dialog (TRIM disebut sekali).
                title = { Text("Rapikan penyimpanan sekarang?") },
                text = { Text(RUN_CONFIRM_BODY) }
            )
        }
    }
}

// v10: tab "Utama" — status Shizuku, aksi jalankan fstrim, Riwayat, Statistik. (Batch 1.3.7: Pembaruan + label
// versi pindah ke tab Pembaruan.)
@Composable
private fun MainTab(
    ui: UiState,
    ctx: Context,
    onRunNow: () -> Unit,
    onGrant: () -> Unit,
    onOpenDetail: (DetailPage) -> Unit
) {
    // v68 (M3): status Shizuku + tombol run digabung jadi hero (HomeHero.kt). Callback, kondisi
    // enabled (READY && !running), dan semua teks identik v67; progress hanya saat running.
    // v171: + ringkasan jadwal otomatis (dulu hanya terlihat di tab Pengaturan).
    val scheduleLine = if (ui.enabled) {
        "Jadwal otomatis aktif · tiap ${formatInterval(ui.intervalMinutes)}"
    } else {
        "Jadwal otomatis nonaktif · atur di tab Pengaturan"
    }
    // Batch 1.4.14: hasil terakhir + "N menit lalu" ikut tampil di hero (penentuan dilewati/berhasil/gagal = Riwayat).
    val hasRun = ui.lastRunMs != 0L
    val lastSkipped = ui.log.firstOrNull()?.contains("dilewati") == true
    HeroStatusCard(
        state = ui.shizuku,
        running = ui.running,
        scheduleLine = scheduleLine,
        onGrant = onGrant,
        onOpen = { openShizuku(ctx, ui.shizuku) },
        onRunNow = onRunNow,
        lastRunVerdict = if (hasRun) runVerdict(lastSkipped, ui.lastOk) else null,
        lastRunAgo = if (hasRun) formatAgo(System.currentTimeMillis(), ui.lastRunMs) else null
    )

    // Batch 1.4.17 (permintaan user: kartu bertumpuk yang bergulir ke bawah terlalu ramai bagi user awam): Riwayat dan
    // Statistik dulu DUA kartu di bawah kartu utama (daftar 5 baris + grafik langsung tampil, harus digulir). Kini satu
    // kartu berbaris lipat, tertutup dari awal; hasil terakhir sudah ada di kartu utama. Isinya tak berubah.
    HistoryCard(ui) { onOpenDetail(DetailPage.HISTORY) }
}

// Batch 1.4.17: kartu Riwayat = SATU baris. Batch 1.4.29: sheet berhalaman. Batch 1.4.102 (perintah user: retensi
// riwayat lebih leluasa ditampilkan VERTIKAL): ubin navigasi ini membuka HALAMAN penuh `HistoryScreen` (daftar proses
// menggulir terisolasi, `LazyColumn` berkunci + `contentType`), bukan lagi sheet yang dipecah horizontal.
@Composable
private fun HistoryCard(ui: UiState, onOpen: () -> Unit) {
    // Riwayat = tile segmen 1.4.68 (LED status + ringkasan jumlah/retensi + pil "Lihat" bila proses terakhir GAGAL).
    val skipped = ui.log.firstOrNull()?.contains("dilewati") == true
    val historyTone = when {
        ui.lastRunMs == 0L || skipped -> SegmentTone.NEUTRAL
        ui.lastOk -> SegmentTone.OK
        else -> SegmentTone.ATTENTION
    }
    GlassCard(Modifier.fillMaxWidth(), animateSize = true) { // v71 (M4): tinggi kartu halus saat isi berubah
        Column(Modifier.padding(FoldCardPadding).padding(top = LagSpacing.sm)) {
            SettingsSegmentTile(
                title = "Riwayat",
                onClick = onOpen,
                summary = historySummary(ui.log.size),
                tone = historyTone,
                actionLabel = "Lihat"
            )
        }
    }
}

private const val HISTORY_ITEM_TYPE = "log"

/** Tombol kembali bilah atas halaman penuh: cakram + chevron kiri (`MenuChevron`), area sentuh setinggi bilah atas. */
@Composable
private fun DetailBackButton(onClick: () -> Unit) {
    Box(
        Modifier
            .size(TOP_BAR_HEIGHT)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = "Kembali" },
        contentAlignment = Alignment.Center
    ) { MenuChevron(MaterialTheme.colorScheme.primary, pointLeft = true) }
}

/** Isi halaman penuh [page] di bawah bilah atas; Riwayat = daftar vertikal, Info & diagnostik = bagian bertumpuk. */
@Composable
private fun DetailScreen(
    page: DetailPage,
    ui: UiState,
    ctx: Context,
    onFeedback: (String) -> Unit,
    onAboutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val body = modifier.padding(horizontal = LagSpacing.lg).padding(top = LagSpacing.md)
    when (page) {
        DetailPage.HISTORY -> HistoryScreen(ui, body)
        DetailPage.DIAGNOSTICS -> InfoDiagnosticScreen(ctx, onAboutClick, onFeedback, body)
    }
}

// Halaman Riwayat: kepala (hasil terakhir + pemicu), Statistik (bila ada data), lalu SEMUA proses tersimpan (retensi di
// `Prefs`) sebagai `LazyColumn` terisolasi. Kunci item = teks baris + urutan kemunculan (unik walau baris kembar).
@Composable
private fun HistoryScreen(ui: UiState, modifier: Modifier = Modifier) {
    val hasStats = remember(ui.log) { parseRunStats(ui.log).isNotEmpty() }
    val keys = remember(ui.log) {
        val seen = HashMap<String, Int>()
        ui.log.map { line ->
            val n = seen.getOrDefault(line, 0)
            seen[line] = n + 1
            "$line#$n"
        }
    }
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = LagSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(LagSpacing.md)
    ) {
        item(key = "head", contentType = "head") {
            Column(verticalArrangement = Arrangement.spacedBy(LagSpacing.xs)) { HistoryHead(ui, showListLabel = false) }
        }
        if (hasStats) {
            item(key = "stats", contentType = "stats") {
                Column(verticalArrangement = Arrangement.spacedBy(LagSpacing.md)) { StatsSection(ui.log) }
            }
        }
        if (ui.log.isNotEmpty()) {
            item(key = "label", contentType = "label") {
                Text(
                    "Proses terbaru",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        itemsIndexed(
            items = ui.log,
            key = { index, _ -> keys[index] },
            contentType = { _, _ -> HISTORY_ITEM_TYPE }
        ) { _, line -> LogLine(line) }
    }
}

// Kepala halaman Riwayat: hasil terakhir, waktu, pemicu, label daftar (isi & kondisi identik versi lipat lama).
@Composable
private fun HistoryHead(ui: UiState, showListLabel: Boolean = true) {
    if (ui.lastRunMs == 0L) {
        HistoryEmptyState() // v68 (M3): copy lama "Belum pernah dijalankan" + petunjuk aksi
    } else {
        // v171: hasil terakhir = baris utama berwarna status. Penentuan dilewati/berhasil/gagal identik versi lama.
        val skipped = ui.log.firstOrNull()?.contains("dilewati") == true
        val statusColors = LocalStatusColors.current
        val verdict = when {
            skipped -> "Dilewati (Shizuku belum siap)" to statusColors.warning
            ui.lastOk -> "Berhasil" to statusColors.success
            else -> "Gagal" to MaterialTheme.colorScheme.error
        }
        Text("Terakhir: ${verdict.first}", style = MaterialTheme.typography.titleSmall, color = verdict.second)
        Text(formatTime(ui.lastRunMs), style = MaterialTheme.typography.bodySmall)
    }
    // v38: pemicu run terakhir (Manual/Otomatis) dari baris log terbaru; baris lama tanpa token = tak ditampilkan.
    val lastTrigger = ui.log.firstOrNull()?.let { parseLogLine(it)?.trigger }.orEmpty()
    val lastTriggerLabel = if (ui.lastRunMs != 0L) triggerLabel(lastTrigger) else null
    if (lastTriggerLabel != null) {
        Text("Dipicu oleh: $lastTriggerLabel", style = MaterialTheme.typography.bodySmall)
    }
    if (showListLabel && ui.log.isNotEmpty()) {
        Text(
            "Proses terbaru", // v171: label daftar, memisahkannya dari baris hasil terakhir di atas
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = LagSpacing.xs)
        )
    }
}

private const val INTERVAL_MIN_PER_DAY = 1440L
private const val INTERVAL_MIN_PER_HOUR = 60L

// v44: menit -> teks manusiawi ("15 menit", "1 jam 30 menit", "3 hari"). Murni format, 0 side-effect.
internal fun formatInterval(minutes: Long): String {
    val d = minutes / INTERVAL_MIN_PER_DAY
    val h = (minutes % INTERVAL_MIN_PER_DAY) / INTERVAL_MIN_PER_HOUR
    val m = minutes % INTERVAL_MIN_PER_HOUR
    val parts = buildList {
        if (d > 0) add("$d hari")
        if (h > 0) add("$h jam")
        if (m > 0) add("$m menit")
    }
    return parts.joinToString(" ").ifEmpty { "0 menit" }
}

// v10: tab "Pengaturan" — jadwal otomatis + interval (dipindah dari Utama, sama persis logic/callback-nya, cuma beda
// lokasi tab) + BARU: pemilih tema (Ikuti sistem/Terang/Gelap).
// Batch 1.4.15 (lanjutan refactor UI awam): hanya teks (jadwal, penjaga latar belakang, kartu boot, dialog Tentang);
// callback, kondisi `enabled`, Prefs, dan alur Shizuku TIDAK berubah. Teks berkeadaan = `SettingsCopy.kt`.
// Batch 1.4.17 (permintaan user: kartu bertumpuk yang bergulir ke bawah terlalu ramai bagi user awam): LIMA kartu jadi
// DUA. "Jadwal" (inti tab) tetap kartu sendiri; penjaga jadwal, tampilan, boot, dan info jadi baris lipat dalam SATU
// kartu "Pengaturan lain" (hanya satu terbuka sekaligus, tersimpan lintas rotasi). Isi tiap bagian dipindah apa adanya:
// callback, kondisi `enabled`, Prefs, dan alur Shizuku TIDAK berubah.
@Composable
private fun SettingsTab(
    ui: UiState,
    ctx: Context,
    vm: MainViewModel,
    onFeedback: (String) -> Unit,
    onOpenDetail: (DetailPage) -> Unit
) {
    ScheduleCard(ui = ui, vm = vm, onFeedback = onFeedback)
    MoreSettingsCard(ui = ui, ctx = ctx, vm = vm, onFeedback = onFeedback, onOpenDetail = onOpenDetail)
}

// Kartu Jadwal. Batch 1.4.17: jarak sendiri (kolom menit) + mode sangat sering = lipatan "Atur jarak sendiri"
// (terbuka dari awal hanya bila jarak aktif bukan pilihan cepat atau mode itu menyala: `showAdvancedSchedule`);
// baris "Sekarang: ..." selalu tampil supaya jarak aktif terbaca walau lipatan tertutup.
@Composable
private fun ScheduleCard(ui: UiState, vm: MainViewModel, onFeedback: (String) -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), animateSize = true) {
        Column(Modifier.padding(TextCardPadding), verticalArrangement = Arrangement.spacedBy(LagSpacing.sm)) {
            CardTitle("Jadwal", SCHEDULE_SUBTITLE)
            ToggleRow(
                "Jadwal otomatis",
                ui.enabled,
                description = "Penyimpanan dirapikan berulang sesuai jarak waktu di bawah."
            ) {
                vm.setEnabled(it)
                onFeedback(if (it) "Jadwal otomatis diaktifkan." else "Jadwal otomatis dinonaktifkan.")
            }
            SectionDivider() // v175: sekat antara sakelar jadwal dan bagian interval
            Text("Seberapa sering", style = MaterialTheme.typography.titleSmall)
            // v44 (permintaan user: interval kustom diisi sendiri, biar tak kelamaan nunggu saat
            // uji): chip preset TETAP (nilai jam x 60 -> menit), ditambah kolom angka menit.
            // Batas bawah 15 menit = batas periodik WorkManager (di bawah itu WorkManager diam-diam
            // menaikkannya, jadi ditolak eksplisit di sini). Teks input rememberSaveable -> tahan rotasi.
            // v118: toggle "Interval radikal" (bebas on/off, tanpa batasan) menurunkan batas bawah ke 1 menit.
            val focusManager = LocalFocusManager.current
            val presets = listOf(6L to "6 jam", 12L to "12 jam", 24L to "1 hari", 72L to "3 hari", 168L to "7 hari")
            var customText by rememberSaveable {
                mutableStateOf(
                    if (presets.any { it.first * 60L == ui.intervalMinutes }) "" else ui.intervalMinutes.toString()
                )
            }
            // Batch 1.4.27: "Atur jarak sendiri" = sheet (dulu lipatan inline, terbuka dari awal bila jarak kustom);
            // sheet tak dibuka otomatis, jadi mulai tertutup. `showAdvancedSchedule` tinggal diuji (SettingsCopyTest).
            var advancedOpen by rememberSaveable { mutableStateOf(false) }
            val customValue = customText.toLongOrNull()
            val minInterval = Scheduler.minIntervalMinutes(ui.radicalInterval)
            val customValid = customValue != null && customValue >= minInterval
            val applyCustom: () -> Unit = {
                if (customValue != null && customValid) {
                    vm.setInterval(customValue)
                    onFeedback("Jadwal diubah: tiap ${formatInterval(customValue)}.")
                    focusManager.clearFocus()
                }
            }
            // v176 (laporan user: "kurang finishing"): 5 preset dulu SATU baris geser -> "3 hari" terpotong di tepi
            // kartu dan "7 hari" tak terlihat sama sekali. Kini baris berisi 3 chip berlebar sama (baris terakhir
            // diisi Spacer agar lebarnya seragam); semua preset tampak tanpa menggeser. Aksi chip identik.
            presets.chunked(PRESETS_PER_ROW).forEach { rowPresets ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LagSpacing.sm)) {
                    rowPresets.forEach { (h, label) ->
                        FilterChip(
                            selected = ui.intervalMinutes == h * 60L,
                            onClick = {
                                customText = ""
                                vm.setInterval(h * 60L)
                                onFeedback("Jadwal diubah: tiap $label.")
                            },
                            label = { FitText(label, Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(PRESETS_PER_ROW - rowPresets.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Text(
                "Sekarang: tiap ${formatInterval(ui.intervalMinutes)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SheetMenuRow(title = "Atur jarak sendiri", onClick = { advancedOpen = true })
            if (advancedOpen) MenuSheet(title = "Atur jarak sendiri", onDismiss = { advancedOpen = false }) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LagSpacing.sm),
                    verticalAlignment = Alignment.Top
                ) {
                    OutlinedTextField(
                        value = customText,
                        onValueChange = { customText = it.filter(Char::isDigit).take(6) },
                        modifier = Modifier.weight(1f),
                        // v64: label dipersingkat + 1 baris (sebelumnya membungkus 2 baris & merusak notch outline
                        // di kolom setengah lebar).
                        label = {
                            Text("Kustom (menit)", maxLines = 1, softWrap = false, overflow = TextOverflow.Visible)
                        },
                        singleLine = true,
                        isError = customText.isNotEmpty() && !customValid,
                        supportingText = {
                            Text(
                                if (customText.isNotEmpty() && !customValid) {
                                    intervalMinHint(minInterval, ui.radicalInterval)
                                } else {
                                    // v176: dulu "Interval aktif: 15 / menit" (kata "menit" yatim di baris kedua)
                                    "Aktif: ${formatInterval(ui.intervalMinutes)}"
                                }
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { applyCustom() })
                    )
                    Button(
                        onClick = applyCustom,
                        enabled = customValid,
                        modifier = Modifier.padding(top = 8.dp)
                    ) { Text("Terapkan") }
                }
                SectionDivider() // v175: sekat antara interval dan mode radikal
                // v118 (permintaan user): mode interval radikal (< 15 menit), bebas dinyalakan/dimatikan kapan saja
                // tanpa batasan/konfirmasi. Mati -> interval < 15 menit otomatis dinaikkan ke 15 (lihat setInterval).
                ToggleRow(
                    // v176: dulu "(< 15 menit)" ikut label -> baris kedua hanya "menit)"; rentang sudah di keterangan
                    "Mode sangat sering",
                    ui.radicalInterval,
                    description = "Izinkan jarak 1-14 menit (normalnya minimal 15 menit)."
                ) { on ->
                    vm.setInterval(ui.intervalMinutes, on)
                    if (!on && customValue != null && customValue < Scheduler.MIN_INTERVAL_MINUTES) customText = ""
                    onFeedback(if (on) "Mode sangat sering aktif." else "Mode sangat sering nonaktif.")
                }
                if (ui.radicalInterval) {
                    // v119 (permintaan user): chip preset cepat 1/5/10 menit, tampil hanya saat mode radikal ON.
                    Row(horizontalArrangement = Arrangement.spacedBy(LagSpacing.sm)) {
                        listOf(1L, 5L, 10L).forEach { m ->
                            FilterChip(
                                selected = ui.intervalMinutes == m,
                                onClick = {
                                    customText = ""
                                    vm.setInterval(m)
                                    onFeedback("Jadwal diubah: tiap ${formatInterval(m)}.")
                                },
                                label = { Text("$m menit") }
                            )
                        }
                    }
                    Text(
                        "Boros baterai. Saat HP diam dan layar mati, Android bisa menunda jadwal, " +
                            "jadi waktunya tidak selalu tepat.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

// Kartu "Pengaturan lain" (Batch 1.4.17): empat baris lipat, satu terbuka sekaligus (`SettingsSection` dan
// `toggleSection` di SettingsCopy.kt). Ringkasan satu baris di tiap judul (mis. "Perlu izin baterai" berwarna amber)
// membuat hal yang perlu tindakan terlihat tanpa membuka barisnya.
@Composable
private fun MoreSettingsCard(
    ui: UiState,
    ctx: Context,
    vm: MainViewModel,
    onFeedback: (String) -> Unit,
    onOpenDetail: (DetailPage) -> Unit
) {
    var openSection by rememberSaveable { mutableStateOf<SettingsSection?>(null) }
    val onToggle: (SettingsSection) -> Unit = { openSection = toggleSection(openSection, it) }
    // v83 (H2(1), perintah user): atur setting sistem `fstrim_mandatory_interval` lewat Shizuku
    // supaya Android memaksa fstrim saat boot. Nilai sistem DIBACA dulu & ditampilkan (tak menimpa
    // diam-diam), hasil tulis dibuktikan baca-ulang, dan ada Reset (nilai bertahan stlh uninstall).
    // Tombol vertikal (fillMaxWidth) spy tak terpotong di font scale besar. 0 perubahan Jadwal.
    val bootTrim = vm.bootTrim
    val shizukuReady = ui.shizuku == ShizukuState.READY
    LaunchedEffect(ui.shizuku) { vm.refreshBootTrim() }
    // Peluncur izin notifikasi dipasang di sini (selalu dikomposisi), BUKAN di dalam baris lipat yang bisa tertutup.
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        // v27: granted atau tidak, service tetap dinyalakan — kalau ditolak, cuma
        // notifikasinya yang tak tampil (kontrak Android), foreground service-nya sendiri
        // tetap jalan seperti biasa.
        vm.setPersistentService(true)
    }
    val keepAlive = keepAliveSummary(
        batteryUnrestricted = ui.batteryUnrestricted,
        backgroundRestricted = ui.backgroundRestricted,
        guardOn = ui.persistentServiceEnabled
    )
    // Batch 1.4.27 (perintah user: menu dikelompokkan per sheet, bukan menjalar ke bawah): tiap baris membuka
    // SATU sheet berisi kelompoknya; isi (halaman `KeepAlive*`, `ThemePickerContent`, `BootTrimBody`,
    // `Info*`) tak berubah.
    // Batch 1.4.68 (perintah user: menu segmentasi lebih premium & actionable): tiap menu = tile segmen ber-LED status;
    // yang perlu tindakan (amber) menampilkan pil aksi di kanan. Sheet yang dibuka dan isinya tak berubah.
    val bootTone = when {
        !shizukuReady -> SegmentTone.ATTENTION
        bootTrim.reading == BootTrimReading.Value(BootTrimSetting.EVERY_REBOOT_MS) -> SegmentTone.OK
        else -> SegmentTone.NEUTRAL
    }
    // Batch 1.4.99 (perintah user, tangkapan layar tab Pengaturan padat): tab hanya memuat ubin Jadwal; sisanya = ubin
    // NAVIGASI 2x2 di bawahnya (tiap ubin membuka sheet-nya; isi sheet tak berubah). Tinggi baris disamakan.
    GlassCard(Modifier.fillMaxWidth(), animateSize = true) {
        Column(
            Modifier.padding(FoldCardPadding).padding(top = LagSpacing.md),
            verticalArrangement = Arrangement.spacedBy(LagSpacing.md)
        ) {
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(LagSpacing.md)
            ) {
                SettingsSegmentTile(
                    title = "Jaga jadwal tetap jalan",
                    onClick = { onToggle(SettingsSection.KEEP_ALIVE) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    summary = keepAlive.text,
                    tone = if (keepAlive.needsAttention) SegmentTone.ATTENTION else SegmentTone.OK,
                    actionLabel = "Atur",
                    stacked = true
                )
                SettingsSegmentTile(
                    title = "Tampilan",
                    onClick = { onToggle(SettingsSection.THEME) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    summary = LocalAppTheme.current.label,
                    stacked = true
                )
            }
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(LagSpacing.md)
            ) {
                SettingsSegmentTile(
                    title = "Rapikan saat HP dinyalakan",
                    onClick = { onToggle(SettingsSection.BOOT_TRIM) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    summary = bootTrimSummary(shizukuReady, bootTrim.reading),
                    tone = bootTone,
                    actionLabel = "Siapkan",
                    stacked = true
                )
                SettingsSegmentTile(
                    title = "Info & diagnostik",
                    onClick = { onOpenDetail(DetailPage.DIAGNOSTICS) }, // Batch 1.4.102: halaman penuh
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    stacked = true
                )
            }
        }
    }
    val closeSheet = { openSection = null }
    when (openSection) {
        SettingsSection.KEEP_ALIVE -> MenuSheet(
            "Jaga jadwal tetap jalan",
            closeSheet,
            listOf<MenuPage>(
                { KeepAliveGuidePage(ctx = ctx) },
                {
                    KeepAliveSwitchPage(
                        ui = ui,
                        ctx = ctx,
                        vm = vm,
                        onFeedback = onFeedback,
                        onRequestNotificationPermission = {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    )
                }
            )
        )
        SettingsSection.THEME -> MenuSheet("Tampilan", closeSheet) { ThemePickerContent() }
        SettingsSection.BOOT_TRIM -> MenuSheet("Rapikan saat HP dinyalakan", closeSheet) {
            BootTrimBody(ui = ui, vm = vm)
        }
        SettingsSection.INFO, null -> Unit // INFO kini halaman penuh (`DetailPage.DIAGNOSTICS`), bukan sheet
    }
}

// v49 (milestone "Kartu panduan jadwal", dipilih user; menggantikan paragraf teks "Autostart"
// v24 yg dulu di kartu Jadwal — DIPINDAH ke sini & dilengkapi, bukan diduplikasi).
// Dasar bukti: logcat v41 (XOS `TranManualCleanMgr` SIGKILL saat swipe-Recents + tolak restart
// servis) — cuma poin 1 yg TERBUKTI di HP ini. Poin 2 (Kunci Recents) & 3 (Autostart) = praktik
// umum ROM, BELUM diverifikasi di HP ini -> teksnya sengaja berhati-hati, tanpa klaim pasti.
// Tombol hanya membuka Info Aplikasi (intent standar Android, 0 tebakan nama activity per ROM
// -> tetap patuh alasan v24: tak ada intent Autostart khusus merek).
// v27 (fitur opsional, HANYA utk user yg sudah coba opsi baterai/Autostart di atas & masih
// bermasalah — konsultasi eksplisit dgn user sebelum dibuat, lihat riwayat v25/v26, dikerjakan v27). 0 logic
// fstrim baru — cuma menjaga proses tetap hidup, jadwal periodik tetap lewat WorkManager
// (Scheduler.apply(), 0 diubah).
// Batch 1.4.29: KeepAliveBody dipecah jadi DUA halaman sheet (isi & kondisi identik): (1) panduan + tombol Info
// Aplikasi/Autostart, (2) status baterai + sakelar penjaga + sakelar Recents. Dulu satu kolom dengan lipatan inline.
@Composable
private fun KeepAliveGuidePage(ctx: Context) {
    Text(GUIDE_FOLD_LABEL, style = MaterialTheme.typography.titleSmall)
    Text(
        "Jadwal otomatis jalan di latar belakang, jadi HP tidak boleh mematikan LagFix. " +
            "Yang paling berpengaruh:",
        style = MaterialTheme.typography.bodySmall
    )
    Text(
        "• Jangan geser LagFix dari daftar aplikasi terbaru (Recents). Di HP seperti " +
            "Infinix/Tecno (XOS), menggesernya langsung mematikan proses LagFix. " +
            "Untuk keluar cukup tekan Home.",
        style = MaterialTheme.typography.bodySmall
    )
    Text(
        "• Kunci LagFix di Recents kalau HP punya opsinya (biasanya tahan kartu aplikasi, " +
            "lalu pilih Kunci). Ini melindungi dari \"Bersihkan semua\"; menggeser satu " +
            "kartu tetap bisa mematikannya di sebagian HP.",
        style = MaterialTheme.typography.bodySmall
    )
    Text(
        "• Izinkan \"Autostart\" / \"Latar belakang\" di App Management atau Phone " +
            "Master/Security App bawaan HP. Nama menu beda-beda tiap merek & versi.",
        style = MaterialTheme.typography.bodySmall
    )
    Text(
        "Tidak ada jaminan 100%: sistem HP tetap bisa mematikan aplikasi kapan saja.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    TextButton(
        onClick = {
            runCatching {
                ctx.startExternal(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", ctx.packageName, null)
                    )
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
        contentPadding = FlushPadding,
        shape = FlushShape
    ) {
        FitText("Buka Info Aplikasi LagFix", Modifier.weight(1f))
        Text("↗", Modifier.decorative())
    }
    // v105 (perintah user, konfigurasi_bypass_restricted_os.md bagian 3): menggantikan aturan
    // lama v24/v49 "tak ada intent khusus merek" HANYA untuk Xiaomi/Samsung/Huawei (VendorSettings.kt).
    TextButton(
        onClick = { openVendorBatterySettings(ctx) },
        modifier = Modifier.fillMaxWidth(),
        contentPadding = FlushPadding,
        shape = FlushShape
    ) {
        FitText(AUTOSTART_ROW_LABEL, Modifier.weight(1f))
        Text("↗", Modifier.decorative())
    }
}

@Composable
private fun KeepAliveSwitchPage(
    ui: UiState,
    ctx: Context,
    vm: MainViewModel,
    onFeedback: (String) -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var persistInfoOpen by rememberSaveable { mutableStateOf(false) } // v171: catatan layanan persisten
    if (ui.batteryUnrestricted) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(BATTERY_FREE_LABEL, Modifier.weight(1f))
            Text("✓", Modifier.decorative())
        }
    } else {
        Text(
            "Jadwal bisa meleset karena HP menghemat baterai untuk LagFix.",
            style = MaterialTheme.typography.bodySmall
        )
        TextButton(
            onClick = { runCatching { ctx.startExternal(batteryOptimizationIntent(ctx)) } },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = FlushPadding,
            shape = FlushShape
        ) {
            FitText("Izinkan LagFix berjalan bebas", Modifier.weight(1f))
            Text("↗", Modifier.decorative())
        }
    }
    // v111 (kandidat (ii)): baris di atas hanya mengecek optimasi baterai; pembatasan latar belakang
    // (`isBackgroundRestricted`) dicek & ditampilkan terpisah supaya ✓ di atas tak jadi sinyal aman palsu.
    if (ui.backgroundRestricted) BackgroundRestrictedNotice(ctx)
    SectionDivider() // v175: sekat antara status baterai/peringatan dan sakelar layanan persisten
    ToggleRow(
        "Jaga LagFix tetap hidup",
        ui.persistentServiceEnabled,
        description = KEEP_ALIVE_DESCRIPTION
    ) { turnOn ->
        // v34 (investigasi lanjutan) — user sudah toggle ON, tapi 0 entri
        // diag_persistent_service baru muncul sama sekali di Log Diagnostik — beda dari
        // sekedar dugaan, ini instrumentasi utk BISECT 2 kemungkinan: handler toggle Compose
        // ini sendiri yg 0 pernah tereksekusi (masalah UI), ATAU handler jalan normal tapi
        // `PersistentTrimService.onStartCommand()` yg 0 pernah ke-trigger OS (masalah
        // service/OS). File `diag_toggle_pressed_*` ini ditulis SEGERA saat toggle ditekan,
        // 0 tergantung apapun stlh ini — kalau file ini ADA tapi
        // `diag_persistent_service_*` TETAP 0 ada, itu bukti kuat masalahnya di level
        // OS/service (`PersistentTrimService` 0 pernah benar2 di-start OS meski
        // `ContextCompat.startForegroundService()` dipanggil). Kalau file toggle_pressed
        // ini SENDIRI 0 ada, masalahnya malah di level UI (toggle 0 ke-trigger).
        scope.launch(Dispatchers.IO) {
            CrashLogger.logDiagnostic(
                ctx, "toggle_pressed",
                "Toggle 'Layanan latar depan persisten' ditekan -> target=$turnOn " +
                    "(state sebelumnya=${ui.persistentServiceEnabled}, SDK ${Build.VERSION.SDK_INT})"
            )
        }
        if (turnOn &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        ) {
            LeaveGuard.markExternal() // v140: dialog izin = Activity lain di depan; jangan hapus task
            onRequestNotificationPermission()
        } else {
            vm.setPersistentService(turnOn)
        }
        onFeedback(if (turnOn) "Penjaga LagFix diaktifkan." else "Penjaga LagFix dimatikan.")
    }
    // v171: keterangan toggle dipecah: inti tampil di bawah label, sisanya terlipat (isi kalimat tak diubah).
    FoldHeader("Catatan tentang fitur ini", persistInfoOpen) { persistInfoOpen = !persistInfoOpen }
    if (persistInfoOpen) {
        Text(
            "Nama teknisnya layanan latar depan persisten (nama yang tampil di tile dan notifikasi). " +
                "Coba dulu opsi baterai & Autostart di atas sebelum ini. Buka LagFix lewat ikon, " +
                "widget, atau " +
                "tile. Bila sakelar Sembunyikan dari Recents aktif, meninggalkan aplikasi juga menutup layarnya " +
                "(dialog kembali ke awal; tab terakhir dipulihkan saat dibuka lagi).",
            style = MaterialTheme.typography.bodySmall
        )
    }
    // v28 (investigasi laporan "toggle aktif, izin POST_NOTIFICATIONS muncul, tapi
    // notifikasi permanen tak pernah kelihatan"): izin runtime POST_NOTIFICATIONS BEDA dari
    // toggle "Izinkan notifikasi" di level OS/Setelan HP (mis. XOS/MIUI kadang punya toggle
    // sendiri per app terpisah dari izin Android) — service TETAP jalan di kedua kasus
    // (`startForeground()` tidak butuh notifikasi benar2 tampil, cuma butuh izin utk boleh
    // MENCOBA menampilkan), makanya proses bisa hidup tanpa user pernah lihat notifnya.
    // `ui` sbg key: re-check tiap `vm.refresh()` (mis. balik dari Setelan HP via onResume).
    if (ui.persistentServiceEnabled) {
        val notifEnabled = remember(ui) { NotificationManagerCompat.from(ctx).areNotificationsEnabled() }
        if (!notifEnabled) {
            Text(
                "Notifikasi LagFix dimatikan di Setelan HP, jadi notifikasi tetapnya tidak terlihat. " +
                    "Fitur ini tetap bekerja; hanya penandanya yang tersembunyi. " +
                    "Untuk menampilkannya: Setelan > Aplikasi > LagFix > Notifikasi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
    // Batch 1.4.21 (perintah user): sakelar on-off "exclude from recent apps", dikendalikan user sendiri.
    SectionDivider()
    ToggleRow(
        RECENTS_TOGGLE_LABEL,
        ui.excludeFromRecents,
        description = RECENTS_TOGGLE_DESCRIPTION
    ) { turnOn ->
        vm.setExcludeFromRecents(turnOn)
        onFeedback(if (turnOn) "LagFix disembunyikan dari Recents." else "LagFix tampil lagi di Recents.")
    }
    // Batch 1.4.23: bila pemutus hapus-task sudah terbuka, sakelar ON tinggal menyembunyikan kartu; beri tahu user.
    if (ui.excludeFromRecents) {
        val tripped = remember(ui) { LeaveGuard.breakerTripped(ctx) }
        if (tripped) {
            Text(
                RECENTS_BREAKER_NOTE,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// v83 (H2(1)): isi baris boot-trim (dulu kartu sendiri); nilai sistem dibaca dari `vm.bootTrim`.
@Composable
private fun BootTrimBody(ui: UiState, vm: MainViewModel) {
    var bootInfoOpen by rememberSaveable { mutableStateOf(false) } // v171: catatan "Paksa trim saat reboot"
    val bootTrim = vm.bootTrim
    val shizukuReady = ui.shizuku == ShizukuState.READY
    Text(
        "Eksperimental · belum teruji di HP ini", // dulu subjudul kartu (CardTitle); kini baris pertama isi
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
        "Meminta Android merapikan penyimpanan setiap kali HP dinyalakan, tanpa menunggu Shizuku " +
            "aktif. Pengaturan ini tersimpan di sistem dan tetap ada walau LagFix dihapus: tekan " +
            "\"Kembalikan ke bawaan Android\" untuk membatalkannya.",
        style = MaterialTheme.typography.bodySmall
    )
    // v171: sisa penjelasan lama terlipat (kalimatnya tak diubah, hanya dipindah dari paragraf tunggal).
    FoldHeader("Detail teknis", bootInfoOpen) { bootInfoOpen = !bootInfoOpen }
    if (bootInfoOpen) {
        Text(
            "Teknisnya: setting sistem ${BootTrimSetting.KEY} diatur ke 1 ms (batas \"paksa fstrim\" " +
                "bawaan Android). " +
                "Cara kerja ini dari laporan pengguna mFSTRIM dan BELUM diverifikasi di HP ini. Shizuku " +
                "hanya dibutuhkan saat mengubah. Trim oleh sistem ini TIDAK masuk Riwayat; jejaknya bisa " +
                "dicari lewat \"Ambil paket log lengkap\" di Info & diagnostik.",
            style = MaterialTheme.typography.bodySmall
        )
    }
    SectionDivider() // v175: sekat antara penjelasan dan nilai sistem + aksinya
    val reading = bootTrim.reading
    Text(bootTrimStatusLine(shizukuReady, reading), style = MaterialTheme.typography.bodyMedium)
    bootTrim.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    val alreadyOn = reading == BootTrimReading.Value(BootTrimSetting.EVERY_REBOOT_MS)
    val canChange = shizukuReady && !bootTrim.busy && reading != null
    // Batch 1.4.20 (rekaman 1.4.19): bila sudah 1 ms, tombol "Ganti ke tiap HP dinyalakan" tak punya aksi dan hanya
    // tampil sebagai tombol mati yang hampir tak terbaca; status di atasnya sudah menjelaskan keadaannya.
    if (!alreadyOn) {
        Button(
            onClick = { vm.changeBootTrim(true) },
            enabled = canChange,
            modifier = Modifier.fillMaxWidth()
        ) {
            FitText(bootTrimActionLabel(reading))
        }
    }
    TextButton(
        onClick = { vm.changeBootTrim(false) },
        enabled = canChange && reading != BootTrimReading.Unset,
        modifier = Modifier.fillMaxWidth()
    ) { FitText("Kembalikan ke bawaan Android") }
}

// v31 (laporan user: fix v30 blm cukup — folder Download/LagFix/ tetap 0 muncul di file
// manager HP ini). Pembaca log LANGSUNG di dalam aplikasi (lepas dari ketergantungan file
// manager/OS pihak lain menampilkan folder baru) + tombol salin teks.
// v79 (M5): Log Diagnostik (dilipat; daftar log baru dimuat saat dibuka) + Tautan jadi 1 kartu "Info & diagnostik".
// v12: tautan dipindah dari tab Utama biar tab Utama cuma isi fitur utama (status/aksi/riwayat/pembaruan).
// Batch 1.4.29: Info & diagnostik = DUA halaman sheet: (1) tautan + Tentang, (2) pembaca Log diagnostik langsung.
@Composable
private fun InfoLinksPage(ctx: Context, onAboutClick: () -> Unit) {
    LinkRow("Lihat kode sumber") { openUrl(ctx, AppLinks.source) }
    SectionDivider()
    LinkRow("Laporkan masalah") { openUrl(ctx, AppLinks.newIssue) }
    SectionDivider()
    AboutRow("Tentang aplikasi") { onAboutClick() } // v9 (E2): konsolidasi info app
}

// v31: pembaca log diagnostik/crash LANGSUNG di dalam aplikasi (CrashLogger.listLogs()) — dibuat
// krn laporan user file Download/LagFix/ tetap 0 muncul di file manager HP walau v30 sudah
// perbaiki penulisannya. App baca lewat ContentResolver miliknya sendiri, lepas total dari
// ketergantungan indexing/tampilan file manager OS/OEM pihak lain. Kalau daftar di sini tetap
// kosong stlh "Muat ulang", itu bukti kuat penulisannya sendiri yg gagal (beda diagnosis dari
// soal visibility saja). IO (query MediaStore + baca file) dijalankan di Dispatchers.IO, state
// dialog/isi log yg sedang dibuka pakai rememberSaveable spy bertahan dari rotasi layar.
@Composable
private fun InfoDiagnosticScreen(
    ctx: Context,
    onAboutClick: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var loading by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    // Batch 1.4.11: pengambilan paket berjalan di `SnapshotRunner` (tingkat proses): status & hasilnya selamat dari
    // Back/penghancuran Activity; UI hanya mengamati (sebelumnya `capturing` lokal + scope Compose = hasil terbuang).
    val outcome by SnapshotRunner.outcome.collectAsState()
    // Batch 1.4.7: bagikan/salin temuan. Batch 1.4.10: nilai awal dibaca dari disk (`Prefs.lastPackage`) agar tombol
    // tetap ada sesudah app ditinggalkan (`LeaveGuard` menghapus task) atau Activity dibuat ulang.
    var lastPackage by remember { mutableStateOf<SnapshotSummary?>(Prefs(ctx).lastPackage) }
    var logs by remember { mutableStateOf<List<CrashLogger.LogFile>>(emptyList()) }
    var loadError by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedContent by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val clipboard = remember { ctx.getSystemService(ClipboardManager::class.java) }

    fun load() {
        loading = true
        loadError = null
        scope.launch(Dispatchers.IO) {
            val result = runCatching { listOfNotNull(DiagJournal.logFile(ctx)) + CrashLogger.listLogs(ctx) }
            withContext(Dispatchers.Main) {
                loading = false
                result.onSuccess { logs = it }.onFailure { loadError = it.message ?: "Gagal memuat daftar log." }
            }
        }
    }
    LaunchedEffect(Unit) { load() }
    // v84 (perintah user: perluas catch logcat): 1 file ringkasan bukti tanpa adb/PC.
    // Batch 1.4.11: hasil yg selesai saat layar ditinggalkan diumumkan SEKALI begitu sheet ini tampil lagi.
    // Batch 1.4.36: efek ini di tingkat sheet (bukan di dalam halaman) agar tak jalan ganda saat halaman diukur ulang.
    LaunchedEffect(outcome) {
        val o = outcome
        if (o != null && SnapshotRunner.claimAnnouncement(o)) {
            val done = o.summary
            if (done != null) {
                lastPackage = done
                onFeedback(done.feedback())
                load()
            } else {
                onFeedback("Snapshot GAGAL: ${o.error ?: "error tidak diketahui"}")
            }
        }
    }

    // Batch 1.4.36 (video user: sheet Info & diagnostik terpotong, isi tak pindah halaman): dulu SATU halaman
    // (aksi + penjelasan terlipat + daftar log) lebih tinggi dari sheet -> terpotong/diperkecil. Kini dipecah per
    // halaman seperti Riwayat: (1) tautan, (2) aksi + paket terakhir, (3) penjelasan tombol (kalimat tak diubah),
    // (4+) daftar log. Batch 1.4.102: kini halaman penuh vertikal (kelompok DIAG_LOG_CHUNK baris per item).
    val pages = buildList<MenuPage> {
        add { InfoLinksPage(ctx = ctx, onAboutClick = onAboutClick) }
        add {
            DiagActionsPage(
                ctx = ctx,
                loading = loading,
                testing = testing,
                lastPackage = lastPackage,
                loadError = loadError,
                noLogs = !loading && logs.isEmpty(),
                onReload = { load() },
                onTestWrite = {
                    testing = true
                    scope.launch(Dispatchers.IO) {
                        val result = CrashLogger.testWrite(ctx)
                        withContext(Dispatchers.Main) {
                            testing = false
                            if (result.isSuccess) {
                                onFeedback("Tes tulis BERHASIL — daftar log dimuat ulang otomatis.")
                                load()
                            } else {
                                val writeFailReason = result.exceptionOrNull()?.message ?: "error tidak diketahui"
                                onFeedback("Tes tulis GAGAL: $writeFailReason")
                            }
                        }
                    }
                },
                onFeedback = onFeedback
            )
        }
        add { DiagExplainPage() }
        if (logs.isNotEmpty()) {
            logs.chunked(DIAG_LOG_CHUNK).forEachIndexed { index, chunk ->
                add {
                    DiagLogPage(
                        showHeading = index == 0,
                        logs = chunk,
                        onOpen = { log ->
                            scope.launch(Dispatchers.IO) {
                                val text = runCatching { log.readText() }
                                    .getOrElse { "(gagal baca: ${it.message ?: "null"})" }
                                withContext(Dispatchers.Main) {
                                    selectedName = log.displayName
                                    selectedContent = text
                                }
                            }
                        }
                    )
                }
            }
        }
    }
    // Batch 1.4.102 (perintah user): halaman penuh; bagian (tautan, aksi, penjelasan, daftar log per kelompok) tersusun
    // VERTIKAL dalam `LazyColumn` terisolasi, bukan halaman geser horizontal.
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = LagSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(LagSpacing.lg)
    ) {
        itemsIndexed(
            items = pages,
            key = { index, _ -> index },
            contentType = { index, _ -> minOf(index, DIAG_FIXED_PAGES) }
        ) { _, page ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LagSpacing.md)) { page() }
        }
    }

    val currentLogContent = selectedContent
    if (currentLogContent != null) {
        AlertDialog(
            onDismissRequest = { selectedContent = null; selectedName = null },
            confirmButton = {
                TextButton(onClick = {
                    clipboard?.setPrimaryClip(ClipData.newPlainText("LagFix log", currentLogContent))
                    onFeedback("Isi log disalin ke clipboard.")
                }) { Text("Salin") }
            },
            dismissButton = {
                TextButton(onClick = { selectedContent = null; selectedName = null }) { Text("Tutup") }
            },
            title = { Text(selectedName ?: "Log") },
            text = {
                Text(
                    currentLogContent,
                    modifier = Modifier
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        )
    }
}

// Batch 1.4.102: daftar log dipecah per kelompok DIAG_LOG_CHUNK baris (satu item `LazyColumn` per kelompok);
// DIAG_FIXED_PAGES = tautan, aksi, penjelasan (tiga bagian tetap di depan).
private const val DIAG_LOG_CHUNK = 8
private const val DIAG_FIXED_PAGES = 3

// Halaman 2 sheet Info & diagnostik: aksi (muat ulang, tes tulis, ambil paket) + paket terakhir + pesan galat/kosong.
@Composable
private fun DiagActionsPage(
    ctx: Context,
    loading: Boolean,
    testing: Boolean,
    lastPackage: SnapshotSummary?,
    loadError: String?,
    noLogs: Boolean,
    onReload: () -> Unit,
    onTestWrite: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val progress by SnapshotRunner.progress.collectAsState()
    val clipboard = remember { ctx.getSystemService(ClipboardManager::class.java) }
    Row(horizontalArrangement = Arrangement.spacedBy(LagSpacing.lg)) {
        TextButton(onClick = onReload, contentPadding = FlushPadding, shape = FlushShape) {
            Text(if (loading) "Memuat…" else "Muat ulang")
        }
        TextButton(onClick = onTestWrite, contentPadding = FlushPadding, shape = FlushShape) {
            Text(if (testing) "Menguji…" else "Tes tulis log")
        }
    }
    TextButton(
        onClick = {
            if (SnapshotRunner.start(ctx)) {
                onFeedback("Mengambil paket log, biasanya 1-2 menit. Hasil dan tombolnya muncul di sini.")
            } else {
                onFeedback("Pengambilan paket log masih berjalan; lihat tahapnya di bawah tombol.")
            }
        },
        modifier = Modifier.fillMaxWidth(),
        contentPadding = FlushPadding,
        shape = FlushShape
    ) { Text(if (progress != null) "Mengambil…" else "Ambil paket log lengkap", Modifier.weight(1f)) }
    progress?.let { p ->
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        Text(snapshotProgressText(p.stage, p.startedAtMs), style = MaterialTheme.typography.bodySmall)
    }
    // Batch 1.4.7 (perintah user: logcat easy to use & actionable): sesudah paket jadi, temuan otomatis terlihat
    // langsung di layar dan paket bisa dibagikan/ditempel tanpa membuka file manager.
    lastPackage?.takeIf { it.rawName != null }?.let { pkg ->
        // Batch 1.4.10: paket kini bertahan antar sesi, jadi nama berkasnya ditampilkan (tahu mana yg dibagikan).
        Text(
            "Paket terakhir: ${pkg.rawName.orEmpty()}", // orEmpty: detekt NullableToStringCall (run 73)
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (pkg.verdict.isNotEmpty()) {
            val bad = pkg.verdict.contains("KRITIS")
            Text(
                pkg.verdict,
                style = MaterialTheme.typography.bodySmall,
                color = if (bad) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(LagSpacing.lg)) {
            pkg.shareUri?.let { uri ->
                TextButton(
                    contentPadding = FlushPadding,
                    shape = FlushShape,
                    onClick = {
                        runCatching {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_STREAM, uri.toUri())
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            // Batch 1.4.77 (audit #5): paket memuat log seluruh perangkat tanpa penyamaran; judul menu
                            // bagikan mengingatkan tanpa tambahan ketukan.
                            val chooser = Intent.createChooser(send, "Kirim paket log (berisi log seluruh perangkat)")
                            // Batch 1.4.10: `startExternal` (bukan `startActivity`): app sendiri membuka Activity
                            // lain, jadi `LeaveGuard` tak menghapus task (1.4.7-1.4.9: dihapus = tombol hilang).
                            ctx.startExternal(chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }.onFailure { onFeedback("Gagal membuka menu bagikan: ${it.message ?: "error"}") }
                    }
                ) { Text("Bagikan paket") }
            }
            if (pkg.diagnosis.isNotEmpty()) {
                TextButton(
                    contentPadding = FlushPadding,
                    shape = FlushShape,
                    onClick = {
                        clipboard?.setPrimaryClip(ClipData.newPlainText("LagFix diagnosis", pkg.diagnosis))
                        onFeedback("Temuan disalin ke clipboard.")
                    }
                ) { Text("Salin temuan") }
            }
        }
    }
    when {
        loadError != null -> Text(
            "Error: $loadError",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
        )
        noLogs -> Text(
            "Belum ada file log ditemukan (baik di Documents/LagFix, Download/LagFix lama, " +
                "maupun cadangan internal app).",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

// Halaman 3: penjelasan tombol. v172: dulu lipatan di bawah deretan tombol; Batch 1.4.36: halaman sendiri
// (selalu terbuka) agar tak mendorong isi halaman aksi keluar sheet. Kalimat tak diubah.
@Composable
private fun DiagExplainPage() {
    Text("Penjelasan tombol", style = MaterialTheme.typography.titleSmall)
    Text(
        "Baca langsung dari dalam aplikasi — tidak bergantung file manager/folder Documents " +
            "yang mungkin tidak menampilkan file baru di sebagian HP.",
        style = MaterialTheme.typography.bodySmall
    )
    Text(
        "\"Tes tulis log\" langsung menulis 1 file percobaan — tanpa perlu toggle apa pun — " +
            "untuk memastikan penulisan file bisa berhasil di HP ini.",
        style = MaterialTheme.typography.bodySmall
    )
    Text(
        "Menyimpan SATU berkas teks mentah (tanpa zip) di Documents/LagFix, tidak tampil di daftar ini: " +
            "LagFix_paket_….txt. Isinya berurutan: diagnosis (temuan otomatis + aksi + bukti; BACA DULU), " +
            "meta dump, ringkasan status sistem — notifikasi, " +
            "servis, jadwal, baterai — dan alasan proses mati, jurnal diagnostik (frame metrics, " +
            "penangkap proses, dll.; jurnal juga bisa dibaca di daftar ini), lalu dump logcat tanpa " +
            "filter di bagian paling akhir (setelah baris \"=== logcat ===\"; hanya bagian TERBARU yang " +
            "muat ~24 MB). Kirim berkas itu. Setelah dump, buffer logcat diperbesar sementara (kembali " +
            "normal saat reboot) agar pengambilan berikutnya mencakup lebih lama — jadi tekan sekali " +
            "SEBELUM menguji, lalu sekali lagi sesudahnya. Bagian logcat butuh Shizuku siap.",
        style = MaterialTheme.typography.bodySmall
    )
}

// Halaman 4+: daftar log (v98: dulu diringkas 5 baris + "Tampilkan semua"; kini dipecah per halaman).
@Composable
private fun DiagLogPage(showHeading: Boolean, logs: List<CrashLogger.LogFile>, onOpen: (CrashLogger.LogFile) -> Unit) {
    if (showHeading) Text("Daftar log", style = MaterialTheme.typography.titleSmall)
    logs.forEach { log ->
        TextButton(
            onClick = { onOpen(log) },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = FlushPadding,
            shape = FlushShape
        ) {
            // Batch 1.3.0 (laporan user: nama log terbungkus 2 baris): nama ringkas (`logLabel`, tanpa awalan
            // "LagFix_" dan ekstensi) dan sumber, masing-masing SATU baris.
            Column(Modifier.weight(1f)) {
                FitText(logLabel(log.displayName), style = MaterialTheme.typography.bodySmall)
                FitText(
                    log.source,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// v176: teks baris tautan/aksi dulu menjorok 12dp dari judul kartu & garis sekat (padding bawaan TextButton). Kini
// rata dgn judul dan garis; area sentuh tetap selebar baris.
private val FlushPadding = PaddingValues(vertical = 8.dp)

// Batch 1.3.0 (laporan user: huruf pertama baris terpotong, "_agFix"/")ocuments"): bentuk bawaan TextButton = pil, dan
// Surface-nya MEMOTONG isi ke bentuk itu; dgn padding horizontal 0 (FlushPadding) huruf pertama baris tinggi (nama
// log 2-3 baris) tersapu lengkung pil. Baris rata-kiri memakai bentuk persegi.
private val FlushShape = RectangleShape
private const val PRESETS_PER_ROW = 3

@Composable
internal fun LinkRow(label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = FlushPadding,
        shape = FlushShape
    ) {
        FitText(label, Modifier.weight(1f))
        Text("↗", Modifier.decorative())
    }
}

internal fun openUrl(ctx: Context, url: String) {
    runCatching { ctx.startExternal(Intent(Intent.ACTION_VIEW, url.toUri())) }
}

// v9 (E2): beda dari LinkRow ("↗" = buka browser) — "›" krn ini buka dialog in-app, bukan tautan.
@Composable
private fun AboutRow(label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = FlushPadding,
        shape = FlushShape
    ) {
        FitText(label, Modifier.weight(1f))
        Text("›", Modifier.decorative())
    }
}

// v9 (E2): konsolidasi info app (sebelumnya cuma tersebar: label versi di footer + card Tautan
// terpisah) jadi satu dialog ringkas. Tidak menghapus/mengubah Tautan/footer yang sudah ada.
@Composable
private fun AboutDialog(
    versionName: String?,
    packageName: String,
    onOpenSource: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } },
        title = { Text("Tentang LagFix") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(ABOUT_SUMMARY)
                Text("Versi: " + (versionName?.takeIf { it.isNotBlank() } ?: "tidak diketahui"))
                Text("Paket: $packageName")
                TextButton(onClick = onOpenSource, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    FitText("Source & developer", Modifier.weight(1f))
                    Text("↗", Modifier.decorative())
                }
            }
        }
    )
}

// v8 (E1): indikator visual OK/FAIL di Riwayat. Parse-only di sisi UI — baris log ditulis oleh
// Prefs.record() (dites PrefsTest.kt). v38: baris BARU punya token opsional "[Manual]"/"[Otomatis]"
// di antara status & durasi; regex dibuat backward-compatible supaya baris LAMA (tanpa token, sudah
// tersimpan di HP user) tetap terbaca — group 3 kosong kalau token tak ada. Baris yang tak cocok
// pola sama sekali tetap tampil polos (fallback aman).
private val logLineRegex = Regex("""^(\d{2}/\d{2} \d{2}:\d{2}) (OK|FAIL)(?: \[([^\]]+)\])? (.*)$""")
private val durationRegex = Regex("""^(\d+)ms""")
private val lateRegex = Regex("""\stelat=(\d+)m$""") // v120: token akhir dari Prefs.record
private const val LOG_TAIL_GROUP = 4 // v121 (detekt MagicNumber): group regex ke-4 `(.*)` = sisa baris

// v77: `stamp` = jam 12 jam (AM/PM) utk TAMPIL (konversi dari format simpan 24 jam di TimeFormat.kt).
// v120: `late` = menit terlambat (0 = tepat waktu / baris lama tanpa token); token dibuang dari `rest`.
internal data class ParsedLog(
    val stamp: String,
    val ok: Boolean,
    val trigger: String,
    val rest: String,
    val late: Long = 0L
) {
    val skipped: Boolean get() = !ok && rest.contains("dilewati")
}

internal fun parseLogLine(line: String): ParsedLog? {
    val g = logLineRegex.find(line)?.groupValues ?: return null
    val late = lateRegex.find(g[LOG_TAIL_GROUP])
    return ParsedLog(
        stamp = formatStamp12h(g[1]),
        ok = g[2] == "OK",
        trigger = g[3],
        rest = if (late == null) g[4] else g[4].substring(0, late.range.first),
        late = late?.groupValues?.get(1)?.toLongOrNull() ?: 0L
    )
}

// v38: label ramah utk user awam. Trigger tak dikenal / baris lama tanpa token -> null (tidak ditebak).
private fun triggerLabel(trigger: String): String? = when (trigger) {
    TriggerSource.MANUAL -> TRIGGER_MANUAL_LABEL
    TriggerSource.AUTO -> TRIGGER_AUTO_LABEL
    else -> null
}

@Composable
private fun LogLine(line: String) {
    val parsed = parseLogLine(line)
    if (parsed == null) {
        Text(line, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
        return
    }
    val statusColors = LocalStatusColors.current
    val tint = when {
        parsed.ok -> statusColors.success
        parsed.skipped -> statusColors.warning
        else -> MaterialTheme.colorScheme.error
    }
    // v80 (M6): baris "dilewati" (amber) sebelumnya berlabel FAIL padahal legenda Statistik
    // membedakan Dilewati vs Gagal.
    // Batch 1.4.14 (UI lebih ramah awam): OK/SKIP/FAIL jadi kata biasa; baris utama = kalimat pendek berwarna status
    // ("Berhasil · Otomatis · 02/10 07:05 PM"); detail teknis (durasi, exit code, pesan) = baris kedua monospace yang
    // lebih redup. Isi `rest` TIDAK diubah, hanya dipindah.
    val status = when {
        parsed.ok -> "Berhasil"
        parsed.skipped -> "Dilewati"
        else -> "Gagal"
    }
    // v38: tampilkan pemicu run (Manual/Otomatis) kalau ada; baris lama tanpa token -> tanpa tag.
    val triggerTag = if (parsed.trigger.isNotEmpty()) " \u00B7 ${parsed.trigger}" else ""
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("●", modifier = Modifier.decorative(), color = tint, style = MaterialTheme.typography.bodySmall)
        Column {
            Text(
                "$status$triggerTag \u00B7 ${parsed.stamp}",
                style = MaterialTheme.typography.bodySmall,
                color = tint
            )
            Text(
                historyDetail(parsed.rest), // Batch 1.4.19: durasi terbaca; exit=0 + bundel kosong dibuang (teknis)
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // v120 (permintaan user): penanda terlambat (mis. ditunda Doze); amber = warna peringatan Riwayat.
            if (parsed.late > 0L) {
                Text(
                    "Terlambat ${formatInterval(parsed.late)} dari jadwal",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = statusColors.warning
                )
            }
        }
    }
}

// v37 (fitur user-facing, permintaan user "grafik statistik ... bikin project hidup, gak teknis
// banget") + v38 (feedback user: batang grafik "kurang informatif utk user awam"): kartu "Statistik"
// di tab Utama. PARSE-ONLY di sisi UI (reuse parseLogLine/LocalStatusColors), 0 data baru.
// Kalau riwayat kosong, kartu tidak ditampilkan.
private data class RunStat(
    val stamp: String, val ok: Boolean, val skipped: Boolean, val durationMs: Long, val trigger: String
)

private fun parseRunStats(log: List<String>): List<RunStat> =
    log.mapNotNull { line ->
        val p = parseLogLine(line) ?: return@mapNotNull null
        val ms = durationRegex.find(p.rest)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        RunStat(p.stamp, p.ok, p.skipped, ms, p.trigger)
    }

private const val DURATION_MS_PER_TENTH = 100L
private const val DURATION_HALF_TENTH_MS = 50L
private const val DURATION_TENTHS_PER_SECOND = 10L

// v38: "820ms" tak bermakna bagi user awam -> tampilkan dalam detik (1 desimal, koma gaya
// Indonesia). Di bawah 0,1 detik ditulis "< 0,1 detik" supaya tak jadi "0,0 detik" yg membingungkan.
private fun formatDuration(ms: Long): String {
    if (ms < DURATION_MS_PER_TENTH) return "< 0,1 detik"
    val tenths = (ms + DURATION_HALF_TENTH_MS) / DURATION_MS_PER_TENTH
    return "${tenths / DURATION_TENTHS_PER_SECOND},${tenths % DURATION_TENTHS_PER_SECOND} detik"
}

// Batch 1.4.17: bukan kartu sendiri lagi (dulu `StatsCard`, kartu ketiga di tab Utama); kini isi lipatan "Statistik dan
// grafik" di dalam kartu Riwayat (`HistoryCard`), jadi memancarkan isinya langsung ke kolom pemanggil. Isi tak berubah.
@Composable
private fun StatsSection(log: List<String>) {
    val stats = remember(log) { parseRunStats(log) }
    if (stats.isEmpty()) return

    val okCount = stats.count { it.ok }
    val skippedCount = stats.count { it.skipped }
    val failCount = stats.size - okCount - skippedCount
    val okDurations = stats.filter { it.ok }.map { it.durationMs }
    val avgOkMs = if (okDurations.isEmpty()) 0L else okDurations.average().toLong()
    // v45 (permintaan user: statistik "kurang jelas" apakah run Otomatis ikut terhitung): rincian
    // dari data yang SUDAH ada di setiap RunStat, 0 sumber data baru. Baris lama pra-v38 tanpa
    // token trigger -> tidak diklaim (dikeluarkan dari rincian, biar tak salah label "0 otomatis").
    val withTrigger = stats.filter { it.trigger.isNotEmpty() }
    val autoCount = withTrigger.count { it.trigger == TriggerSource.AUTO }
    val manualCount = withTrigger.count { it.trigger == TriggerSource.MANUAL }
    val hasManual = withTrigger.any { it.trigger == TriggerSource.MANUAL }

    // v173: ringkasan hasil = baris utama kartu (titleSmall; dulu bodySmall, sama kecil dgn catatan lain).
    Text(
        "Dari ${stats.size} proses terakhir: $okCount berhasil · $skippedCount dilewati · $failCount gagal" +
            if (withTrigger.isNotEmpty()) " ($autoCount otomatis · $manualCount manual)" else "",
        style = MaterialTheme.typography.titleSmall
    )
    if (okDurations.isNotEmpty()) {
        Text(
            "Rata-rata ${formatDuration(avgOkMs)} · tercepat ${formatDuration(okDurations.minOrNull() ?: 0L)}" +
                " · terlama ${formatDuration(okDurations.maxOrNull() ?: 0L)}",
            style = MaterialTheme.typography.bodySmall
        )
    }
    Text(
        "Lama tiap proses — makin tinggi batang, makin lama.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    // Kiri = riwayat terlama, kanan = terbaru (alur waktu wajar); ui.log sendiri urutannya
    // terbaru-dulu (dipakai apa adanya oleh LogLine), jadi dibalik cuma utk grafik.
    RunHistoryChart(stats.reversed(), avgOkMs)
    StatsLegend(okCount > 0, skippedCount > 0, failCount > 0, avgOkMs > 0L, hasManual)
}

@Composable
private fun RunHistoryChart(stats: List<RunStat>, avgOkMs: Long) {
    val rawMax = stats.maxOfOrNull { it.durationMs } ?: 0L
    val maxDuration = rawMax.coerceAtLeast(1L)
    // Warna di-resolve di scope Composable (bukan di dalam DrawScope).
    val errorColor = MaterialTheme.colorScheme.error
    val successColor = LocalStatusColors.current.success
    val warningColor = LocalStatusColors.current.warning
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant
    val avgLineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
    val haloColor = MaterialTheme.colorScheme.surface // v80 (M6): halo gelap di bawah garis rata-rata
    val hasManualMarker = stats.any { it.trigger == TriggerSource.MANUAL }
    // v82 (M9): Canvas tak punya semantik -> TalkBack dulu membaca sumbu terpotong-potong / diam.
    // Satu ringkasan menggantikan semuanya.
    val chartDescription = buildString {
        append("Grafik lama tiap proses: ${stats.size} proses, ")
        append(if (stats.size > 1) "dari ${stats.first().stamp} sampai ${stats.last().stamp}" else stats.first().stamp)
        append(". Terlama ${formatDuration(rawMax)}")
        if (avgOkMs > 0L) append(", rata-rata proses berhasil ${formatDuration(avgOkMs)}")
        append(".")
    }
    Column(
        Modifier.clearAndSetSemantics { contentDescription = chartDescription },
        verticalArrangement = Arrangement.spacedBy(LagSpacing.xs)
    ) {
        Row(
            Modifier.fillMaxWidth().height(LagChart.HEIGHT),
            horizontalArrangement = Arrangement.spacedBy(LagSpacing.sm)
        ) {
            // Sumbu vertikal: nilai tertinggi di atas, 0 di bawah — biar tinggi batang ada acuan angka.
            Column(
                Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    if (rawMax > 0L) formatDuration(rawMax) else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = axisColor
                )
                Text("0", style = MaterialTheme.typography.labelSmall, color = axisColor)
            }
            Canvas(Modifier.weight(1f).fillMaxHeight()) {
                // v80 (M6): semua ukuran dari token LagChart (dp -> px), bukan px literal; alpha garis dasar 0.4->0.6
                // (kontras 2.8 -> 4.7, lihat Design.kt); garis rata-rata diberi halo gelap agar tetap
                // terlihat di atas batang.
                val barGapPx = LagChart.BAR_GAP.toPx()
                val n = stats.size.coerceAtLeast(1)
                val barWidth = ((size.width - barGapPx * (n - 1)) / n).coerceAtLeast(1f)
                val baselinePx = LagChart.BASELINE_STROKE.toPx()
                val minBarPx = LagChart.MIN_BAR_HEIGHT.toPx()
                val radiusPx = minOf(LagChart.BAR_RADIUS.toPx(), barWidth / 2f)
                val markerRadiusPx = LagChart.MARKER_RADIUS.toPx()
                drawLine(
                    color = axisColor.copy(alpha = LagChart.BASELINE_ALPHA),
                    start = Offset(0f, size.height - baselinePx / 2f),
                    end = Offset(size.width, size.height - baselinePx / 2f),
                    strokeWidth = baselinePx
                )
                stats.forEachIndexed { i, s ->
                    val tint = when {
                        s.ok -> successColor
                        s.skipped -> warningColor
                        else -> errorColor
                    }
                    // Tinggi minimum kecil biar durasi 0 (dilewati) tetap kelihatan sbg bar tipis,
                    // bukan hilang total — murni visual, 0 pengaruh ke data asli.
                    val ratio = (s.durationMs.toFloat() / maxDuration).coerceIn(0f, 1f)
                    val barHeight = (size.height * ratio).coerceAtLeast(minBarPx)
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(i * (barWidth + barGapPx), size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(radiusPx)
                    )
                    if (hasManualMarker && s.trigger == TriggerSource.MANUAL) {
                        drawCircle(
                            color = axisColor,
                            radius = markerRadiusPx,
                            center = Offset(
                                i * (barWidth + barGapPx) + barWidth / 2f,
                                (size.height - barHeight - LagChart.MARKER_OFFSET.toPx()).coerceAtLeast(markerRadiusPx)
                            )
                        )
                    }
                }
                // Garis putus-putus = rata-rata proses yang berhasil: acuan cepat "di atas/di bawah biasanya".
                if (avgOkMs > 0L) {
                    val y = size.height - (size.height * (avgOkMs.toFloat() / maxDuration)).coerceIn(0f, size.height)
                    val dash = PathEffect.dashPathEffect(
                        floatArrayOf(LagChart.AVG_DASH.toPx(), LagChart.AVG_DASH_GAP.toPx()), 0f
                    )
                    drawLine(
                        color = haloColor.copy(alpha = LagChart.AVG_HALO_ALPHA),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = LagChart.AVG_HALO_STROKE.toPx(),
                        pathEffect = dash
                    )
                    drawLine(
                        color = avgLineColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = LagChart.AVG_STROKE.toPx(),
                        pathEffect = dash
                    )
                }
            }
        }
        // Sumbu waktu: tanggal-jam proses tertua (kiri) & terbaru (kanan).
        if (stats.size > 1) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stats.first().stamp, style = MaterialTheme.typography.labelSmall, color = axisColor)
                Text(stats.last().stamp, style = MaterialTheme.typography.labelSmall, color = axisColor)
            }
        } else {
            Text(stats.first().stamp, style = MaterialTheme.typography.labelSmall, color = axisColor)
        }
    }
}

// v38: legenda warna — satu Text ber-AnnotatedString (bukan Row berlapis) supaya otomatis turun
// baris & tidak terpotong di layar sempit/font besar. Hanya kategori yang MEMANG ada yang ditampilkan.
@Composable
private fun StatsLegend(
    hasOk: Boolean,
    hasSkipped: Boolean,
    hasFail: Boolean,
    hasAvg: Boolean,
    hasManual: Boolean = false
) {
    val errorColor = MaterialTheme.colorScheme.error
    val statusColors = LocalStatusColors.current
    val items = mutableListOf<Pair<Color, String>>()
    if (hasOk) items.add(statusColors.success to "Berhasil")
    if (hasSkipped) items.add(statusColors.warning to "Dilewati")
    if (hasFail) items.add(errorColor to "Gagal")
    // v174: spasi DI DALAM satu butir legenda = NBSP, jadi baris hanya putus ANTAR butir. Dulu "•" jatuh di ujung
    // baris dan "titik = dipicu manual" di baris berikutnya (penanda terpisah dari keterangannya).
    val gap = "\u00A0"
    val text = buildAnnotatedString {
        items.forEachIndexed { i, (color, label) ->
            if (i > 0) append("   ")
            withStyle(SpanStyle(color = color)) { append("●") }
            append("$gap$label")
        }
        if (hasAvg) {
            if (items.isNotEmpty()) append("   ")
            append("-$gap-$gap-${gap}Rata-rata")
        }
        if (hasManual) {
            if (items.isNotEmpty() || hasAvg) append("   ")
            append("•${gap}titik${gap}=${gap}dipicu${gap}manual")
        }
    }
    Text(text, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, description: String? = null, onChange: (Boolean) -> Unit) {
    // v82 (M9): seluruh baris = SATU target Switch (`toggleable`): TalkBack membaca label + status "aktif/nonaktif"
    // (sebelumnya Switch terbaca tanpa label), target sentuh >= 48dp (dulu hanya Switch ~32dp).
    // Callback `onChange` sama. v171: `description` (opsional) = keterangan 1-2 baris tepat di bawah label (pola daftar
    // pengaturan: judul + keterangan + sakelar), ikut terbaca TalkBack karena satu target.
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LagSpacing.md)
    ) {
        Column(Modifier.weight(1f)) {
            FitText(label)
            if (description != null) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        LagSwitch(checked = checked)
    }
}

// v82 (M9): judul kartu = heading (TalkBack bisa lompat antar judul).
// v171: `subtitle` (opsional) = 1 baris keterangan fungsi kartu tepat di bawah judul -> tiap kartu terbaca
// "apa ini" sebelum isinya (hierarki 3 tingkat: judul, keterangan, isi).
@Composable
internal fun CardTitle(text: String, subtitle: String? = null) {
    Column {
        FitText(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// v82 (M9): baris lipat (Pengaturan) — glif ▾/▴ dekoratif (dulu dibaca "segitiga hitam"),
// status dibaca "Terbuka/Tertutup".
@Composable
private fun FoldHeader(label: String, expanded: Boolean, onToggle: () -> Unit) {
    TextButton(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth().semantics { stateDescription = if (expanded) "Terbuka" else "Tertutup" },
        colors = foldBarColors() // v177: pil = latar tombol itu sendiri (satu lapis), bukan background luar
    ) {
        FitText(label, Modifier.weight(1f))
        // Batch 1.4.20 (rekaman 1.4.19): glif ▴/▾ hanya ~6 dp (terbaca seperti titik); pakai chevron gambar yang sama
        // dgn baris seksi (SectionChevron), warna = isi pil (aksen).
        SectionChevron(expanded, LocalContentColor.current)
    }
}

// v82 (M9): glif hias (↗ › ✓ ● ▾) disembunyikan dari TalkBack; maknanya sudah ada di teks sebelahnya.
private fun Modifier.decorative(): Modifier = clearAndSetSemantics { }

private fun openShizuku(ctx: Context, state: ShizukuState) {
    val intent = if (state == ShizukuState.NOT_INSTALLED) {
        Intent(Intent.ACTION_VIEW, "https://shizuku.rikka.app/download/".toUri())
    } else {
        ctx.packageManager.getLaunchIntentForPackage(FstrimExecutor.SHIZUKU_PKG)
    }
    runCatching { intent?.let { ctx.startExternal(it) } }
}

private fun formatTime(ms: Long): String =
    SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US).format(Date(ms)) // v77: 12 jam (AM/PM)

// v111 (kandidat (ii), perintah user): peringatan bila `ActivityManager.isBackgroundRestricted` = true. Status ini
// DIBACA ulang tiap `vm.refresh()` (onResume), jadi hilang sendiri setelah user mengubahnya di Info Aplikasi.
// Teks sengaja tak menjanjikan hasil: pembatasan ini baru TERBUKTI ada di log, bukan satu-satunya
// penyebab notifikasi hilang.
@Composable
private fun BackgroundRestrictedNotice(ctx: Context) {
    Text(
        "Android melaporkan LagFix dibatasi di latar belakang (pembacaan sistem ini terpisah dari status baterai " +
            "di atas, dan di sebagian HP bisa berbeda dari tampilan Info Aplikasi). Notifikasi penjaga bisa gagal " +
            "tampil atau hilang. Cek lewat Info Aplikasi > Baterai.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error
    )
    TextButton(
        onClick = {
            runCatching {
                val appUri = Uri.fromParts("package", ctx.packageName, null)
                ctx.startExternal(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appUri))
            }
        },
        modifier = Modifier.fillMaxWidth(),
        contentPadding = FlushPadding,
        shape = FlushShape
    ) {
        FitText("Buka Info Aplikasi LagFix", Modifier.weight(1f))
        Text("↗", Modifier.decorative())
    }
}
