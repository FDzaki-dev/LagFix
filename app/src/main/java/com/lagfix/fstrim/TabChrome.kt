package com.lagfix.fstrim

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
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

/** Ambang geser horizontal (dp) pindah tab: cukup sengaja agar tak bentrok dgn gulir vertikal (v77). */
internal val SWIPE_THRESHOLD = 72.dp

/** Lebar maksimum pudar tepi gulir. */
internal val EDGE_FADE = 28.dp

// Batch 1.3.8 (laporan user: "navigation bar terlalu fat, tidak slim kebawah. begitupun dengan header sama aja!!"):
// rekaman layar 720x1624 (1 dp = 2 px) menunjukkan bilah navigasi 80 dp (NavigationBar standar M3, belum termasuk
// inset gestur) dan bilah judul 64 dp (TopAppBar standar M3). `NavigationBar` M3 tak punya parameter tinggi (tinggi
// 80 dp = spesifikasi M3), jadi bilah bawah = `LagNavBar` sendiri; bilah judul cukup `expandedHeight` (parameter
// resmi TopAppBar).

/** Tinggi isi bilah navigasi bawah (di luar inset gestur). Standar M3 = 80 dp. */
internal val NAV_BAR_HEIGHT = 56.dp

/** Tinggi bilah judul (di luar inset status bar). Standar M3 = 64 dp. */
internal val TOP_BAR_HEIGHT = 48.dp

/** Pil penanda tab terpilih: lebar standar M3 (64 dp) dipangkas, tinggi 32 -> 28 dp (ikon 24 dp). */
private val NAV_PILL_WIDTH = 56.dp
private val NAV_PILL_HEIGHT = 28.dp

/**
 * Tab tujuan geser: geser kiri ([dragged] <= -[threshold]) = tab berikutnya, geser kanan = tab sebelumnya; di tab
 * pertama/terakhir atau di bawah ambang tetap di [current]. Murni (diuji unit).
 */
internal fun swipeTargetTab(current: Int, dragged: Float, threshold: Float, count: Int = TAB_COUNT): Int = when {
    dragged <= -threshold && current < count - 1 -> current + 1
    dragged >= threshold && current > 0 -> current - 1
    else -> current
}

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
 * terhapus. Nilai gulir dibaca di fase gambar (tanpa rekomposisi). Biaya: satu lapisan layar-penuh + dua gradien
 * sempit; belum diukur di perangkat (lihat `FrameJank`).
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
    Surface(color = lagNavContainer(), modifier = modifier.lagTopEdge(LocalAppTheme.current)) {
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                .height(NAV_BAR_HEIGHT)
                .selectableGroup()
        ) {
            LagNavItem(selected = selectedTab == 0, onClick = { onSelect(0) }, label = "Utama") {
                Icon(painterResource(R.drawable.ic_nav_home), contentDescription = null)
            }
            LagNavItem(selected = selectedTab == 1, onClick = { onSelect(1) }, label = "Pengaturan") {
                Icon(painterResource(R.drawable.ic_nav_settings), contentDescription = null)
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
                    Icon(painterResource(R.drawable.ic_nav_update), contentDescription = null)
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
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
