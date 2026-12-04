package com.lagfix.fstrim

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Batch 1.3.7: kerangka tab (navigasi bawah 3 tab + tepi gulir). Berkas UI (terdaftar `UI_FILES`, ArchitectureTest).
// Laporan user (rekaman layar Desert Titanium): isi yang digulir terpotong KERAS di tepi bawah bilah judul dan tepi
// atas bilah navigasi (baris teks terbelah di tengah). Bilah judul transparan & bilah navigasi translusen, jadi tepi
// potong itu terlihat sbg garis tajam di udara. Perbaikan: isi memudar ke transparan di dua tepi itu, HANYA selama
// ada isi tersembunyi di sisi tsb (di puncak gulir tak ada pudar atas; di dasar tak ada pudar bawah).

/** Jumlah tab: 0 = Utama, 1 = Pengaturan, 2 = Pembaruan. Indeks 0 dan 1 TETAP (nilai tersimpan `rememberSaveable`). */
internal const val TAB_COUNT = 3

/** Indeks tab Pembaruan. */
internal const val TAB_UPDATE = 2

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

/** Pil penanda tab terpilih (lebar:tinggi = 2:1 seperti M3): 1.3.8 = 56x28 dp, kini 48x24 dp. */
private val NAV_PILL_WIDTH = 48.dp
internal val NAV_PILL_HEIGHT = 24.dp

/** Ikon item bilah navigasi di dalam pil (1.3.8 = 24 dp bawaan ikon). */
internal val NAV_ICON_SIZE = 20.dp

/** Batas tinggi baris label `labelSmall` (sp = dp pada skala font 1,0): pil + label HARUS muat di [NAV_BAR_HEIGHT]. */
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

/**
 * Slider antar tab (Batch 1.3.9): `HorizontalPager` yg halamannya MENGIKUTI JARI (geser kiri = tab berikutnya, geser
 * kanan = sebelumnya), lalu menempel ke halaman terdekat. Menggantikan fade manual v76 + gestur `detectHorizontalDrag`
 * v77 (pindah tab hanya setelah jari lepas) dan pemblokir sentuhan `transitioning`: pager menyerahkan gulir vertikal
 * ke isi halaman dan gulir horizontal anak (mis. kolom teks) didahulukan lewat nested scroll bawaan.
 * [beyondViewportPageCount] 1 = halaman tetangga sudah dikomposisi sebelum jari menyentuh (komposisi berat tak jatuh
 * di tengah geseran; v76: layar kosong 83-200 ms); biayanya tetangga ikut hidup (maks 3 tab, belum diukur di
 * perangkat). Tiap halaman = kolom gulir sendiri (`rememberScrollState` per halaman; posisi gulir ikut tersimpan
 * saat halaman dibuang) dgn pudar tepi [lagEdgeFade]; urutan modifier SAMA dgn v77. Tab aktif = `state.currentPage`.
 */
@Composable
internal fun LagTabPager(
    state: PagerState,
    modifier: Modifier = Modifier,
    content: @Composable (tab: Int) -> Unit
) {
    HorizontalPager(state = state, modifier = modifier, beyondViewportPageCount = 1) { tab ->
        val scroll = rememberScrollState()
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .lagEdgeFade(scroll)
                .verticalScroll(scroll)
                .padding(LagSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(LagSpacing.md)
        ) {
            content(tab)
        }
    }
}

/**
 * Pindah ke tab [tab] dgn geseran animasi (ketuk bilah bawah). Tween tetap [LagMotion.TAB_SLIDE_MS] (aturan animasi
 * app: <= 300 ms, bukan pegas); tab tak bersebelahan melintasi tab di antaranya. Indeks di luar rentang dijepit pager.
 */
internal suspend fun PagerState.slideToTab(tab: Int) {
    animateScrollToPage(
        page = tab,
        animationSpec = tween(durationMillis = LagMotion.TAB_SLIDE_MS, easing = FastOutSlowInEasing)
    )
}

/**
 * Bilah navigasi bawah RAMPING (Batch 1.3.8): tinggi isi [NAV_BAR_HEIGHT] + inset gestur, tiga item (ikon di dalam pil,
 * label tepat di bawahnya). Pengganti `NavigationBar`/`NavigationBarItem` M3 dgn wadah ([lagNavContainer]), garis tepi
 * atas ([lagTopEdge]), inset ([NavigationBarDefaults.windowInsets]), warna skema (pil `secondaryContainer`, ikon
 * terpilih `onSecondaryContainer`, label terpilih `onSurface`, sisanya `onSurfaceVariant` = bawaan M3) dan semantik tab
 * yang sama (`selectable` + `Role.Tab` + `selectableGroup`). [onSelect] menerima indeks tab (0 Utama, 1 Pengaturan,
 * [TAB_UPDATE] Pembaruan); [updateAvailable] menampilkan titik `Badge` pada ikon Pembaruan.
 */
@Composable
internal fun LagNavBar(
    selectedTab: Int,
    updateAvailable: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val navIcon = Modifier.size(NAV_ICON_SIZE)
    Surface(color = lagNavContainer(), modifier = modifier.lagTopEdge(LocalAppTheme.current)) {
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                .height(NAV_BAR_HEIGHT)
                .selectableGroup()
        ) {
            LagNavItem(selected = selectedTab == 0, onClick = { onSelect(0) }, label = "Utama") {
                Icon(painterResource(R.drawable.ic_nav_home), contentDescription = null, modifier = navIcon)
            }
            LagNavItem(selected = selectedTab == 1, onClick = { onSelect(1) }, label = "Pengaturan") {
                Icon(painterResource(R.drawable.ic_nav_settings), contentDescription = null, modifier = navIcon)
            }
            LagNavItem(
                selected = selectedTab == TAB_UPDATE,
                onClick = { onSelect(TAB_UPDATE) },
                label = "Pembaruan",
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
        }
    }
}

/**
 * Satu item [LagNavBar]: kolom selebar bagiannya (`weight(1f)`), tinggi penuh bilah (area sentuh >= 48 dp). Pil dan
 * ripple digambar pada lapisan TERPISAH yg dipotong `CircleShape`, jadi ikon + titik `Badge` (yg sedikit keluar dari
 * tepi ikon) tidak ikut terpotong. Ripple memakai `LocalIndication` tema pada pil, bukan pada seluruh item.
 */
@Composable
private fun RowScope.LagNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    // Tujuan tak-terpilih = warna pil dgn alpha 0 (bukan `Color.Transparent`): animasi tak melewati rona gelap.
    val pill by animateColorAsState(
        targetValue = scheme.secondaryContainer.copy(alpha = if (selected) 1f else 0f),
        label = "lagNavPill"
    )
    Column(
        modifier
            .weight(1f)
            .fillMaxHeight()
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
                interactionSource = interaction,
                indication = null
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(NAV_PILL_WIDTH, NAV_PILL_HEIGHT), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .background(pill)
                    .indication(interaction, LocalIndication.current)
            )
            CompositionLocalProvider(
                LocalContentColor provides if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                content = icon
            )
        }
        // Batch 1.3.9: `labelSmall` (baris 16 sp di keempat tema; 1.3.8 `labelMedium` 16-18 sp + jarak atas 2 dp).
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}
