package com.lagfix.fstrim

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

// Batch 1.3.7: kerangka tab (navigasi bawah 3 tab + tepi gulir). Berkas UI (terdaftar `UI_FILES`, ArchitectureTest).
// Laporan user (rekaman layar Desert Titanium): isi yang digulir terpotong KERAS di tepi bawah bilah judul dan tepi
// atas bilah navigasi (baris teks terbelah di tengah). Bilah judul transparan & bilah navigasi translusen, jadi tepi
// potong itu terlihat sbg garis tajam di udara. Perbaikan: isi memudar ke transparan di dua tepi itu, HANYA selama
// ada isi tersembunyi di sisi tsb (di puncak gulir tak ada pudar atas; di dasar tak ada pudar bawah).

/**
 * Jumlah tab: 0 = Utama, 1 = Pengaturan, 2 = Pembaruan, 3 = Izin (Batch 1.4.41). Indeks TETAP: tersimpan sbg halaman
 * pager (`rememberSaveable`) dan di `Prefs.lastTab` (Batch 1.4.13); mengubah urutan = membuka tab yang salah bagi user
 * lama, jadi tab baru SELALU ditambahkan di belakang.
 */
internal const val TAB_COUNT = 4

/** Indeks tab Pembaruan. */
internal const val TAB_UPDATE = 2

/** Indeks tab Izin (dashboard pemantauan perizinan, Batch 1.4.41). */
internal const val TAB_PERMISSION = 3

// Batch 1.4.1 (SpotBugs `MS_EXPOSE_REP`: `internal val TAB_TITLES` di MainActivity.kt = getter statis publik yang
// mengembalikan `List` yang bisa diubah): daftar judul kini PRIVAT (tanpa getter) dan hanya dibaca lewat `tabTitle`.
// Judul bilah atas per tab; ukuran = `TAB_COUNT` (dijaga `TabChromeTest`).
private val TAB_TITLE_LIST = listOf("LagFix (fstrim)", "Pengaturan", "Pembaruan", "Pemantau izin")

/** Judul bilah atas tab [index] (0 Utama, 1 Pengaturan, [TAB_UPDATE] Pembaruan); indeks di luar rentang = galat. */
internal fun tabTitle(index: Int): String = TAB_TITLE_LIST[index]

/**
 * Batch 1.4.13: tab yang dipulihkan dari indeks tersimpan [raw] (`Prefs.lastTab`). [raw] di 0 until [count] dipakai
 * apa adanya; selain itu (data rusak, jumlah tab pernah berubah) = tab Utama (0), supaya pager tak pernah dibuka di
 * halaman yang tak ada. Murni.
 */
internal fun restoredTab(raw: Int, count: Int = TAB_COUNT): Int = if (raw in 0 until count) raw else 0

/** Lebar maksimum pudar tepi gulir. */
internal val EDGE_FADE = 28.dp

// Batch 1.3.8 (laporan user: "navigation bar terlalu fat, tidak slim kebawah. begitupun dengan header sama aja!!"):
// rekaman layar 720x1624 (1 dp = 2 px) menunjukkan bilah navigasi 80 dp (NavigationBar standar M3, belum termasuk
// inset gestur) dan bilah judul 64 dp (TopAppBar standar M3). `NavigationBar` M3 tak punya parameter tinggi (tinggi
// 80 dp = spesifikasi M3), jadi bilah bawah = `LagNavBar` sendiri; bilah judul cukup `expandedHeight` (parameter
// resmi TopAppBar).
// Batch 1.3.9 (user, rekaman 1.3.8: "masih bisa dibikin lebih slim lagi"): rekaman 1.3.8 = bilah bawah 72 dp
// (56 dp + inset gestur 16 dp), pil 28 dp. Kini isi bilah bawah 48 dp (= batas area sentuh), bilah judul 40 dp.

/** Tinggi isi bilah navigasi bawah (di luar inset gestur). Standar M3 = 80 dp; 1.3.8 = 56 dp. */
internal val NAV_BAR_HEIGHT = 48.dp

/** Tinggi bilah judul (di luar inset status bar). Standar M3 = 64 dp; 1.3.8 = 48 dp. */
internal val TOP_BAR_HEIGHT = 40.dp

// Batch 1.4.0 (user, video contoh 364673.mp4 720x194 + "navbar dikasih efek depth Neumorphism"): bilah bawah = KAPSUL
// MELAYANG (margin kiri/kanan, bukan lagi pita selebar layar). Pengamatan video: kapsul ~315x65 dp di layar 360 dp, isi
// gelap dgn garis tepi tipis; indikator tab terpilih = kapsul terang yg MENGELILINGI ikon + label, MELUNCUR mengikuti
// jari/ketukan dan MELAR di antara dua tab; ikon + label terpilih berwarna aksen (warna beralih mengikuti tumpang
// tindih indikator); seluruh kapsul sedikit MEMBESAR saat disentuh; geser jari di atas kapsul memindahkan indikator.
// Tinggi kapsul TETAP [NAV_BAR_HEIGHT] (aturan user: jangan menebalkan lagi).

/** Margin kiri/kanan kapsul bilah bawah (contoh video: ~12 dp). */
private val NAV_SIDE_MARGIN = 12.dp

/** Jarak atas kapsul = ruang bayangan relief; tinggi kapsul sendiri tetap [NAV_BAR_HEIGHT]. */
private val NAV_FLOAT_GAP = 4.dp

/** Garis tepi tipis kapsul tema Glass (contoh video: 1 px). */
private val NAV_HAIRLINE = 0.5.dp

/** Jarak indikator ke tepi kapsul. */
internal val NAV_INDICATOR_INSET = 4.dp

/** Tinggi indikator: mengelilingi ikon + label, = tinggi kapsul - 2 x [NAV_INDICATOR_INSET] (1.3.9: pil 24 dp). */
internal val NAV_INDICATOR_HEIGHT = NAV_BAR_HEIGHT - NAV_INDICATOR_INSET * 2

/** Skala kapsul saat disentuh (contoh video: ~4%); animasi [NAV_PRESS_MS] (<= 300 ms, tween). */
internal const val NAV_PRESS_SCALE = 1.04f
internal const val NAV_PRESS_MS = 90

/** Pelar sumbu-X indikator di antara dua tab: 1 + [NAV_STRETCH] di tengah, 1 tepat di tab. */
internal const val NAV_STRETCH = 0.35f

/** Ikon item bilah navigasi (1.3.8 = 24 dp bawaan ikon). */
internal val NAV_ICON_SIZE = 20.dp

/** Batas tinggi baris label `labelSmall` (sp = dp pada skala font 1,0): ikon + label HARUS muat di indikator. */
internal const val NAV_LABEL_LINE_DP = 16f

/** Tinggi pudar tepi ATAS (px): 0 di puncak gulir, naik sejajar gulir sampai [fadePx]. Murni (diuji unit). */
internal fun edgeFadeTopPx(scrollValue: Int, fadePx: Float): Float =
    scrollValue.coerceAtLeast(0).toFloat().coerceAtMost(fadePx)

/**
 * Tinggi pudar tepi BAWAH (px): sisa gulir ke dasar, dibatasi [fadePx]. 0 di dasar atau bila isi muat (maks 0).
 * `ScrollState.maxValue` = `Int.MAX_VALUE` sebelum diukur -> dianggap 0 (tak ada pudar). Murni (diuji unit).
 */
internal fun edgeFadeBottomPx(scrollValue: Int, scrollMax: Int, fadePx: Float): Float =
    if (scrollMax == Int.MAX_VALUE) {
        0f
    } else {
        (scrollMax - scrollValue).coerceAtLeast(0).toFloat().coerceAtMost(fadePx)
    }

/**
 * Pudarkan tepi atas/bawah area gulir ke transparan (menyamarkan potongan di bawah bilah judul & di atas bilah
 * navigasi). Dipasang SEBELUM `verticalScroll` pada kolom yg sama dan memakai [scroll] yg sama. Lapisan luar
 * `Offscreen` WAJIB: mode `DstIn` menghapus piksel di bawahnya, jadi tanpa lapisan sendiri latar jendela ikut
 * terhapus. Nilai gulir dibaca di fase gambar (tanpa rekomposisi). Biaya: satu lapisan layar-penuh per halaman (saat
 * geseran 2 halaman tampil) + dua gradien sempit; belum diukur di perangkat (lihat `FrameJank`).
 */
internal fun Modifier.lagEdgeFade(scroll: ScrollState, fade: Dp = EDGE_FADE): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val limit = fade.toPx().coerceAtMost(size.height / 2f)
        val top = edgeFadeTopPx(scroll.value, limit)
        val bottom = edgeFadeBottomPx(scroll.value, scroll.maxValue, limit)
        if (top > 0f) {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = top),
                size = Size(size.width, top),
                blendMode = BlendMode.DstIn
            )
        }
        if (bottom > 0f) {
            val y = size.height - bottom
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = y, endY = size.height),
                topLeft = Offset(0f, y),
                size = Size(size.width, bottom),
                blendMode = BlendMode.DstIn
            )
        }
    }

/** Lama memudar KELUAR halaman lama / MASUK halaman tujuan (aturan animasi app: <= 300 ms, tween, bukan pegas). */
internal const val TAB_FADE_OUT_MS = 110
internal const val TAB_FADE_IN_MS = 170

/**
 * Pergantian tab LEWAT NAVBAR dgn FADE (Batch 1.4.43; user: "animasi tab yang dituju itu fade in-out, bukan macam slide
 * ppt"; 1.4.44: geser jari di ISI tab kembali ke animasi pager bawaan): halaman lama memudar keluar
 * ([TAB_FADE_OUT_MS]), pager LONCAT ke halaman tujuan (`scrollToPage`, tanpa geseran), satu frame ditunggu agar halaman
 * tujuan selesai diukur selagi masih transparan, lalu memudar masuk ([TAB_FADE_IN_MS]). [alpha] dibaca di fase gambar
 * ([LagTabPager]); [fading] = true sejak [select] sampai pudar-masuk selesai (geser jari dikunci selama itu).
 * Pilihan beruntun: yang lama dibatalkan, pudar berlanjut dari alpha saat itu (tak pernah tertinggal transparan:
 * pudar-masuk SELALU dijalankan); [gen] mencegah coroutine lama (yang dibatalkan) mematikan [fading] milik yang baru.
 */
@Stable
internal class TabFade(private val pager: PagerState) {
    val alpha = Animatable(1f)
    var fading by mutableStateOf(false)
        private set
    private var job: Job? = null
    private var gen = 0

    /** Mulai pergantian ke [tab] (batalkan yang sedang jalan). */
    fun select(tab: Int, scope: CoroutineScope) {
        val mine = ++gen
        fading = true
        job?.cancel()
        job = scope.launch {
            try {
                switchTo(tab)
            } finally {
                if (mine == gen) fading = false
            }
        }
    }

    private suspend fun switchTo(tab: Int) {
        if (tab != pager.currentPage) {
            alpha.animateTo(0f, tween(durationMillis = TAB_FADE_OUT_MS, easing = FastOutSlowInEasing))
            pager.scrollToPage(tab)
            withFrameNanos { }
        }
        alpha.animateTo(1f, tween(durationMillis = TAB_FADE_IN_MS, easing = FastOutSlowInEasing))
    }
}

/**
 * Isi tab: `HorizontalPager` (tab aktif = `state.currentPage`, state tersimpan saat rotasi). DUA cara pindah tab:
 * (1) geser jari di isi halaman = animasi pager BAWAAN (halaman mengikuti jari lalu menempel; [swipeEnabled] =
 * lambda yang dibaca di sini, Batch 1.4.46);
 * (2) lewat navbar = [TabFade] (fade keluar/masuk, pager meloncat). [alpha] = alpha seluruh halaman (dibaca di
 * lapisan gambar; di bawah 1 = lapisan sementara selama ~280 ms pergantian navbar). [beyondViewportPageCount] 1 =
 * halaman tetangga sudah dikomposisi sebelum jari menyentuh. Batch 1.4.35: tiap halaman = [FitPage] (MenuSheet.kt)
 * TANPA `verticalScroll`: isi selalu muat tinggi halaman, bila lebih tinggi diperkecil rata.
 */
@Composable
internal fun LagTabPager(
    state: PagerState,
    alpha: () -> Float,
    swipeEnabled: () -> Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (tab: Int) -> Unit
) {
    HorizontalPager(
        state = state,
        modifier = modifier.graphicsLayer { this.alpha = alpha() },
        beyondViewportPageCount = 1,
        userScrollEnabled = swipeEnabled()
    ) { tab ->
        FitPage(Modifier.fillMaxSize().padding(LagSpacing.lg)) { content(tab) }
    }
}

/** Kedekatan 0..1 item [index] pada posisi tab kontinu [position]: 1 tepat di tab itu, 0 sejauh >= 1 tab. Murni. */
internal fun tabOverlap(position: Float, index: Int): Float = (1f - abs(position - index)).coerceIn(0f, 1f)

/**
 * Pelar sumbu-X indikator pada posisi tab kontinu [position]: 1 tepat di tab, naik mulus sampai `1 + NAV_STRETCH` di
 * tengah dua tab (efek melar contoh video), lalu kembali 1. Murni (diuji unit).
 */
internal fun indicatorStretch(position: Float): Float {
    val fraction = position - floor(position)
    return 1f + NAV_STRETCH * (1f - abs(2f * fraction - 1f))
}

/**
 * Hitungan murni penunjuk bilah (Batch 1.4.42; diuji unit). Objek (bukan fungsi tingkat-atas) agar jumlah fungsi
 * berkas ini tetap di bawah ambang detekt TooManyFunctions.
 */
internal object NavPointerMath {
    /** Pusat tab ke-i = i + 0,5 lebar tab. */
    private const val TAB_CENTER = 0.5f

    /**
     * Posisi tab kontinu bila PUSAT indikator tepat di bawah jari [x] px pada bilah selebar [width] px dgn [count] tab
     * (tab ke-i berpusat di i + 0,5 lebar tab); dijepit ke 0..count-1. Belum diukur ([width] <= 0) = 0.
     */
    fun position(x: Float, width: Float, count: Int): Float =
        if (width <= 0f || count <= 0) 0f else (x / width * count - TAB_CENTER).coerceIn(0f, (count - 1).toFloat())

    /** Tab tujuan saat jari dilepas di posisi kontinu [pos]: tab terdekat (0,5 ke atas), dijepit ke 0..count-1. */
    fun settleTab(pos: Float, count: Int): Int = pos.roundToInt().coerceIn(0, (count - 1).coerceAtLeast(0))
}

/**
 * Penunjuk waktu-nyata bilah (Batch 1.4.42: "navbar real-time pointer, tab yang dituju muncul belakangan").
 * Sumber posisi indikator ([shown]), berurutan: (1) JARI ([scrubPos]) selama menggeser di kapsul, halaman tidak
 * disentuh; (2) PELUNCURAN ([gliding], posisi [settle]) setelah jari lepas ([release]) atau navbar diketuk
 * ([glide]) selagi halaman berganti dgn fade ([TabFade]); (3) selain itu POSISI PAGER (geser jari di isi tab = pager
 * bawaan; indikator mengikutinya, Batch 1.4.44). Serah-terima peluncuran -> pager mulus: peluncuran (300 ms) lebih
 * lama dari fade (~280 ms), jadi pager sudah di tab tujuan saat peluncuran selesai.
 */
@Stable
private class NavPointer {
    var scrubPos by mutableStateOf<Float?>(null)
    var gliding by mutableStateOf(false)
        private set
    private val settle = Animatable(0f)
    private var job: Job? = null
    private var gen = 0

    /** Posisi indikator yang digambar; [pager] = posisi tab kontinu dari pager. */
    fun shown(pager: Float): Float = scrubPos ?: if (gliding) settle.value else pager

    /** Jari mulai menggeser: batalkan peluncuran yang masih jalan (jari yang menentukan). */
    fun cancelSettle() {
        gen++
        job?.cancel()
        job = null
        gliding = false
    }

    /** Ketukan: luncurkan indikator dari posisi sekarang [from] ke [target]. */
    fun glide(from: Float, target: Int, scope: CoroutineScope) = launchGlide(from, target, scope) { }

    /** Jari dilepas di posisi [pos]: pilih tab terdekat, panggil [onSelect], luncurkan indikator ke sana. */
    fun release(pos: Float, scope: CoroutineScope, onSelect: (Int) -> Unit) {
        val target = NavPointerMath.settleTab(pos, TAB_COUNT)
        launchGlide(pos, target, scope) { onSelect(target) }
    }

    private fun launchGlide(from: Float, target: Int, scope: CoroutineScope, beforeAnimate: () -> Unit) {
        val mine = ++gen
        gliding = true
        job?.cancel()
        job = scope.launch {
            try {
                settle.snapTo(from)
                scrubPos = null
                beforeAnimate()
                settle.animateTo(
                    targetValue = target.toFloat(),
                    animationSpec = tween(durationMillis = LagMotion.TAB_SLIDE_MS, easing = FastOutSlowInEasing)
                )
            } finally {
                if (mine == gen) gliding = false
            }
        }
    }
}

/**
 * Geser jari di atas kapsul bilah: menyentuh memanggil [onPress] true, melepas/membatalkan false; setelah melewati
 * `touchSlop` horizontal, gestur DIKONSUMSI (ketukan item batal) dan [onMove] menerima posisi tab kontinu di bawah jari
 * ([NavPointerMath.position]) tiap gerakan; saat jari lepas setelah menggeser, [onRelease] menerima posisi terakhir.
 * Ketukan tanpa geser tidak dikonsumsi -> `selectable` item bekerja seperti biasa. Dipasang SESUDAH `graphicsLayer`
 * skala agar koordinat jari = koordinat kapsul tanpa skala.
 */
internal fun Modifier.lagNavPointer(
    count: Int,
    onPress: (Boolean) -> Unit,
    onMove: (Float) -> Unit,
    onRelease: (Float) -> Unit
): Modifier = this.pointerInput(count) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        onPress(true)
        var dragging = false
        var pos = 0f
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id && it.pressed }
            dragging = dragging ||
                (change != null && abs(change.position.x - down.position.x) > viewConfiguration.touchSlop)
            if (change != null && dragging) {
                change.consume()
                pos = NavPointerMath.position(change.position.x, size.width.toFloat(), count)
                onMove(pos)
            }
        } while (event.changes.any { it.pressed })
        onPress(false)
        if (dragging) onRelease(pos)
    }
}

/**
 * Bilah navigasi bawah KAPSUL MELAYANG (Batch 1.4.0; ramping sejak 1.3.8): tinggi kapsul [NAV_BAR_HEIGHT] + jarak atas
 * [NAV_FLOAT_GAP] + inset gestur, margin kiri/kanan [NAV_SIDE_MARGIN], tiga item (ikon di atas label). Tema berelief
 * (Neo/Forest/Desert): kapsul = pelat TIMBUL `NeoLevel.CONTROL` dan indikator = sumur CEKUNG (kulit `LocalNeoSkin`,
 * warna aksen `chip.accent`); Glass: kapsul translusen bergaris tepi tipis + indikator tint, aksen `primary`.
 * Indikator satu-satunya ([NavIndicator]) menunjuk posisi tab kontinu dari [NavPointer] (jari / peluncuran / [position]
 * pager; dibaca di fase gambar -> tanpa rekomposisi per frame) dan melar di antara dua tab. Menyentuh = kapsul
 * membesar [NAV_PRESS_SCALE]; geser jari di kapsul = indikator mengikuti jari waktu-nyata, halaman tujuan baru
 * muncul setelah jari dilepas ([lagNavPointer], [NavPointer]). Semantik tab sama seperti
 * sebelumnya (`clickable` `Role.Tab` + `semantics { selected }` + `selectableGroup`). Batch 1.4.46: [selectedTab] =
 * lambda yang dibaca di blok semantics (bukan di komposisi) -> bilah tak direkomposisi saat halaman pager berganti
 * atau `fading` berubah. [onSelect] menerima indeks tab (0 Utama, 1 Pengaturan,
 * [TAB_UPDATE] Pembaruan); [updateAvailable] menampilkan titik `Badge` pada ikon Pembaruan.
 */
@Composable
internal fun LagNavBar(
    selectedTab: () -> Int,
    updateAvailable: Boolean,
    position: () -> Float,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalAppTheme.current
    val skin = LocalNeoSkin.current
    val scheme = MaterialTheme.colorScheme
    val accent = if (theme.raisedControls) skin.chip.accent else scheme.primary
    val glassContainer = lagNavContainer()
    val glassLine = scheme.onSurface.copy(alpha = 0.14f)
    val glassTint = scheme.onSurface.copy(alpha = 0.12f)
    // Dekorasi di-`remember` (pola NeoCard v145): rekomposisi bilah (tab/badge berganti) tak merakit ulang pelat.
    val capsule = remember(theme, skin, glassContainer, glassLine) {
        if (theme.raisedControls) {
            val fill = skin.chip.raised
            Modifier.neoRaised(NAV_BAR_HEIGHT / 2, NeoLevel.CONTROL, fill.top, fill.bottom, fill.ink)
        } else {
            Modifier
                .background(glassContainer, CircleShape)
                .border(NAV_HAIRLINE, glassLine, CircleShape)
        }
    }
    val indicator = remember(theme, skin, glassTint) {
        if (theme.raisedControls) {
            val well = skin.chip.sunk
            Modifier.neoInset(NAV_INDICATOR_HEIGHT / 2, NeoLevel.CONTROL, well.top, well.bottom, well.ink)
        } else {
            Modifier.background(glassTint, CircleShape)
        }
    }
    var pressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) NAV_PRESS_SCALE else 1f,
        animationSpec = tween(durationMillis = NAV_PRESS_MS),
        label = "lagNavPress"
    )
    val latestSelect = rememberUpdatedState(onSelect)
    // Batch 1.4.42: penunjuk waktu-nyata (lihat [NavPointer]); `shown` dibaca di fase gambar -> tanpa rekomposisi.
    val pointer = remember { NavPointer() }
    val scope = rememberCoroutineScope()
    val pagerPosition = rememberUpdatedState(position)
    val shown: () -> Float = remember { { pointer.shown(pagerPosition.value()) } }
    // Ketukan item: indikator meluncur dari posisi sekarang seketika (halaman berganti dgn fade, pager meloncat di
    // tengah); jari lepas setelah menggeser: lihat `onRelease` di bawah.
    val select: (Int) -> Unit = { tab ->
        pointer.glide(pagerPosition.value(), tab, scope)
        latestSelect.value(tab)
    }
    val navIcon = Modifier.size(NAV_ICON_SIZE)
    Box(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(NavigationBarDefaults.windowInsets)
            .padding(start = NAV_SIDE_MARGIN, end = NAV_SIDE_MARGIN, top = NAV_FLOAT_GAP)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(NAV_BAR_HEIGHT)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .then(capsule)
                .lagNavPointer(
                    count = TAB_COUNT,
                    onPress = { pressed = it },
                    onMove = {
                        pointer.cancelSettle()
                        pointer.scrubPos = it
                    },
                    onRelease = { pointer.release(it, scope) { tab -> latestSelect.value(tab) } }
                )
                .selectableGroup()
        ) {
            NavIndicator(position = shown, modifier = indicator)
            Row(Modifier.fillMaxSize()) {
                LagNavItem(0, { selectedTab() == 0 }, { select(0) }, "Utama", shown, accent) {
                    Icon(painterResource(R.drawable.ic_nav_home), contentDescription = null, modifier = navIcon)
                }
                LagNavItem(1, { selectedTab() == 1 }, { select(1) }, "Pengaturan", shown, accent) {
                    Icon(painterResource(R.drawable.ic_nav_settings), contentDescription = null, modifier = navIcon)
                }
                LagNavItem(
                    index = TAB_UPDATE,
                    selected = { selectedTab() == TAB_UPDATE },
                    onClick = { select(TAB_UPDATE) },
                    label = "Pembaruan",
                    position = shown,
                    accent = accent,
                    // Titik penanda bila hasil cek terakhir = rilis tersedia (terlihat di semua tab).
                    modifier = if (updateAvailable) {
                        Modifier.semantics { stateDescription = "Ada pembaruan" }
                    } else {
                        Modifier
                    }
                ) {
                    BadgedBox(badge = { if (updateAvailable) Badge() }) {
                        Icon(painterResource(R.drawable.ic_nav_update), contentDescription = null, modifier = navIcon)
                    }
                }
                LagNavItem(
                    index = TAB_PERMISSION,
                    selected = { selectedTab() == TAB_PERMISSION },
                    onClick = { select(TAB_PERMISSION) },
                    label = "Izin",
                    position = shown,
                    accent = accent
                ) {
                    Icon(painterResource(R.drawable.ic_nav_permission), contentDescription = null, modifier = navIcon)
                }
            }
        }
    }
}

/**
 * Indikator tab terpilih: SATU kotak selebar satu item (dikurangi [NAV_INDICATOR_INSET]) setinggi
 * [NAV_INDICATOR_HEIGHT], digeser `position * lebar item` dan dilebarkan [indicatorStretch] di lapisan gambar
 * (`graphicsLayer`, posisi dibaca di fase gambar). UKURAN layout tetap -> bake pelat NEO (kunci = ukuran) tak
 * berganti slot selama meluncur. [modifier] = relief/latar indikator per tema. Posisi dijepit ke 0..TAB_COUNT-1
 * (overscroll pager di tepi).
 */
@Composable
private fun NavIndicator(position: () -> Float, modifier: Modifier) {
    Box(
        Modifier
            .fillMaxWidth(1f / TAB_COUNT)
            .fillMaxHeight()
            .padding(NAV_INDICATOR_INSET)
            .graphicsLayer {
                val pos = position().coerceIn(0f, (TAB_COUNT - 1).toFloat())
                translationX = pos * (size.width + 2f * NAV_INDICATOR_INSET.toPx())
                scaleX = indicatorStretch(pos)
            }
            .then(modifier)
    )
}

/**
 * Satu item [LagNavBar]: kotak selebar bagiannya (`weight(1f)`), tinggi penuh kapsul (area sentuh >= 48 dp), isi di
 * tengah. Wajah item digambar DUA kali ([NavItemFace]): warna tak-terpilih sebagai dasar, lalu warna [accent] di
 * atasnya dgn alpha = [tabOverlap] (dibaca di fase gambar) -> warna ikon + label beralih mengikuti indikator tanpa
 * rekomposisi. Salinan aksen dikosongkan dari semantik (tak terbaca ganda). Tanpa ripple: umpan balik sentuh =
 * kapsul membesar + indikator meluncur.
 */
@Composable
private fun RowScope.LagNavItem(
    index: Int,
    selected: () -> Boolean,
    onClick: () -> Unit,
    label: String,
    position: () -> Float,
    accent: Color,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .semantics { this.selected = selected() },
        contentAlignment = Alignment.Center
    ) {
        NavItemFace(MaterialTheme.colorScheme.onSurfaceVariant, label, Modifier, icon)
        NavItemFace(
            accent,
            label,
            Modifier
                .graphicsLayer { alpha = tabOverlap(position(), index) }
                .clearAndSetSemantics { },
            icon
        )
    }
}

/**
 * Satu wajah item (ikon di atas label satu baris `labelSmall`) berwarna [color]; ukuran sama utk kedua salinan.
 * Batch 1.4.30: label = [FitText] (mengecil sampai muat lebar item; dulu `Clip` memotong label di dpi/font besar).
 */
@Composable
private fun NavItemFace(color: Color, label: String, modifier: Modifier, icon: @Composable () -> Unit) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides color, content = icon)
        FitText(text = label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}
