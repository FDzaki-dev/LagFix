@file:Suppress("MagicNumber") // file token: angka literal (warna/dp/alpha/geometri ornamen) memang tempatnya di sini

package com.lagfix.fstrim

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Batch 1.2.0: tema ke-3 "Midnight Forest" (DARK ONLY), dipilih di Pengaturan > Tampilan. Dua aksen: zamrud (primer)
// dan biru ultramarine (sekunder); tersier aqua = jembatan keduanya. Langit tengah malam (ultramarine-hitam) turun ke
// lantai hutan zamrud. Kartu = pelat zamrud-ke-ultramarine gelap berbentuk DAUN (sudut besar-kecil bersilang), bingkai
// ganda, daun pakis di sudut kanan-atas, dan rasi bintang di sudut kiri-bawah.
//
// Semua ornamen STATIS dan murah: latar digambar SEKALI ke bitmap setengah resolusi (1 `drawImage` per frame, pola sama
// dgn `neoBackdrop`/`glassBackdrop`); daun pakis & rasi dibake SEKALI per kepadatan layar menjadi dua sprite kecil yang
// dipakai bersama semua kartu. Tanpa blur/shader/animasi abadi/dependency/font baru. Geometri ornamen = fungsi murni
// (`ForestGeometry`, deterministik, diuji unit); `ForestPainter` hanya menggambarnya.
//
// Kontras (WCAG 2.x, dijaga ForestThemeTest): teks di atas pelat terterang >= 4.5, termasuk skenario terburuk saat
// teks menimpa halo + dua kelompok daun pakis. Warna daun sengaja redup (alpha <= 0,13) agar teks tetap terbaca.
internal object ForestPalette {
    val SkyTop = Color(0xFF050B1F)
    val SkyMid = Color(0xFF061A1E)
    val GroundBottom = Color(0xFF08241D)
    val PlateTop = Color(0xFF163E33)
    val PlateBottom = Color(0xFF143658)
    val Emerald = Color(0xFF50C878)
    val EmeraldLeaf = Color(0xFF2FA97A)
    val EmeraldMist = Color(0xFF3DDC97)
    val Ultramarine = Color(0xFF3F4FE0)
    val UltramarineSoft = Color(0xFF8EA2FF)
    val UltramarineSpark = Color(0xFF9FB2FF)
    val Aqua = Color(0xFF7FE3D6)
    val Moonlight = Color(0xFFDCE6FF)
    val Mist = Color(0xFFE4F4EC)
    val MistMuted = Color(0xFFB2CBC2)
    val Success = Color(0xFF5BE3A6)
    val Warning = Color(0xFFF2C46B)
    val NavBar = Color(0xCC07141C)
    val RidgeFar = Color(0xFF0A2230)
    val RidgeMid = Color(0xFF08201F)
    val RidgeNear = Color(0xFF05130F)
}

internal val forestScheme = darkColorScheme(
    primary = ForestPalette.Emerald,
    onPrimary = Color(0xFF04210F),
    primaryContainer = Color(0xFF0F5A3F),
    onPrimaryContainer = Color(0xFFC4F7DD),
    inversePrimary = Color(0xFF8FF0C4),
    secondary = ForestPalette.UltramarineSoft,
    onSecondary = Color(0xFF0A1450),
    secondaryContainer = Color(0xFF2A35A6),
    onSecondaryContainer = Color(0xFFDDE2FF),
    tertiary = ForestPalette.Aqua,
    onTertiary = Color(0xFF00302C),
    tertiaryContainer = Color(0xFF0E4A4F),
    onTertiaryContainer = Color(0xFFC5F5F0),
    background = ForestPalette.SkyMid,
    onBackground = ForestPalette.Mist,
    surface = Color(0xFF0F2D27),
    onSurface = ForestPalette.Mist,
    surfaceVariant = Color(0xFF173F3A),
    onSurfaceVariant = ForestPalette.MistMuted,
    inverseSurface = Color(0xFF16306B), // snackbar = pelat ultramarine; teks 10,7:1, aksi 9,2:1
    inverseOnSurface = Color(0xFFE6ECFF),
    error = Color(0xFFFF9E9A),
    onError = Color(0xFF4A0A0A),
    errorContainer = Color(0xFF6B1F22),
    onErrorContainer = Color(0xFFFFDAD8),
    outline = Color(0xFF7FA396),
    outlineVariant = Color(0xFF2C4F47),
    surfaceDim = Color(0xFF04100E),
    surfaceBright = Color(0xFF1E4A42),
    surfaceContainerLowest = Color(0xFF071C19),
    surfaceContainerLow = Color(0xFF0B2420),
    surfaceContainer = Color(0xFF0F2D27),
    surfaceContainerHigh = Color(0xFF143832),
    surfaceContainerHighest = Color(0xFF19423C)
)

internal val forestStatusColors = StatusColors(success = ForestPalette.Success, warning = ForestPalette.Warning)

/** Tinta relief Forest (Batch 1.3.0): bayangan hijau-hitam, pantulan cahaya mint dingin dari kiri-atas. */
internal val ForestInk = NeoInk(
    shadow = Color(0xFF010907),
    inset = Color(0xFF010605),
    light = Color(0xFFC8FFE9)
)

/**
 * Kulit komponen Forest di atas mesin Neo (Batch 1.3.0): tombol utama zamrud, tonal ultramarine, chip & switch
 * senada. Kontras teks dijaga ForestThemeTest (>= 4.5 di ujung terterang gradien isi).
 */
internal val ForestSkin = NeoSkin(
    primary = NeoVariant(
        raised = NeoFill(Color(0xFF1D7550), Color(0xFF145A3C), ForestInk),
        sunk = NeoFill(Color(0xFF0F3F2B), Color(0xFF14503A), ForestInk),
        text = Color(0xFFEFFBF4)
    ),
    tonal = NeoVariant(
        raised = NeoFill(Color(0xFF3A49C8), Color(0xFF26308F), ForestInk),
        sunk = NeoFill(Color(0xFF1B2570), Color(0xFF232C86), ForestInk),
        text = Color(0xFFEAEEFF)
    ),
    chip = NeoVariant(
        raised = NeoFill(Color(0xFF194238), Color(0xFF13304A), ForestInk),
        sunk = NeoFill(Color(0xFF07211C), Color(0xFF0C2D26), ForestInk),
        text = ForestPalette.MistMuted,
        accent = ForestPalette.Emerald
    ),
    disabled = NeoFill(Color(0xFF173733), Color(0xFF132E33), ForestInk),
    switch = NeoSwitchSkin(
        trackOn = NeoFill(Color(0xFF0D4A33), Color(0xFF14603F), ForestInk),
        trackOff = NeoFill(Color(0xFF07211C), Color(0xFF0C2D26), ForestInk),
        knobOn = NeoFill(Color(0xFF6FE8B0), Color(0xFF3DC48A), ForestInk),
        knobOff = NeoFill(Color(0xFF8FA6A0), Color(0xFF74908A), ForestInk)
    )
)

/** Bentuk daun: sudut besar di kiri-atas/kanan-bawah, kecil di kanan-atas/kiri-bawah (tidak dicerminkan RTL). */
internal val ForestCardShape = AbsoluteRoundedCornerShape(
    topLeft = 28.dp,
    topRight = 10.dp,
    bottomRight = 28.dp,
    bottomLeft = 10.dp
)

internal val forestShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = ForestCardShape,
    extraLarge = AbsoluteRoundedCornerShape(topLeft = 36.dp, topRight = 12.dp, bottomRight = 36.dp, bottomLeft = 12.dp)
)

// Tipografi: judul & tajuk = serif sistem (0 font baru); isi/label tetap sans default M3 (ukuran identik).
private fun TextStyle.serif(weight: FontWeight): TextStyle = copy(fontFamily = FontFamily.Serif, fontWeight = weight)

private val forestBaseTypography = Typography()
internal val forestTypography = forestBaseTypography.copy(
    displayLarge = forestBaseTypography.displayLarge.serif(FontWeight.Normal),
    displayMedium = forestBaseTypography.displayMedium.serif(FontWeight.Normal),
    displaySmall = forestBaseTypography.displaySmall.serif(FontWeight.Normal),
    headlineLarge = forestBaseTypography.headlineLarge.serif(FontWeight.Normal),
    headlineMedium = forestBaseTypography.headlineMedium.serif(FontWeight.Normal),
    headlineSmall = forestBaseTypography.headlineSmall.serif(FontWeight.Normal),
    titleLarge = forestBaseTypography.titleLarge.serif(FontWeight.SemiBold),
    titleMedium = forestBaseTypography.titleMedium.serif(FontWeight.SemiBold)
)

/** Pembangkit pseudo-acak deterministik (LCG 32-bit): ornamen sama tiap pemasangan, tanpa `java.util.Random`. */
private class Lcg(private var state: Int) {
    fun next(): Float {
        state = state * LCG_MUL + LCG_ADD
        return ((state ushr 8) and LCG_MASK) / LCG_RANGE
    }
}

private const val LCG_MUL = 1664525
private const val LCG_ADD = 1013904223
private const val LCG_MASK = 0xFFFFFF
private const val LCG_RANGE = 16777216f

/** Satu helai daun pakis: pangkal (x, y) satuan sprite 0..1, arah (derajat), panjang (satuan sprite), kelompok. */
internal class FernLeaf(val baseX: Float, val baseY: Float, val angleDeg: Float, val length: Float, val group: Int)

/**
 * Geometri ornamen Midnight Forest, MURNI (tanpa Compose; deterministik; diuji unit). Larik datar: `scatter`, `trees`
 * = tiga bilangan per butir, `leafControls` = enam titik (12 bilangan), `sparkle` = delapan titik (16 bilangan).
 */
internal object ForestGeometry {
    /** Alpha kelompok daun pakis (pangkal, tengah, ujung) dan halo sudut; dipakai painter dan tes kontras. */
    val FERN_GROUP_ALPHAS = floatArrayOf(0.13f, 0.11f, 0.09f)
    const val FERN_HALO_ALPHA = 0.06f
    const val NODE_ALPHA = 0.30f
    const val NODE_HALO_ALPHA = 0.14f
    /** Batch 1.4.4: alpha guratan gelap (tinta bayangan) di bawah garis ornamen kartu: ukir, bukan cat terang. */
    const val GROOVE_ALPHA = 0.70f

    /** Tangkai daun pakis: kurva kubik (x0, y0, x1, y1, x2, y2, x3, y3) dalam satuan sprite; dari sudut kanan-atas. */
    val SPINE = floatArrayOf(1.04f, -0.04f, 0.70f, 0.02f, 0.28f, 0.30f, 0.12f, 0.90f)

    /** Siluet cemara (u, v): u = pecahan setengah-lebar, v = pecahan tinggi dari ujung; kiri-bawah ke kanan-bawah. */
    val SPRUCE = floatArrayOf(
        -1.00f, 1.00f, -0.40f, 0.66f, -0.66f, 0.66f, -0.22f, 0.34f, -0.40f, 0.34f, 0.00f, 0.00f,
        0.40f, 0.34f, 0.22f, 0.34f, 0.66f, 0.66f, 0.40f, 0.66f, 1.00f, 1.00f
    )

    /** Simpul rasi bintang (x, y pecahan sprite, jari-jari dp) dan sisi (pasangan indeks simpul). */
    val CONSTELLATION_NODES = floatArrayOf(
        0.07f, 0.80f, 2.4f, 0.25f, 0.46f, 1.8f, 0.44f, 0.64f, 2.8f, 0.64f, 0.26f, 2.0f,
        0.84f, 0.40f, 2.4f, 0.95f, 0.08f, 1.6f, 0.40f, 0.94f, 1.4f
    )
    val CONSTELLATION_EDGES = intArrayOf(0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 2, 6)

    private val LEAF_PROFILE = floatArrayOf(
        0f, 0f, 0.30f, 0.24f, 0.75f, 0.20f, 1f, 0f, 0.75f, -0.20f, 0.30f, -0.24f
    )
    private const val FERN_PAIRS = 8
    private const val FERN_T_START = 0.10f
    private const val FERN_T_END = 0.90f
    private const val FERN_LEAF_LENGTH = 0.30f
    private const val FERN_LEAF_TAPER = 0.60f
    private const val FERN_SPREAD_BASE = 62f
    private const val FERN_SPREAD_TAPER = 24f
    private const val FERN_GROUP_1_FROM = 0.35f
    private const val FERN_GROUP_2_FROM = 0.65f
    private const val TREE_GAP_MIN = 0.7f
    private const val TREE_GAP_MAX = 1.3f
    private const val TREE_ASPECT = 0.24f
    private const val SPARKLE_WAIST = 0.22f
    private const val DEG_PER_RAD = 57.29578f
    private const val RAD_PER_DEG = 0.017453292f

    /** [count] butir acak (x 0..1, y [yMin]..[yMax], kecerahan 0..1); sama untuk [seed] yang sama. */
    fun scatter(count: Int, seed: Int, yMin: Float, yMax: Float): FloatArray {
        val rng = Lcg(seed)
        val out = FloatArray(count * 3)
        for (i in 0 until count) {
            out[i * 3] = rng.next()
            out[i * 3 + 1] = yMin + (yMax - yMin) * rng.next()
            out[i * 3 + 2] = rng.next()
        }
        return out
    }

    /**
     * Deretan cemara selebar [widthDp] (satuan dp): tiap pohon = (pusat x, tinggi, setengah lebar). Mulai satu jarak di
     * kiri layar dan berakhir satu jarak di kanan; jarak antar pohon [spacingDp] x 0,7..1,3; tinggi acak
     * [minHeightDp]..[maxHeightDp].
     */
    fun trees(widthDp: Float, spacingDp: Float, minHeightDp: Float, maxHeightDp: Float, seed: Int): FloatArray {
        val rng = Lcg(seed)
        val capacity = ((widthDp + 2f * spacingDp) / (spacingDp * TREE_GAP_MIN)).toInt() + 2
        val out = FloatArray(capacity * 3)
        var n = 0
        var x = -spacingDp
        while (x < widthDp + spacingDp && n < capacity) {
            val height = minHeightDp + (maxHeightDp - minHeightDp) * rng.next()
            out[n * 3] = x
            out[n * 3 + 1] = height
            out[n * 3 + 2] = height * TREE_ASPECT
            n++
            x += spacingDp * (TREE_GAP_MIN + (TREE_GAP_MAX - TREE_GAP_MIN) * rng.next())
        }
        return out.copyOf(n * 3)
    }

    /** Titik (x, y) pada tangkai di parameter [t] 0..1. */
    fun spinePoint(t: Float): FloatArray {
        val m = 1f - t
        val a = m * m * m
        val b = 3f * m * m * t
        val c = 3f * m * t * t
        val d = t * t * t
        return floatArrayOf(
            a * SPINE[0] + b * SPINE[2] + c * SPINE[4] + d * SPINE[6],
            a * SPINE[1] + b * SPINE[3] + c * SPINE[5] + d * SPINE[7]
        )
    }

    /** Arah singgung tangkai (derajat, sumbu y ke bawah) di parameter [t] 0..1. */
    fun spineAngleDeg(t: Float): Float {
        val m = 1f - t
        val a = 3f * m * m
        val b = 6f * m * t
        val c = 3f * t * t
        val dx = a * (SPINE[2] - SPINE[0]) + b * (SPINE[4] - SPINE[2]) + c * (SPINE[6] - SPINE[4])
        val dy = a * (SPINE[3] - SPINE[1]) + b * (SPINE[5] - SPINE[3]) + c * (SPINE[7] - SPINE[5])
        return atan2(dy, dx) * DEG_PER_RAD
    }

    /** Daun berpasangan di kiri-kanan tangkai: makin ke ujung makin pendek dan makin rapat ke tangkai. */
    fun fernLeaves(): List<FernLeaf> {
        val out = ArrayList<FernLeaf>(FERN_PAIRS * 2)
        for (i in 0 until FERN_PAIRS) {
            val t = FERN_T_START + (FERN_T_END - FERN_T_START) * i / (FERN_PAIRS - 1)
            val base = spinePoint(t)
            val tangent = spineAngleDeg(t)
            val spread = FERN_SPREAD_BASE - FERN_SPREAD_TAPER * t
            val length = FERN_LEAF_LENGTH * (1f - FERN_LEAF_TAPER * t)
            val group = when {
                t < FERN_GROUP_1_FROM -> 0
                t < FERN_GROUP_2_FROM -> 1
                else -> 2
            }
            out.add(FernLeaf(base[0], base[1], tangent - spread, length, group))
            out.add(FernLeaf(base[0], base[1], tangent + spread, length, group))
        }
        return out
    }

    /** Titik kendali satu daun (bentuk lensa): pangkal, c1, c2, ujung, c3, c4 (x, y berurutan; kembali ke pangkal). */
    fun leafControls(leaf: FernLeaf): FloatArray {
        val rad = leaf.angleDeg * RAD_PER_DEG
        val dx = cos(rad)
        val dy = sin(rad)
        val out = FloatArray(LEAF_PROFILE.size)
        for (i in LEAF_PROFILE.indices step 2) {
            val along = LEAF_PROFILE[i]
            val across = LEAF_PROFILE[i + 1]
            out[i] = leaf.baseX + (dx * along - dy * across) * leaf.length
            out[i + 1] = leaf.baseY + (dy * along + dx * across) * leaf.length
        }
        return out
    }

    /** Bintang empat sudut berpusat di ([cx], [cy]) berjari-jari [r]: delapan titik, berputar searah jarum jam. */
    fun sparkle(cx: Float, cy: Float, r: Float): FloatArray {
        val k = r * SPARKLE_WAIST
        return floatArrayOf(
            cx, cy - r, cx + k, cy - k, cx + r, cy, cx + k, cy + k,
            cx, cy + r, cx - k, cy + k, cx - r, cy, cx - k, cy - k
        )
    }
}

/** Dua sprite ornamen kartu (dibake sekali per kepadatan layar, dipakai bersama semua kartu). */
@Immutable
internal class ForestSprites(val fern: ImageBitmap, val constellation: ImageBitmap)

internal val LocalForestSprites = staticCompositionLocalOf<ForestSprites?> { null }

/** Dua warna: [color] beralpha [from] memudar ke transparan (RGB sama, tanpa pinggiran abu-abu). */
private fun fade(color: Color, from: Float): List<Color> = listOf(color.copy(alpha = from), color.copy(alpha = 0f))

private fun polygon(points: FloatArray): Path = Path().apply {
    moveTo(points[0], points[1])
    for (i in 2 until points.size step 2) lineTo(points[i], points[i + 1])
    close()
}

private fun Path.addSpruce(cx: Float, baseY: Float, height: Float, half: Float) {
    val profile = ForestGeometry.SPRUCE
    for (i in profile.indices step 2) {
        val x = cx + profile[i] * half
        val y = baseY - height + profile[i + 1] * height
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun Path.addLeaf(c: FloatArray, side: Float) {
    moveTo(c[0] * side, c[1] * side)
    cubicTo(c[2] * side, c[3] * side, c[4] * side, c[5] * side, c[6] * side, c[7] * side)
    cubicTo(c[8] * side, c[9] * side, c[10] * side, c[11] * side, c[0] * side, c[1] * side)
    close()
}

private const val FOREST_BAKE_SCALE = 0.5f
private const val FERN_DP = 112f
private const val LEAF_SHADE_SHARE = 0.6f // daun: bayangan lebih tipis dari garis (bidang isi, bukan goresan)
private const val CONSTELLATION_W_DP = 96f
private const val CONSTELLATION_H_DP = 60f
private const val STAR_COUNT = 46
private const val STAR_SEED = 7
private const val STAR_Y_MIN = 0.015f
private const val STAR_Y_MAX = 0.36f
private const val STAR_SPARKLE_FROM = 0.82f
private const val FIREFLY_COUNT = 14
private const val FIREFLY_SEED = 23
private const val MIST_REACH_DP = 70f
private const val MIST_ALPHA = 0.10f
private const val FERN_STEM_ALPHA = 0.30f

/** Penggambar ornamen ke `DrawScope` (latar penuh, dua sprite kartu). `u` = piksel per dp pada bitmap bake. */
internal object ForestPainter {
    // Batch 1.4.6: dulu `Ridge`; menutupi `Ridge` bersama (NeoBake.kt) di dalam objek ini = galat kompilasi.
    private class Treeline(
        val color: Color,
        val baseline: Float,
        val minDp: Float,
        val maxDp: Float,
        val spacingDp: Float,
        val seed: Int
    )

    private val ridges = listOf(
        Treeline(ForestPalette.RidgeFar, 0.835f, 46f, 78f, 21f, 11),
        Treeline(ForestPalette.RidgeMid, 0.915f, 66f, 108f, 29f, 23),
        Treeline(ForestPalette.RidgeNear, 1f, 92f, 150f, 39f, 37)
    )

    /** Latar penuh: langit, bintang, bulan sabit, tiga lapis hutan cemara berkabut, kunang-kunang. */
    fun backdrop(s: DrawScope, u: Float) {
        sky(s)
        stars(s, u)
        moon(s, u)
        ridge(s, u, ridges[0])
        ridge(s, u, ridges[1])
        fireflies(s, u)
        ridge(s, u, ridges[2])
    }

    private fun sky(s: DrawScope) = with(s) {
        val reach = size.maxDimension
        drawRect(Brush.verticalGradient(listOf(ForestPalette.SkyTop, ForestPalette.SkyMid, ForestPalette.GroundBottom)))
        drawRect(
            brush = Brush.radialGradient(
                colors = fade(ForestPalette.Ultramarine, 0.26f),
                center = Offset(size.width * 0.82f, size.height * 0.09f),
                radius = reach * 0.55f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = fade(ForestPalette.EmeraldMist, 0.13f),
                center = Offset(size.width * 0.12f, size.height * 0.66f),
                radius = reach * 0.6f
            )
        )
    }

    private fun stars(s: DrawScope, u: Float) = with(s) {
        val field = ForestGeometry.scatter(STAR_COUNT, STAR_SEED, STAR_Y_MIN, STAR_Y_MAX)
        for (i in field.indices step 3) {
            val bright = field[i + 2]
            val c = Offset(field[i] * size.width, field[i + 1] * size.height)
            drawCircle(
                ForestPalette.Moonlight.copy(alpha = 0.22f + 0.5f * bright),
                radius = (0.5f + 0.7f * bright) * u,
                center = c
            )
            if (bright > STAR_SPARKLE_FROM) {
                drawPath(
                    polygon(ForestGeometry.sparkle(c.x, c.y, 3.4f * u)),
                    ForestPalette.Moonlight.copy(alpha = 0.7f)
                )
            }
        }
    }

    private fun moon(s: DrawScope, u: Float) = with(s) {
        val c = Offset(size.width * 0.80f, size.height * 0.095f)
        val r = 21f * u
        drawCircle(
            brush = Brush.radialGradient(
                colors = fade(ForestPalette.UltramarineSoft, 0.34f),
                center = c,
                radius = r * 5.5f
            ),
            radius = r * 5.5f,
            center = c
        )
        val bite = Path().apply { addOval(Rect(center = c + Offset(r * 0.46f, -r * 0.2f), radius = r * 0.9f)) }
        clipPath(bite, clipOp = ClipOp.Difference) {
            drawCircle(ForestPalette.Moonlight.copy(alpha = 0.94f), radius = r, center = c)
        }
    }

    private fun ridge(s: DrawScope, u: Float, ridge: Treeline) = with(s) {
        val baseY = size.height * ridge.baseline
        val mistTop = baseY - MIST_REACH_DP * u
        drawRect(
            brush = Brush.verticalGradient(
                colors = fade(ForestPalette.EmeraldMist, MIST_ALPHA).reversed(),
                startY = mistTop,
                endY = baseY
            ),
            topLeft = Offset(0f, mistTop),
            size = Size(size.width, baseY - mistTop)
        )
        val trees = ForestGeometry.trees(size.width / u, ridge.spacingDp, ridge.minDp, ridge.maxDp, ridge.seed)
        val canopy = Path()
        for (i in trees.indices step 3) canopy.addSpruce(trees[i] * u, baseY, trees[i + 1] * u, trees[i + 2] * u)
        drawPath(canopy, ridge.color)
        drawRect(ridge.color, topLeft = Offset(0f, baseY), size = Size(size.width, size.height - baseY + 1f))
    }

    private fun fireflies(s: DrawScope, u: Float) = with(s) {
        val field = ForestGeometry.scatter(FIREFLY_COUNT, FIREFLY_SEED, 0.50f, 0.86f)
        for (i in field.indices step 3) {
            val c = Offset(field[i] * size.width, field[i + 1] * size.height)
            val glow = (3.2f + 3.2f * field[i + 2]) * u
            drawCircle(
                brush = Brush.radialGradient(
                    colors = fade(ForestPalette.EmeraldMist, 0.40f),
                    center = c,
                    radius = glow
                ),
                radius = glow,
                center = c
            )
            drawCircle(ForestPalette.EmeraldMist.copy(alpha = 0.85f), radius = 0.7f * u, center = c)
        }
    }

    private fun fernSprite(s: DrawScope, u: Float) = with(s) {
        val side = size.width
        val corner = Offset(side, 0f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = fade(ForestPalette.EmeraldLeaf, ForestGeometry.FERN_HALO_ALPHA),
                center = corner,
                radius = side * 0.95f
            ),
            radius = side * 0.95f,
            center = corner
        )
        val sp = ForestGeometry.SPINE
        val stem = Path().apply {
            moveTo(sp[0] * side, sp[1] * side)
            cubicTo(sp[2] * side, sp[3] * side, sp[4] * side, sp[5] * side, sp[6] * side, sp[7] * side)
        }
        drawRidges(
            listOf(Ridge(stem, 2.0f * u)),
            ForestInk.shadow, ForestGeometry.GROOVE_ALPHA, ForestPalette.PlateTop, u
        )
        drawPath(stem, ForestPalette.EmeraldMist.copy(alpha = FERN_STEM_ALPHA), style = Stroke(width = 1.1f * u))
        val leaves = ForestGeometry.fernLeaves()
        val shade = Path()
        leaves.forEach { shade.addLeaf(ForestGeometry.leafControls(it), side) }
        drawPath(shade, ForestInk.shadow.copy(alpha = ForestGeometry.GROOVE_ALPHA * LEAF_SHADE_SHARE))
        ForestGeometry.FERN_GROUP_ALPHAS.forEachIndexed { group, alpha ->
            val path = Path()
            leaves.filter { it.group == group }.forEach { path.addLeaf(ForestGeometry.leafControls(it), side) }
            drawPath(path, ForestPalette.EmeraldLeaf.copy(alpha = alpha))
        }
        for (t in floatArrayOf(0.74f, 0.86f, 0.96f)) {
            val p = ForestGeometry.spinePoint(t)
            drawCircle(
                ForestPalette.UltramarineSpark.copy(alpha = 0.55f),
                radius = 1.5f * u,
                center = Offset(p[0] * side - 2.5f * u, p[1] * side + 1f * u)
            )
        }
    }

    private fun constellationSprite(s: DrawScope, u: Float) = with(s) {
        val nodes = ForestGeometry.CONSTELLATION_NODES
        val edges = ForestGeometry.CONSTELLATION_EDGES
        val links = (0 until edges.size / 2).map { k ->
            val a = edges[2 * k] * 3
            val b = edges[2 * k + 1] * 3
            Offset(nodes[a] * size.width, nodes[a + 1] * size.height) to
                Offset(nodes[b] * size.width, nodes[b + 1] * size.height)
        }
        drawRidges(
            links.map { (from, to) -> ridgeLine(from, to, 1.6f * u) },
            ForestInk.shadow, ForestGeometry.GROOVE_ALPHA, ForestPalette.PlateTop, u
        )
        for ((from, to) in links) {
            drawLine(
                color = ForestPalette.UltramarineSpark.copy(alpha = 0.20f),
                start = from,
                end = to,
                strokeWidth = 0.9f * u
            )
        }
        for (n in nodes.indices step 3) {
            val c = Offset(nodes[n] * size.width, nodes[n + 1] * size.height)
            val r = nodes[n + 2] * u
            drawCircle(
                ForestPalette.UltramarineSpark.copy(alpha = ForestGeometry.NODE_HALO_ALPHA),
                radius = r * 2.6f,
                center = c
            )
            drawPath(
                polygon(ForestGeometry.sparkle(c.x, c.y, r * 2.2f)),
                ForestPalette.UltramarineSpark.copy(alpha = ForestGeometry.NODE_ALPHA)
            )
        }
    }

    /** Membake dua sprite kartu pada kepadatan [density] (utas pemanggil; kecil: puluhan KB). */
    fun bakeSprites(density: Density): ForestSprites {
        val u = density.density
        val fern = bakeNeoBitmap((FERN_DP * u).roundToInt(), (FERN_DP * u).roundToInt(), 0, density) {
            fernSprite(this, u)
        }
        val constellation = bakeNeoBitmap(
            (CONSTELLATION_W_DP * u).roundToInt(),
            (CONSTELLATION_H_DP * u).roundToInt(),
            0,
            density
        ) { constellationSprite(this, u) }
        return ForestSprites(fern, constellation)
    }
}

/** Sprite kartu untuk tema Forest (null di tema lain); dibake ulang hanya saat kepadatan layar atau tema berganti. */
@Composable
internal fun rememberForestSprites(active: Boolean): ForestSprites? {
    val density = LocalDensity.current
    return remember(active, density.density) { if (active) ForestPainter.bakeSprites(density) else null }
}

/**
 * Latar Midnight Forest: digambar SEKALI ke bitmap setengah resolusi (dibangun ulang hanya bila ukuran berubah), lalu
 * 1 `drawImage` per frame. Setengah resolusi cukup: siluet berkabut, gradien mulus.
 */
internal fun Modifier.forestBackdrop(): Modifier = this.drawWithCache {
    val bw = (size.width * FOREST_BAKE_SCALE).roundToInt().coerceAtLeast(1)
    val bh = (size.height * FOREST_BAKE_SCALE).roundToInt().coerceAtLeast(1)
    val px = density * FOREST_BAKE_SCALE
    val bitmap = bakeNeoBitmap(bw, bh, 0, this) { ForestPainter.backdrop(this, px) }
    val target = IntSize(size.width.roundToInt(), size.height.roundToInt())
    onDrawBehind { drawImage(bitmap, dstSize = target) }
}

/** Garis tepi atas bilah bawah: zamrud ke ultramarine, memudar di kedua ujung. */
internal fun Modifier.forestTopEdge(): Modifier = this.drawWithContent {
    drawContent()
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(
                ForestPalette.Emerald.copy(alpha = 0.10f),
                ForestPalette.Emerald.copy(alpha = 0.55f),
                ForestPalette.UltramarineSoft.copy(alpha = 0.55f),
                ForestPalette.UltramarineSoft.copy(alpha = 0.10f)
            )
        ),
        start = Offset.Zero,
        end = Offset(size.width, 0f),
        strokeWidth = 2f
    )
}

private val ForestRadius = 26.dp
private val ForestFrameInset = 6.dp
private val ForestFrameWidth = 0.75.dp
private val ForestCardFill = NeoFill(ForestPalette.PlateTop, ForestPalette.PlateBottom, ForestInk)

/**
 * Ornamen kartu Forest di atas pelat timbul: daun pakis (kanan-atas), rasi bintang (kiri-bawah), dan bingkai dalam
 * hairline. Dipasang SESUDAH `clip` bentuk kartu, jadi sprite yang menjorok keluar sudut terpotong rapi. Statis.
 */
private fun Modifier.forestOrnaments(sprites: ForestSprites?): Modifier = this.drawWithCache {
    val w = size.width
    val h = size.height
    val inset = ForestFrameInset.toPx()
    val frameSize = Size(w - 2f * inset, h - 2f * inset)
    val frameRadius = CornerRadius((ForestRadius.toPx() - inset).coerceAtLeast(0f))
    val frameColor = ForestPalette.Emerald.copy(alpha = 0.14f)
    val frameStroke = Stroke(width = ForestFrameWidth.toPx())
    onDrawBehind {
        sprites?.let {
            drawImage(it.fern, Offset(w - it.fern.width, 0f))
            drawImage(it.constellation, Offset(0f, h - it.constellation.height))
        }
        drawRoundRect(
            color = frameColor,
            topLeft = Offset(inset, inset),
            size = frameSize,
            cornerRadius = frameRadius,
            style = frameStroke
        )
    }
}

/**
 * Pengganti [GlassCard] untuk tema Forest: pelat TIMBUL Neumorphism (bayangan ambient + kontak, isi cembung, bevel
 * cahaya kiri-atas; mesin `neoSurface` + bake yang sama dgn tema Neo) dengan tinta hijau-hitam, lalu ornamen daun
 * pakis, rasi bintang, dan bingkai ganda. Parameter & isi `ColumnScope` identik dgn [GlassCard].
 */
@Composable
internal fun ForestCard(
    modifier: Modifier = Modifier,
    animateSize: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val sprites = LocalForestSprites.current
    val decoration = remember {
        Modifier
            .graphicsLayer { clip = false }
            .neoSurface(ForestRadius, NeoLevel.CARD, ForestCardFill, ForestCardFill) { 0f }
    }
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .then(decoration)
                .clip(RoundedCornerShape(ForestRadius))
                .forestOrnaments(sprites)
                .then(
                    if (animateSize) {
                        Modifier.animateContentSize(animationSpec = tween(durationMillis = LagMotion.CONTENT_MS))
                    } else {
                        Modifier
                    }
                ),
            content = content
        )
    }
}
