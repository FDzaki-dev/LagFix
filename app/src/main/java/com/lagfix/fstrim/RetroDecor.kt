package com.lagfix.fstrim

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

// Batch 1.4.97 (Phosphor fase 3a dari 5): dekorasi sasis padat "bake-once" (`Agnostic Retro Hardware Skin System`).
// Berkas BARU: dihuni geometri murni (diuji unit) + satu modifier `drawWithCache`. Fase 3a = SEKRUP; garis sikat logam
// dan grid kalibrasi layar = fase 3b. Semua dekorasi DI DALAM padding kartu dan di BELAKANG isi (tak pernah di bawah
// teks), tanpa blur/shader, tanpa `Box`/`Spacer`.

/** Geometri sekrup sasis: fungsi murni (tanpa Compose) supaya bisa diuji unit. Semua ukuran dp x kerapatan layar. */
internal object RetroDecorGeometry {
    const val SCREW_RADIUS_DP = 3f
    const val SCREW_SOCKET_DP = 0.8f // cincin gelap di luar kepala sekrup
    const val SCREW_Y_DP = 7f // jarak pusat dari tepi atas/bawah (kepala + cincin <= 12 dp: dalam padding kartu)
    const val SCREW_COLUMNS = 4 // kolom per baris; 2 baris = maks 8 sekrup
    const val SCREW_MIN_WIDTH_DP = 200f
    const val SCREW_MIN_HEIGHT_DP = 60f
    const val SCREW_CLEAR_DP = 8f // jarak aman tepi-ke-tepi dari lampu indikator dan celah ventilasi
    const val SCREW_SLOT_FRACTION = 0.7f // panjang alur = 70% diameter kepala
    const val SCREW_HIGHLIGHT_DP = 1.2f
    const val SCREW_HIGHLIGHT_ALPHA = 0.22f
    const val SLOT_ANGLE_BASE_DEG = 25f
    const val SLOT_ANGLE_STEP_DEG = 47f // sudut alur tiap sekrup berbeda (deterministik), seperti dipasang manual
    const val HALF_TURN_DEG = 180f

    /**
     * Pusat sekrup: dua baris (atas, bawah) x [SCREW_COLUMNS] kolom rata (x = lebar * k / (kolom + 1)), maks 8. Kolom
     * yang menabrak lampu indikator (baris atas, kanan) atau celah ventilasi (baris bawah, tengah) dibuang; kartu yang
     * terlalu sempit/pendek = kosong. Urutan: baris atas kiri->kanan, lalu baris bawah kiri->kanan.
     */
    fun screwCenters(w: Float, h: Float, density: Float): List<Offset> {
        if (w < SCREW_MIN_WIDTH_DP * density || h < SCREW_MIN_HEIGHT_DP * density) return emptyList()
        val g = PhosphorGeometry
        val y = SCREW_Y_DP * density
        val reach = SCREW_CLEAR_DP + SCREW_RADIUS_DP + SCREW_SOCKET_DP
        val lampBlockFrom = w - (g.INDICATOR_INSET_X_DP + (g.INDICATOR_COUNT - 1) * g.INDICATOR_GAP_DP +
            g.INDICATOR_RADIUS_DP + reach) * density
        val vents = g.ventLines(w, h, density)
        val ventFrom = (vents.firstOrNull()?.x ?: 0f) - reach * density
        val ventTo = (vents.lastOrNull()?.x ?: 0f) + reach * density
        val out = ArrayList<Offset>()
        for (row in 0..1) {
            val cy = if (row == 0) y else h - y
            for (k in 1..SCREW_COLUMNS) {
                val x = w * k / (SCREW_COLUMNS + 1)
                val blocked = if (row == 0) x > lampBlockFrom else vents.isNotEmpty() && x > ventFrom && x < ventTo
                if (!blocked) out += Offset(x, cy)
            }
        }
        return out
    }

    /** Alur kepala sekrup: pasangan titik per sekrup (garis lurus melewati pusat), sudut berbeda per indeks. */
    fun screwSlots(centers: List<Offset>, density: Float): List<Offset> = centers.flatMapIndexed { i, c ->
        val degrees = (SLOT_ANGLE_BASE_DEG + i * SLOT_ANGLE_STEP_DEG) % HALF_TURN_DEG
        val radians = Math.toRadians(degrees.toDouble())
        val half = SCREW_RADIUS_DP * SCREW_SLOT_FRACTION * density
        val dx = (cos(radians) * half).toFloat()
        val dy = (sin(radians) * half).toFloat()
        listOf(Offset(c.x - dx, c.y - dy), Offset(c.x + dx, c.y + dy))
    }
}

/** Hasil bake sekrup per ukuran kartu (privat: tak bocor sbg koleksi publik). */
private class ScrewSet(
    val centers: List<Offset>,
    val slots: List<Offset>,
    val highlights: List<Offset>,
    val density: Float
)

/** Empat operasi `drawPoints` (soket gelap, kepala logam, kilau kiri-atas, alur); tanpa alokasi per frame. */
private fun DrawScope.drawScrews(s: ScrewSet) {
    if (s.centers.isEmpty()) return
    val g = RetroDecorGeometry
    val head = g.SCREW_RADIUS_DP * s.density
    drawPoints(
        points = s.centers,
        pointMode = PointMode.Points,
        color = AgnosticChassisPalette.bevelDark,
        strokeWidth = 2f * (head + g.SCREW_SOCKET_DP * s.density),
        cap = StrokeCap.Round
    )
    drawPoints(
        points = s.centers,
        pointMode = PointMode.Points,
        color = PhosphorPalette.BorderStrong,
        strokeWidth = 2f * head,
        cap = StrokeCap.Round
    )
    drawPoints(
        points = s.highlights,
        pointMode = PointMode.Points,
        color = PhosphorPalette.InkBright.copy(alpha = g.SCREW_HIGHLIGHT_ALPHA),
        strokeWidth = g.SCREW_HIGHLIGHT_DP * s.density,
        cap = StrokeCap.Round
    )
    drawPoints(
        points = s.slots,
        pointMode = PointMode.Lines,
        color = AgnosticChassisPalette.bevelDark,
        strokeWidth = s.density.coerceAtLeast(1f),
        cap = StrokeCap.Butt
    )
}

/**
 * Sekrup sasis di tepi atas/bawah kartu Phosphor ([RetroDecorGeometry.screwCenters]); geometri dibangun SEKALI per
 * ukuran kartu (`drawWithCache`), digambar di belakang isi. Dipasang sesudah `clip` bentuk kartu.
 */
internal fun Modifier.retroScrews(): Modifier = this.drawWithCache {
    val density = 1.dp.toPx()
    val centers = RetroDecorGeometry.screwCenters(size.width, size.height, density)
    val shift = RetroDecorGeometry.SCREW_RADIUS_DP * density * HIGHLIGHT_SHIFT
    val set = ScrewSet(
        centers = centers,
        slots = RetroDecorGeometry.screwSlots(centers, density),
        highlights = centers.map { Offset(it.x - shift, it.y - shift) },
        density = density
    )
    onDrawBehind { drawScrews(set) }
}

private const val HIGHLIGHT_SHIFT = 0.35f // kilau digeser ke kiri-atas sebesar 35% jari-jari kepala
