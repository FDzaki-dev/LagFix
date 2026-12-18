@file:Suppress("MagicNumber") // file token: angka literal (warna/dp/alpha/geometri ornamen) memang tempatnya di sini

package com.lagfix.fstrim

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Batch 1.4.6 (perintah user: "sekalian terapkan relief pada tema yang belum terdampak"). Tema NEO (Neumorphism anggur)
// dan GLASS (kaca midnight) tak punya ornamen kartu, jadi punggungan relief 1.4.5 tak menyentuh keduanya. Kini keduanya
// memakai mesin yang sama (`drawRidges`, `NeoBake.kt`): SATU sprite per kartu di sudut kanan-atas, dibake sekali.
// NEO = kipas art-deco (sinar dari sudut + dua busur), GLASS = kisi etsa kristal (dua keluarga garis diagonal).
// Tema lain (Ember/Abyss/Desert/Forest) tak disentuh berkas ini.

/** Sprite relief kartu NEO atau GLASS (satu `ImageBitmap`; anggaran GPU: satu `drawImage` per kartu). */
@Immutable
internal class ReliefSprites(val image: ImageBitmap)

internal val LocalReliefSprites = staticCompositionLocalOf<ReliefSprites?> { null }

/** Sisi sprite (dp) dan batas luar geometri (pecahan sisi) agar halo + bayangan tak terpotong tepi sprite. */
private const val RELIEF_SPRITE_DP = 104f
private const val RELIEF_REACH = 0.90f

/**
 * Geometri murni relief NEO/GLASS (diuji unit). Koordinat dinormalisasi terhadap sisi sprite: (0,0) kiri-atas,
 * (1,0) = sudut kanan-atas kartu. Segmen = 4 angka berurutan (x1, y1, x2, y2); busur = deret titik (x, y).
 */
internal object ReliefGeometry {
    const val FAN_RAYS = 7
    const val FAN_FROM_DEG = 14f
    const val FAN_TO_DEG = 82f
    const val FAN_INNER = 0.26f
    const val FAN_LONG = 0.90f
    const val FAN_SHORT = 0.66f
    val FAN_ARC_RADII = floatArrayOf(0.40f, 0.62f)
    const val FAN_ARC_FROM_DEG = 10f
    const val FAN_ARC_TO_DEG = 86f
    const val FAN_ARC_STEPS = 14

    /** Jarak ke sudut (p = ke kiri, q = ke bawah) untuk kisi: garis silang p+q = s dan sejajar diagonal p-q = d. */
    val LATTICE_SUMS = floatArrayOf(0.34f, 0.58f, 0.82f)
    val LATTICE_DIFFS = floatArrayOf(-0.32f, 0f, 0.32f)

    /** Kekuatan bayangan relief NEO (sama dgn guratan tema pelat lain: 0,70; dijaga `EngravingTest`). */
    const val NEO_GROOVE_ALPHA = 0.70f

    private const val DEG = 0.017453292519943295f
    private const val MIN_SEGMENT = 0.02f

    /** Sudut ke-[index] dari [count] sinar (derajat), merata dari [fromDeg] ke [toDeg]. */
    fun rayAngle(index: Int, count: Int, fromDeg: Float, toDeg: Float): Float =
        if (count <= 1) fromDeg else fromDeg + (toDeg - fromDeg) * index / (count - 1)

    /** Titik pada jarak [r] dari sudut kanan-atas ke arah [deg] (0 = ke kiri, 90 = ke bawah), dinormalisasi. */
    fun corner(r: Float, deg: Float): FloatArray = floatArrayOf(1f - r * cos(deg * DEG), r * sin(deg * DEG))

    /** Kipas: [FAN_RAYS] segmen sinar dari sudut; sinar genap panjang, ganjil pendek. */
    fun fanRays(): FloatArray {
        val out = FloatArray(FAN_RAYS * 4)
        for (i in 0 until FAN_RAYS) {
            val deg = rayAngle(i, FAN_RAYS, FAN_FROM_DEG, FAN_TO_DEG)
            val a = corner(FAN_INNER, deg)
            val b = corner(if (i % 2 == 0) FAN_LONG else FAN_SHORT, deg)
            out[i * 4] = a[0]
            out[i * 4 + 1] = a[1]
            out[i * 4 + 2] = b[0]
            out[i * 4 + 3] = b[1]
        }
        return out
    }

    /** Busur berjari-jari [r] dari [FAN_ARC_FROM_DEG] ke [FAN_ARC_TO_DEG]: [FAN_ARC_STEPS] + 1 titik (x, y). */
    fun fanArc(r: Float): FloatArray {
        val out = FloatArray((FAN_ARC_STEPS + 1) * 2)
        for (i in 0..FAN_ARC_STEPS) {
            val p = corner(r, rayAngle(i, FAN_ARC_STEPS + 1, FAN_ARC_FROM_DEG, FAN_ARC_TO_DEG))
            out[i * 2] = p[0]
            out[i * 2 + 1] = p[1]
        }
        return out
    }

    /**
     * Segmen kisi etsa: keluarga silang (p + q = s) dan keluarga sejajar diagonal (p - q = d), dipotong ke segitiga
     * p >= 0, q >= 0, p + q <= [RELIEF_REACH]. Garis yang tak menyisakan ruas (panjang ~0) dibuang.
     */
    fun latticeSegments(): FloatArray {
        val out = ArrayList<Float>()
        for (s in LATTICE_SUMS) {
            // p + q = s dengan p, q >= 0: dari (p = s, q = 0) ke (p = 0, q = s).
            addCorner(out, s, 0f, 0f, s)
        }
        for (d in LATTICE_DIFFS) {
            // p - q = d dalam p, q >= 0 dan p + q <= REACH: q dari max(0, -d) ke (REACH - d) / 2.
            val q0 = maxOf(0f, -d)
            val q1 = (RELIEF_REACH - d) / 2f
            if (q1 - q0 > MIN_SEGMENT) addCorner(out, q0 + d, q0, q1 + d, q1)
        }
        return out.toFloatArray()
    }

    /** Menambah segmen dari titik ([p1], [q1]) ke ([p2], [q2]) (jarak dari sudut) sebagai koordinat sprite. */
    private fun addCorner(out: MutableList<Float>, p1: Float, q1: Float, p2: Float, q2: Float) {
        out.add(1f - p1)
        out.add(q1)
        out.add(1f - p2)
        out.add(q2)
    }
}

/**
 * Warna dasar punggungan NEO: `PlateTop` diangkat 7% menuju `Highlight`. Pelat NEO sangat gelap (bayangan pekat hanya
 * 1,22-1,39x lebih gelap dari pelat), jadi timbulnya bertumpu pada sisi TERANG; headroom AA NEO terbesar (teks redup
 * 7,08x di atas `PlateTop`): teks redup di atas tepi terang tetap 4,73x (dijaga `EngravingTest`).
 */
internal val NeoRidgeTop = Color(0xFF4C353C)

/** Warna dasar etsa Glass (`drawRidges` mengangkatnya sedikit); kontras AA teks redup dijaga `EngravingTest`. */
internal val GlassEtch = Color(0xFF304773)

/** Tinta bayangan kaca (biru-hitam) untuk halo/bayangan etsa. */
internal val GlassEtchShadow = Color(0xFF02040C)

/** Kekuatan bayangan etsa Glass: lebih lembut dari tema pelat (0,70) karena latar kaca lebih terang. */
internal const val GLASS_ETCH_SHADOW_ALPHA = 0.60f

private fun fanRidges(side: Float, u: Float): List<Ridge> {
    val rays = ReliefGeometry.fanRays()
    val out = ArrayList<Ridge>()
    for (i in 0 until ReliefGeometry.FAN_RAYS) {
        out.add(
            ridgeLine(
                Offset(rays[i * 4] * side, rays[i * 4 + 1] * side),
                Offset(rays[i * 4 + 2] * side, rays[i * 4 + 3] * side),
                1.8f * u
            )
        )
    }
    for (r in ReliefGeometry.FAN_ARC_RADII) {
        val pts = ReliefGeometry.fanArc(r)
        val path = Path()
        path.moveTo(pts[0] * side, pts[1] * side)
        for (i in 2 until pts.size step 2) path.lineTo(pts[i] * side, pts[i + 1] * side)
        out.add(Ridge(path, 1.5f * u))
    }
    return out
}

private fun latticeRidges(side: Float, u: Float): List<Ridge> {
    val seg = ReliefGeometry.latticeSegments()
    val out = ArrayList<Ridge>()
    for (i in seg.indices step 4) {
        out.add(
            ridgeLine(Offset(seg[i] * side, seg[i + 1] * side), Offset(seg[i + 2] * side, seg[i + 3] * side), 1.5f * u)
        )
    }
    return out
}

/** Membake sprite relief untuk [theme] (NEO = kipas, GLASS = kisi) pada kepadatan [density]; tema lain = null. */
internal fun bakeReliefSprites(theme: AppTheme, density: Density): ReliefSprites? {
    val u = density.density
    val side = (RELIEF_SPRITE_DP * u).roundToInt()
    return when (theme) {
        AppTheme.NEO -> ReliefSprites(
            bakeNeoBitmap(side, side, 0, density) {
                val groove = ReliefGeometry.NEO_GROOVE_ALPHA
                drawRidges(fanRidges(size.width, u), NeoPalette.Shadow, groove, NeoRidgeTop, u)
            }
        )
        AppTheme.GLASS -> ReliefSprites(
            bakeNeoBitmap(side, side, 0, density) {
                drawRidges(latticeRidges(size.width, u), GlassEtchShadow, GLASS_ETCH_SHADOW_ALPHA, GlassEtch, u)
            }
        )
        AppTheme.FOREST, AppTheme.DESERT, AppTheme.ABYSS, AppTheme.EMBER, AppTheme.PHOSPHOR, AppTheme.AURORA -> null
    }
}

/** Sprite relief tema aktif (null di tema lain); dibake ulang hanya saat kepadatan layar atau tema berganti. */
@Composable
internal fun rememberReliefSprites(theme: AppTheme): ReliefSprites? {
    val density = LocalDensity.current
    return remember(theme, density.density) { bakeReliefSprites(theme, density) }
}

/**
 * Memasang sprite relief di sudut kanan-atas kartu: SATU `drawImage` per kartu, dipasang SESUDAH `clip` bentuk kartu
 * supaya sprite yang menjorok keluar sudut terpotong rapi. Tanpa sprite (tema lain) = tak menggambar apa pun.
 */
internal fun Modifier.reliefOrnament(sprites: ReliefSprites?): Modifier = this.drawWithCache {
    val w = size.width
    onDrawBehind {
        sprites?.let { drawImage(it.image, Offset(w - it.image.width, 0f)) }
    }
}

// --- Mesin relief pahat 3D modular (Batch 1.4.24; menggantikan mesin bayangan-blur lama di NeoTheme.kt) -------------
// Tiga pilar anti-kamuflase di latar gelap: (1) tangga luminansi: cekung < kanvas < timbul (dijaga isi pelat/sumur tiap
// tema + tes), (2) cahaya pahat tunggal 45 derajat dari kiri-atas, 0 blur (dinding padat + bevel keras), (3) garis
// kunci rim 1-1,5 dp di ujung ekstrusi dan di bibir kanan-bawah sumur supaya siluet tak melebur ke latar.

/** Campuran menuju cahaya tinta untuk bibir bevel (terhadap `top` pelat) dan garis rim (terhadap `bottom` pelat). */
internal const val RELIEF_BEVEL_MIX = 0.30f
private const val RELIEF_RIM_MIX = 0.16f

/** Tebal pita tepi (dp): bevel terang / rim = 1,5; rongga gelap = 2. */
internal val ReliefBevelWidth = 1.5.dp
internal val ReliefCavityWidth = 2.dp

/**
 * Token relief satu tema (nama mengikuti spesifikasi): [wall] = dinding ekstrusi, [cavity] = rongga terdalam (bayangan
 * dalam sumur + sisi gelap bevel), [bevel] = bibir cahaya kiri-atas, [rim] = garis kunci ujung ekstrusi/bibir sumur.
 */
internal class ReliefTokens(val wall: Color, val cavity: Color, val bevel: Color, val rim: Color)

/** Menurunkan token dari isi pelat + tinta tema, jadi satu mesin melayani semua tema. Murni (diuji unit). */
internal fun reliefTokens(fill: NeoFill): ReliefTokens = ReliefTokens(
    wall = fill.ink.shadow,
    cavity = fill.ink.inset,
    bevel = lerp(fill.top, fill.ink.light, RELIEF_BEVEL_MIX),
    rim = lerp(fill.bottom, fill.ink.light, RELIEF_RIM_MIX)
)

/** Warna yang sama dengan alpha dikali [factor] (0..1); dipakai peralihan timbul <-> cekung. */
internal fun Color.fadeBy(factor: Float): Color = copy(alpha = alpha * factor)

/**
 * Ekstrusi padat ke kanan-bawah: lapis 1..layers-1 = dinding, lapis terakhir = rim; tiap lapis = bentuk penuh digeser
 * k dp (x [strength], 1 = timbul penuh). Digambar dari lapis terluar ke terdalam; isi pelat menutupi sisanya.
 */
internal fun DrawScope.drawExtrusion(r: Float, level: NeoLevel, tokens: ReliefTokens, strength: Float) {
    val unit = 1.dp.toPx() * strength
    for (k in level.layers downTo 1) {
        val shift = unit * k
        drawRoundRect(
            color = if (k == level.layers) tokens.rim else tokens.wall,
            topLeft = Offset(shift, shift),
            size = size,
            cornerRadius = CornerRadius(r)
        )
    }
}

// Wilayah tepi cahaya (atas + kiri) atau tepi gelap (kanan + bawah): bentuk dibelah dua diagonal dari sudut ke pusat.
private fun DrawScope.edgeRegion(light: Boolean): Path = Path().apply {
    val w = size.width
    val h = size.height
    if (light) {
        moveTo(0f, 0f)
        lineTo(w, 0f)
        lineTo(w / 2f, h / 2f)
        lineTo(0f, h)
    } else {
        moveTo(w, 0f)
        lineTo(w, h)
        lineTo(0f, h)
        lineTo(w / 2f, h / 2f)
    }
    close()
}

/** Pita tepi keras: [tl] selebar [tlWidth] di atas+kiri, [br] selebar [brWidth] di bawah+kanan (tanpa blur). */
internal fun DrawScope.drawEdgeBands(
    r: Float,
    tl: Color,
    tlWidth: Dp,
    br: Color,
    brWidth: Dp
) {
    listOf(Triple(true, tl, tlWidth), Triple(false, br, brWidth)).forEach { (light, color, width) ->
        val line = width.toPx()
        clipPath(edgeRegion(light)) {
            drawRoundRect(
                color = color,
                topLeft = Offset(line / 2f, line / 2f),
                size = Size(size.width - line, size.height - line),
                cornerRadius = CornerRadius((r - line / 2f).coerceAtLeast(0f)),
                style = Stroke(width = line)
            )
        }
    }
}

/** Bayangan dalam sumur padat: bentuk dikurangi bentuk yang sama digeser ([depth], [depth]) px = pita kiri+atas. */
internal fun DrawScope.drawWellInset(r: Float, depth: Float, color: Color) {
    val shift = depth.dp.toPx()
    if (shift <= 0f) return
    val corner = CornerRadius(r)
    val bounds = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, corner)) }
    val moved = Path().apply {
        addRoundRect(RoundRect(shift, shift, size.width + shift, size.height + shift, corner))
    }
    drawPath(Path.combine(PathOperation.Difference, bounds, moved), color)
}
