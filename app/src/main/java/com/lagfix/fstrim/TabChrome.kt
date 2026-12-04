package com.lagfix.fstrim

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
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
