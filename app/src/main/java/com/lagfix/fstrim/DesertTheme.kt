@file:Suppress("MagicNumber") // file token: angka literal (warna/dp/alpha/geometri ornamen) memang tempatnya di sini

package com.lagfix.fstrim

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Batch 1.3.5: tema ke-4 "Desert Titanium" (DARK ONLY), dipilih di Pengaturan > Tampilan. Badan = titanium pasir
// (pelat abu-hangat, teks gading-pasir, ornamen warna bukit pasir); AKSEN DINGIN = es (primer, biru-es) dan baja-es
// (tersier); pasir hangat jadi sekunder. Langit malam gurun (hitam kebiruan) turun ke tiga lapis bukit pasir berpita
// riak angin, dengan "bulan" berupa piringan jam titanium bergaris es. Kartu = pelat titanium timbul (mesin Neo +
// bake yang sama dgn Neo/Forest, tinta bayangan netral dan pantulan putih-dingin), bingkai ganda hairline (es +
// pasir), kilau sisi atas, kontur bukit pasir di sudut kanan-atas dan skala ukur berpenanda es di kiri-bawah,
// masing-masing dengan satu baut berlubang segi enam.
//
// Semua ornamen STATIS dan murah (pola sama dgn Forest): latar digambar SEKALI ke bitmap setengah resolusi (1
// `drawImage` per frame); kontur+baut dan skala+baut dibake SEKALI per kepadatan layar menjadi dua sprite kecil yang
// dipakai bersama semua kartu. Tanpa blur/shader/animasi abadi/dependency/font baru. Geometri ornamen = fungsi murni
// (`DesertGeometry`, deterministik, diuji unit); `DesertPainter` hanya menggambarnya.
//
// Batch 1.3.7 (laporan user: "tema nya agak mid"): akar = tiga warna tombol tak sekeluarga (teal kusam, cokelat,
// abu) di atas pelat abu-abu yg nyaris sama gelap dgn langit. Perbaikan nilai warna saja (mesin/ornamen TAK berubah):
// tombol utama = es TERANG berteks gelap (satu aksen tegas), tonal = pasir-titanium lebih hangat/terang, langit lebih
// dalam & kebiruan, pelat sedikit lebih hangat dan terang (kontras pelat-langit 1,57 -> 1,78), chip/switch senada.
//
// Kontras (WCAG 2.x, dijaga DesertThemeTest): teks di atas pelat terterang >= 4.5, termasuk skenario terburuk saat
// teks menimpa dua kelompok kontur terkuat, baut, atau tanda skala (warna ornamen = Dune, alpha <= 0,20).
internal object DesertPalette {
    val SkyTop = Color(0xFF060A12)
    val SkyMid = Color(0xFF0D131B)
    val GroundBottom = Color(0xFF261B10)
    val PlateTop = Color(0xFF433F38)
    val PlateBottom = Color(0xFF32363C)
    val Ice = Color(0xFF7CD3F0)
    val Frost = Color(0xFFDCEBF2)
    val Steel = Color(0xFF9FC1D3)
    val Sand = Color(0xFFD8C2A0)
    val Dune = Color(0xFF8C8577)
    val Ivory = Color(0xFFF1E8D8)
    val IvoryMuted = Color(0xFFCDC2AF)
    val Success = Color(0xFF7EDDB8)
    val Warning = Color(0xFFF0C070)
    val NavBar = Color(0xCC0D1115)
    val RidgeFar = Color(0xFF22252A)
    val RidgeMid = Color(0xFF2A241C)
    val RidgeNear = Color(0xFF18130E)
}

internal val desertScheme = darkColorScheme(
    primary = DesertPalette.Ice,
    onPrimary = Color(0xFF00303E),
    primaryContainer = Color(0xFF0E4A5E),
    onPrimaryContainer = Color(0xFFC9EEFB),
    inversePrimary = Color(0xFF0B6B88),
    secondary = DesertPalette.Sand,
    onSecondary = Color(0xFF33280F),
    secondaryContainer = Color(0xFF5A4B30),
    onSecondaryContainer = Color(0xFFF3E4C8),
    tertiary = DesertPalette.Steel,
    onTertiary = Color(0xFF0B2530),
    tertiaryContainer = Color(0xFF2B4A58),
    onTertiaryContainer = Color(0xFFD2EAF4),
    background = DesertPalette.SkyMid,
    onBackground = DesertPalette.Ivory,
    surface = Color(0xFF1C1F23),
    onSurface = DesertPalette.Ivory,
    surfaceVariant = Color(0xFF2E3237),
    onSurfaceVariant = DesertPalette.IvoryMuted,
    inverseSurface = Color(0xFFE9E0D0), // snackbar = pelat gading; teks 11,5:1, aksi 4,6:1
    inverseOnSurface = Color(0xFF2A2620),
    error = Color(0xFFFF9E9A),
    onError = Color(0xFF4A0A0A),
    errorContainer = Color(0xFF6B1F22),
    onErrorContainer = Color(0xFFFFDAD8),
    outline = Color(0xFFA39D8F),
    outlineVariant = Color(0xFF4A4C50),
    surfaceDim = Color(0xFF101315),
    surfaceBright = Color(0xFF3A3E43),
    surfaceContainerLowest = Color(0xFF0F1214),
    surfaceContainerLow = Color(0xFF181B1F),
    surfaceContainer = Color(0xFF1C1F23),
    surfaceContainerHigh = Color(0xFF262A2E),
    surfaceContainerHighest = Color(0xFF30343A)
)

internal val desertStatusColors = StatusColors(success = DesertPalette.Success, warning = DesertPalette.Warning)

/** Tinta relief Desert Titanium: bayangan hitam netral-dingin, pantulan cahaya putih-es dari kiri-atas. */
internal val DesertInk = NeoInk(
    shadow = Color(0xFF050607),
    inset = Color(0xFF040506),
    light = Color(0xFFEAF6FF)
)

/**
 * Kulit komponen Desert Titanium di atas mesin Neo: tombol utama biru-es (aksen dingin), tonal pasir-titanium, chip &
 * switch senada. Kontras teks dijaga DesertThemeTest (>= 4.5 di ujung terterang gradien isi).
 */
internal val DesertSkin = NeoSkin(
    primary = NeoVariant(
        raised = NeoFill(Color(0xFF8EDCF4), Color(0xFF63C4E4), DesertInk),
        sunk = NeoFill(Color(0xFF4BA9C8), Color(0xFF55B4D4), DesertInk),
        text = Color(0xFF04222C)
    ),
    tonal = NeoVariant(
        raised = NeoFill(Color(0xFF6E604A), Color(0xFF574C3B), DesertInk),
        sunk = NeoFill(Color(0xFF3A3328), Color(0xFF41392C), DesertInk),
        text = Color(0xFFFAF0DC)
    ),
    chip = NeoVariant(
        raised = NeoFill(Color(0xFF3E4144), Color(0xFF31373C), DesertInk),
        sunk = NeoFill(Color(0xFF181B1E), Color(0xFF202427), DesertInk),
        text = DesertPalette.IvoryMuted,
        accent = DesertPalette.Ice
    ),
    disabled = NeoFill(Color(0xFF35373A), Color(0xFF2D3033), DesertInk),
    switch = NeoSwitchSkin(
        trackOn = NeoFill(Color(0xFF0C3D4F), Color(0xFF17607A), DesertInk),
        trackOff = NeoFill(Color(0xFF171A1D), Color(0xFF1D2125), DesertInk),
        knobOn = NeoFill(Color(0xFFD6F4FC), Color(0xFF8FD8EF), DesertInk),
        knobOff = NeoFill(Color(0xFFA39D8F), Color(0xFF8E887A), DesertInk)
    )
)

/** Bentuk "mesin presisi": sudut rapat (6-26 dp), tanpa asimetri. */
internal val desertShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

// Tipografi: judul = sans sistem semibold dengan jarak huruf sedikit renggang (kesan ukiran); isi/label tetap default
// M3 (ukuran & jarak identik, jadi pembungkusan baris tak berubah).
private fun TextStyle.engraved(weight: FontWeight): TextStyle = copy(fontWeight = weight, letterSpacing = 0.3.sp)

private val desertBaseTypography = Typography()
internal val desertTypography = desertBaseTypography.copy(
    headlineMedium = desertBaseTypography.headlineMedium.engraved(FontWeight.Medium),
    headlineSmall = desertBaseTypography.headlineSmall.engraved(FontWeight.Medium),
    titleLarge = desertBaseTypography.titleLarge.engraved(FontWeight.SemiBold),
    titleMedium = desertBaseTypography.titleMedium.engraved(FontWeight.SemiBold)
)

private const val HASH_A = 374761393
private const val HASH_B = 668265263
private const val HASH_C = 1274126177
private const val HASH_SHIFT_A = 13
private const val HASH_SHIFT_B = 16
private const val HASH_MASK = 0xFFFFFF
private const val HASH_RANGE = 16777216f

/** Hash bilangan bulat -> 0..1 (deterministik, tanpa keadaan/`java.util.Random`): ornamen sama tiap pemasangan. */
private fun hash01(seed: Int, i: Int): Float {
    var h = seed * HASH_A + i * HASH_B
    h = (h xor (h ushr HASH_SHIFT_A)) * HASH_C
    h = h xor (h ushr HASH_SHIFT_B)
    return (h and HASH_MASK) / HASH_RANGE
}

/** Satu lapis bukit pasir: garis dasar (pecahan tinggi layar), amplitudo/panjang gelombang (dp), fase, kemiringan. */
internal class DuneLayer(
    val baseline: Float,
    val amplitudeDp: Float,
    val wavelengthDp: Float,
    val phase: Float,
    val skew: Float
)

private const val TWO_PI = 6.2831855f
private const val RAD_PER_DEG = 0.017453292f
private const val CREST_MAIN = 0.7f
private const val CREST_DETAIL = 0.3f
private const val CREST_DETAIL_FREQ = 2.3f
private const val CREST_DETAIL_PHASE = 1.7f
private const val CREST_DETAIL_SKEW = 0.5f
private const val CONTOUR_R0 = 0.20f
private const val CONTOUR_DR = 0.10f
private const val CONTOUR_RIPPLE = 0.018f
private const val CONTOUR_RIPPLE_GROWTH = 0.2f
private const val CONTOUR_WAVES = 2.5f
private const val CONTOUR_PHASE = 0.9f
private const val CONTOUR_ARC_START_DEG = 90f
private const val CONTOUR_ARC_END_DEG = 180f
private const val CONTOUR_GROUP_0_UNTIL = 2
private const val CONTOUR_GROUP_1_UNTIL = 5
private const val TICK_MINOR_HEIGHT = 0.5f
private const val HEX_POINTS = 6
private const val HEX_STEP_DEG = 60f
private const val DIAL_MAJOR_EVERY = 6
private const val DIAL_MAJOR_EXTRA = 0.6f

/**
 * Geometri ornamen Desert Titanium, MURNI (tanpa Compose; deterministik; diuji unit). Larik datar: `scatter` = tiga
 * bilangan per butir, `duneProfile`/`contour`/`rulerTicks` = pasangan (x, y), `hexagon` = enam titik (12 bilangan),
 * `diamond` = empat titik (8 bilangan), `dialTicks` = empat bilangan per garis (x1, y1, x2, y2; satuan jari-jari).
 */
internal object DesertGeometry {
    /** Alpha kelompok kontur (dalam, tengah, luar); warna Dune. Dipakai painter dan tes kontras. */
    val CONTOUR_ALPHAS = floatArrayOf(0.10f, 0.08f, 0.06f)
    const val ACCENT_ALPHA = 0.30f
    const val BOLT_ALPHA = 0.20f
    const val TICK_MAJOR_ALPHA = 0.20f
    const val TICK_MINOR_ALPHA = 0.13f
    /** Batch 1.4.4: alpha guratan gelap (tinta bayangan) di bawah garis ornamen kartu: ukir, bukan cat terang. */
    const val GROOVE_ALPHA = 0.70f
    const val CONTOUR_COUNT = 7
    const val CONTOUR_ACCENT_INDEX = 3

    /** Kedalaman (dp) garis riak angin di bawah puncak bukit pasir. */
    val RIPPLE_DEPTHS_DP = floatArrayOf(10f, 21f, 34f)

    /** Tiga lapis bukit pasir, jauh ke dekat (garis dasar & amplitudo naik). */
    val DUNES = listOf(
        DuneLayer(0.78f, 34f, 250f, 0.10f, 0.55f),
        DuneLayer(0.86f, 46f, 330f, 0.55f, 0.65f),
        DuneLayer(0.93f, 58f, 410f, 0.25f, 0.75f)
    )

    /** [count] butir acak (x 0..1, y [yMin]..[yMax], kecerahan 0..1); sama untuk [seed] yang sama. */
    fun scatter(count: Int, seed: Int, yMin: Float, yMax: Float): FloatArray {
        val out = FloatArray(count * 3)
        for (i in 0 until count) {
            out[i * 3] = hash01(seed, i * 3)
            out[i * 3 + 1] = yMin + (yMax - yMin) * hash01(seed, i * 3 + 1)
            out[i * 3 + 2] = hash01(seed, i * 3 + 2)
        }
        return out
    }

    /**
     * Tinggi puncak (dp, positif = ke atas) lapis [layer] di posisi [xDp]: dua sinus miring (kemiringan = sisi
     * licin curam di satu sisi, landai di sisi lain); selalu dalam -amplitudo..+amplitudo.
     */
    fun duneCrest(layer: DuneLayer, xDp: Float): Float {
        val t = xDp / layer.wavelengthDp + layer.phase
        val main = sin(TWO_PI * t + layer.skew * sin(TWO_PI * t))
        val v = t * CREST_DETAIL_FREQ + layer.phase * CREST_DETAIL_PHASE
        val detail = sin(TWO_PI * v + layer.skew * CREST_DETAIL_SKEW * sin(TWO_PI * v))
        return layer.amplitudeDp * (CREST_MAIN * main + CREST_DETAIL * detail)
    }

    /** Profil puncak (x dp, tinggi dp) tiap [stepDp] dari 0 sampai melewati [widthDp]. */
    fun duneProfile(layer: DuneLayer, widthDp: Float, stepDp: Float): FloatArray {
        val count = ceil(widthDp / stepDp).toInt() + 1
        val out = FloatArray(count * 2)
        for (i in 0 until count) {
            val x = i * stepDp
            out[i * 2] = x
            out[i * 2 + 1] = duneCrest(layer, x)
        }
        return out
    }

    /**
     * Kontur ke-[index] (0 terdalam) sebagai [samples]+1 titik (x, y; satuan sprite 0..1): busur bergelombang
     * sepanjang seperempat lingkaran yang berpusat di sudut kanan-atas sprite (1, 0), seperti garis kontur peta.
     */
    fun contour(index: Int, samples: Int): FloatArray {
        val out = FloatArray((samples + 1) * 2)
        val radius = CONTOUR_R0 + CONTOUR_DR * index
        val ripple = CONTOUR_RIPPLE * (1f + CONTOUR_RIPPLE_GROWTH * index)
        for (i in 0..samples) {
            val f = i.toFloat() / samples
            val theta = (CONTOUR_ARC_START_DEG + (CONTOUR_ARC_END_DEG - CONTOUR_ARC_START_DEG) * f) * RAD_PER_DEG
            val r = radius + ripple * sin(f * CONTOUR_WAVES * TWO_PI + index * CONTOUR_PHASE)
            out[i * 2] = 1f + r * cos(theta)
            out[i * 2 + 1] = r * sin(theta)
        }
        return out
    }

    /** Kelompok alpha (0..2 = indeks [CONTOUR_ALPHAS]) untuk kontur ke-[index]. */
    fun contourGroup(index: Int): Int = when {
        index < CONTOUR_GROUP_0_UNTIL -> 0
        index < CONTOUR_GROUP_1_UNTIL -> 1
        else -> 2
    }

    /** Tanda skala tiap [stepDp] sepanjang [lengthDp]: (x dp, tinggi relatif); tiap [majorEvery] = 1, lainnya 0,5. */
    fun rulerTicks(lengthDp: Float, stepDp: Float, majorEvery: Int): FloatArray {
        val count = (lengthDp / stepDp).toInt() + 1
        val out = FloatArray(count * 2)
        for (i in 0 until count) {
            out[i * 2] = i * stepDp
            out[i * 2 + 1] = if (i % majorEvery == 0) 1f else TICK_MINOR_HEIGHT
        }
        return out
    }

    /** Segi enam beraturan berpusat di ([cx], [cy]) berjari-jari [r]: enam titik berurutan (lubang kunci baut). */
    fun hexagon(cx: Float, cy: Float, r: Float): FloatArray {
        val out = FloatArray(HEX_POINTS * 2)
        for (i in 0 until HEX_POINTS) {
            val a = HEX_STEP_DEG * i * RAD_PER_DEG
            out[i * 2] = cx + r * cos(a)
            out[i * 2 + 1] = cy + r * sin(a)
        }
        return out
    }

    /** Belah ketupat berpusat di ([cx], [cy]) berjari-jari [r]: atas, kanan, bawah, kiri (penanda es, bintang). */
    fun diamond(cx: Float, cy: Float, r: Float): FloatArray =
        floatArrayOf(cx, cy - r, cx + r, cy, cx, cy + r, cx - r, cy)

    /**
     * Garis skala melingkar piringan jam: [count] garis, masing-masing dari [inner] ke [outer] (satuan jari-jari);
     * tiap [DIAL_MAJOR_EVERY] garis dipanjangkan ke dalam.
     */
    fun dialTicks(count: Int, inner: Float, outer: Float): FloatArray {
        val out = FloatArray(count * 4)
        for (i in 0 until count) {
            val a = TWO_PI * i / count
            val from = if (i % DIAL_MAJOR_EVERY == 0) inner - (outer - inner) * DIAL_MAJOR_EXTRA else inner
            out[i * 4] = cos(a) * from
            out[i * 4 + 1] = sin(a) * from
            out[i * 4 + 2] = cos(a) * outer
            out[i * 4 + 3] = sin(a) * outer
        }
        return out
    }
}

/** Dua sprite ornamen kartu (dibake sekali per kepadatan layar, dipakai bersama semua kartu). */
@Immutable
internal class DesertSprites(val dune: ImageBitmap, val gauge: ImageBitmap)

internal val LocalDesertSprites = staticCompositionLocalOf<DesertSprites?> { null }

/** Dua warna: [color] beralpha [from] memudar ke transparan (RGB sama, tanpa pinggiran abu-abu). */
private fun fade(color: Color, from: Float): List<Color> = listOf(color.copy(alpha = from), color.copy(alpha = 0f))

private fun polygon(points: FloatArray): Path = Path().apply {
    moveTo(points[0], points[1])
    for (i in 2 until points.size step 2) lineTo(points[i], points[i + 1])
    close()
}

private fun polyline(points: FloatArray, scale: Float): Path = Path().apply {
    moveTo(points[0] * scale, points[1] * scale)
    for (i in 2 until points.size step 2) lineTo(points[i] * scale, points[i + 1] * scale)
}

private const val DESERT_BAKE_SCALE = 0.5f
private const val DUNE_SPRITE_DP = 112f
private const val GAUGE_W_DP = 104f
private const val GAUGE_H_DP = 36f
private const val GAUGE_X_DP = 24f
private const val GAUGE_LENGTH_DP = 72f
private const val GAUGE_STEP_DP = 4f
private const val GAUGE_MAJOR_EVERY = 5
private const val GAUGE_MARK_TICK = 10
private const val GAUGE_BASE_DP = 8f
private const val GAUGE_MAJOR_DP = 8f
private const val BOLT_INSET_DP = 11f
private const val BOLT_RADIUS_DP = 4.5f
private const val BOLT_SOCKET_SCALE = 0.5f
private const val BOLT_SOCKET_ALPHA = 0.55f
private const val CONTOUR_SAMPLES = 24
private const val STAR_COUNT = 40
private const val STAR_SEED = 11
private const val STAR_Y_MIN = 0.015f
private const val STAR_Y_MAX = 0.40f
private const val STAR_DIAMOND_FROM = 0.86f
private const val DIAL_DP = 24f
private const val DIAL_TICKS = 24
private const val DIAL_INNER = 1.12f
private const val DIAL_OUTER = 1.28f
private const val DUNE_STEP_DP = 6f
private const val RIPPLE_ALPHA = 0.10f
private const val RIPPLE_SHIFT_DP = 9f
private const val RIM_ICE_ALPHA = 0.26f
private const val RIM_SAND_ALPHA = 0.12f

/** Penggambar ornamen ke `DrawScope` (latar penuh, dua sprite kartu). `u` = piksel per dp pada bitmap bake. */
internal object DesertPainter {
    private val ridgeColors = listOf(DesertPalette.RidgeFar, DesertPalette.RidgeMid, DesertPalette.RidgeNear)

    /** Latar penuh: langit, bintang, piringan jam es, tiga lapis bukit pasir berpita riak angin. */
    fun backdrop(s: DrawScope, u: Float) {
        sky(s)
        stars(s, u)
        dial(s, u)
        for (index in DesertGeometry.DUNES.indices) dune(s, u, index)
    }

    private fun sky(s: DrawScope) = with(s) {
        val reach = size.maxDimension
        drawRect(Brush.verticalGradient(listOf(DesertPalette.SkyTop, DesertPalette.SkyMid, DesertPalette.GroundBottom)))
        drawRect(
            brush = Brush.radialGradient(
                colors = fade(DesertPalette.Ice, 0.18f),
                center = Offset(size.width * 0.80f, size.height * 0.10f),
                radius = reach * 0.55f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = fade(DesertPalette.Sand, 0.10f),
                center = Offset(size.width * 0.14f, size.height * 0.92f),
                radius = reach * 0.65f
            )
        )
    }

    private fun stars(s: DrawScope, u: Float) = with(s) {
        val field = DesertGeometry.scatter(STAR_COUNT, STAR_SEED, STAR_Y_MIN, STAR_Y_MAX)
        for (i in field.indices step 3) {
            val bright = field[i + 2]
            val c = Offset(field[i] * size.width, field[i + 1] * size.height)
            drawCircle(
                DesertPalette.Frost.copy(alpha = 0.18f + 0.45f * bright),
                radius = (0.45f + 0.6f * bright) * u,
                center = c
            )
            if (bright > STAR_DIAMOND_FROM) {
                drawPath(polygon(DesertGeometry.diamond(c.x, c.y, 3f * u)), DesertPalette.Ice.copy(alpha = 0.55f))
            }
        }
    }

    private fun dial(s: DrawScope, u: Float) = with(s) {
        val c = Offset(size.width * 0.80f, size.height * 0.10f)
        val r = DIAL_DP * u
        drawCircle(
            brush = Brush.radialGradient(colors = fade(DesertPalette.Ice, 0.30f), center = c, radius = r * 5f),
            radius = r * 5f,
            center = c
        )
        drawCircle(DesertPalette.Frost.copy(alpha = 0.10f), radius = r, center = c)
        drawCircle(DesertPalette.Frost.copy(alpha = 0.70f), radius = r, center = c, style = Stroke(width = 1.2f * u))
        drawCircle(
            DesertPalette.Ice.copy(alpha = 0.45f),
            radius = r * 0.72f,
            center = c,
            style = Stroke(width = 0.8f * u)
        )
        val ticks = DesertGeometry.dialTicks(DIAL_TICKS, DIAL_INNER, DIAL_OUTER)
        for (i in ticks.indices step 4) {
            drawLine(
                color = DesertPalette.Frost.copy(alpha = 0.55f),
                start = Offset(c.x + ticks[i] * r, c.y + ticks[i + 1] * r),
                end = Offset(c.x + ticks[i + 2] * r, c.y + ticks[i + 3] * r),
                strokeWidth = 0.9f * u
            )
        }
    }

    private fun dune(s: DrawScope, u: Float, index: Int) = with(s) {
        val spec = DesertGeometry.DUNES[index]
        val baseY = size.height * spec.baseline
        val profile = DesertGeometry.duneProfile(spec, size.width / u, DUNE_STEP_DP)
        val crest = Path()
        val body = Path()
        for (i in profile.indices step 2) {
            val x = profile[i] * u
            val y = baseY - profile[i + 1] * u
            if (i == 0) {
                crest.moveTo(x, y)
                body.moveTo(x, y)
            } else {
                crest.lineTo(x, y)
                body.lineTo(x, y)
            }
        }
        body.lineTo(profile[profile.size - 2] * u, size.height)
        body.lineTo(0f, size.height)
        body.close()
        drawPath(body, ridgeColors[index])
        for (depth in DesertGeometry.RIPPLE_DEPTHS_DP) {
            val ripple = Path()
            for (i in profile.indices step 2) {
                val x = profile[i] * u
                val up = DesertGeometry.duneCrest(spec, profile[i] + depth * RIPPLE_SHIFT_DP / DUNE_STEP_DP)
                val y = baseY - up * u + depth * u
                if (i == 0) ripple.moveTo(x, y) else ripple.lineTo(x, y)
            }
            drawPath(ripple, DesertPalette.Dune.copy(alpha = RIPPLE_ALPHA), style = Stroke(width = 0.8f * u))
        }
        val rim = if (index == 0) {
            DesertPalette.Ice.copy(alpha = RIM_ICE_ALPHA)
        } else {
            DesertPalette.Sand.copy(alpha = RIM_SAND_ALPHA)
        }
        drawPath(crest, rim, style = Stroke(width = 1.1f * u))
    }

    /** Baut berlubang segi enam di pusat [c]: kepala (warna Dune), cincin tepi, lubang kunci gelap. */
    private fun bolt(s: DrawScope, c: Offset, u: Float) = with(s) {
        val r = BOLT_RADIUS_DP * u
        drawCircle(DesertPalette.Dune.copy(alpha = DesertGeometry.BOLT_ALPHA), radius = r, center = c)
        drawCircle(
            DesertPalette.Dune.copy(alpha = DesertGeometry.BOLT_ALPHA),
            radius = r,
            center = c,
            style = Stroke(width = 0.8f * u)
        )
        drawPath(
            polygon(DesertGeometry.hexagon(c.x, c.y, r * BOLT_SOCKET_SCALE)),
            DesertInk.shadow.copy(alpha = BOLT_SOCKET_ALPHA)
        )
    }

    private fun duneSprite(s: DrawScope, u: Float) = with(s) {
        val side = size.width
        val contours = (0 until DesertGeometry.CONTOUR_COUNT).map {
            polyline(DesertGeometry.contour(it, CONTOUR_SAMPLES), side)
        }
        drawRidges(
            contours.map { Ridge(it, 2.0f * u) },
            DesertInk.shadow, DesertGeometry.GROOVE_ALPHA, DesertPalette.PlateTop, u
        )
        contours.forEachIndexed { index, contour ->
            val alpha = DesertGeometry.CONTOUR_ALPHAS[DesertGeometry.contourGroup(index)]
            drawPath(contour, DesertPalette.Dune.copy(alpha = alpha), style = Stroke(width = 0.9f * u))
        }
        val accent = DesertGeometry.contour(DesertGeometry.CONTOUR_ACCENT_INDEX, CONTOUR_SAMPLES)
        drawPath(
            polyline(accent, side),
            DesertPalette.Ice.copy(alpha = DesertGeometry.ACCENT_ALPHA),
            style = Stroke(width = 1.2f * u)
        )
        val mid = CONTOUR_SAMPLES / 2 * 2
        drawPath(
            polygon(DesertGeometry.diamond(accent[mid] * side, accent[mid + 1] * side, 2.6f * u)),
            DesertPalette.Ice.copy(alpha = DesertGeometry.ACCENT_ALPHA + 0.25f)
        )
        bolt(s, Offset(side - BOLT_INSET_DP * u, BOLT_INSET_DP * u), u)
    }

    private fun gaugeSprite(s: DrawScope, u: Float) = with(s) {
        val ticks = DesertGeometry.rulerTicks(GAUGE_LENGTH_DP, GAUGE_STEP_DP, GAUGE_MAJOR_EVERY)
        val baseY = size.height - GAUGE_BASE_DP * u
        val marks = (0 until ticks.size / 2).map { k ->
            val x = (GAUGE_X_DP + ticks[2 * k]) * u
            ridgeLine(Offset(x, baseY), Offset(x, baseY - GAUGE_MAJOR_DP * ticks[2 * k + 1] * u), 1.25f * u)
        }
        drawRidges(marks, DesertInk.shadow, DesertGeometry.GROOVE_ALPHA, DesertPalette.PlateTop, u)
        for (i in ticks.indices step 2) {
            val major = ticks[i + 1] >= 1f
            val x = (GAUGE_X_DP + ticks[i]) * u
            drawLine(
                color = DesertPalette.Dune.copy(
                    alpha = if (major) DesertGeometry.TICK_MAJOR_ALPHA else DesertGeometry.TICK_MINOR_ALPHA
                ),
                start = Offset(x, baseY),
                end = Offset(x, baseY - GAUGE_MAJOR_DP * ticks[i + 1] * u),
                strokeWidth = 0.8f * u
            )
        }
        val markX = (GAUGE_X_DP + GAUGE_MARK_TICK * GAUGE_STEP_DP) * u
        drawPath(
            polygon(DesertGeometry.diamond(markX, baseY - (GAUGE_MAJOR_DP + 4f) * u, 2.2f * u)),
            DesertPalette.Ice.copy(alpha = DesertGeometry.ACCENT_ALPHA + 0.25f)
        )
        bolt(s, Offset(BOLT_INSET_DP * u, size.height - BOLT_INSET_DP * u), u)
    }

    /** Membake dua sprite kartu pada kepadatan [density] (utas pemanggil; kecil: puluhan KB). */
    fun bakeSprites(density: Density): DesertSprites {
        val u = density.density
        val side = (DUNE_SPRITE_DP * u).roundToInt()
        val dune = bakeNeoBitmap(side, side, 0, density) { duneSprite(this, u) }
        val gauge = bakeNeoBitmap((GAUGE_W_DP * u).roundToInt(), (GAUGE_H_DP * u).roundToInt(), 0, density) {
            gaugeSprite(this, u)
        }
        return DesertSprites(dune, gauge)
    }
}

/** Sprite kartu untuk tema Desert (null di tema lain); dibake ulang hanya saat kepadatan layar atau tema berganti. */
@Composable
internal fun rememberDesertSprites(active: Boolean): DesertSprites? {
    val density = LocalDensity.current
    return remember(active, density.density) { if (active) DesertPainter.bakeSprites(density) else null }
}

/**
 * Latar Desert Titanium: digambar SEKALI ke bitmap setengah resolusi (dibangun ulang hanya bila ukuran berubah), lalu
 * 1 `drawImage` per frame. Setengah resolusi cukup: siluet bukit pasir lembut, gradien mulus.
 */
internal fun Modifier.desertBackdrop(): Modifier = this.drawWithCache {
    val bw = (size.width * DESERT_BAKE_SCALE).roundToInt().coerceAtLeast(1)
    val bh = (size.height * DESERT_BAKE_SCALE).roundToInt().coerceAtLeast(1)
    val px = density * DESERT_BAKE_SCALE
    val bitmap = bakeNeoBitmap(bw, bh, 0, this) { DesertPainter.backdrop(this, px) }
    val target = IntSize(size.width.roundToInt(), size.height.roundToInt())
    onDrawBehind { drawImage(bitmap, dstSize = target) }
}

/** Garis tepi atas bilah bawah: es ke pasir, memudar di kedua ujung. */
internal fun Modifier.desertTopEdge(): Modifier = this.drawWithContent {
    drawContent()
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(
                DesertPalette.Ice.copy(alpha = 0.10f),
                DesertPalette.Ice.copy(alpha = 0.55f),
                DesertPalette.Sand.copy(alpha = 0.55f),
                DesertPalette.Sand.copy(alpha = 0.10f)
            )
        ),
        start = Offset.Zero,
        end = Offset(size.width, 0f),
        strokeWidth = 2f
    )
}

private val DesertRadius = 20.dp
private val DesertFrameInset = 6.dp
private val DesertFrameGap = 3.dp
private val DesertFrameWidth = 0.75.dp
private const val FRAME_OUTER_ALPHA = 0.12f
private const val FRAME_INNER_ALPHA = 0.10f
private const val SHEEN_ALPHA = 0.18f
private val DesertCardFill = NeoFill(DesertPalette.PlateTop, DesertPalette.PlateBottom, DesertInk)

/**
 * Ornamen kartu Desert di atas pelat timbul: kontur bukit pasir + baut (kanan-atas), skala ukur + baut (kiri-bawah),
 * bingkai ganda hairline (es luar, pasir dalam), dan kilau sisi atas. Dipasang SESUDAH `clip` bentuk kartu, jadi
 * sprite yang menjorok keluar sudut terpotong rapi. Statis.
 */
private fun Modifier.desertOrnaments(sprites: DesertSprites?): Modifier = this.drawWithCache {
    val w = size.width
    val h = size.height
    val inset = DesertFrameInset.toPx()
    val gap = DesertFrameGap.toPx()
    val radius = DesertRadius.toPx()
    val outerSize = Size(w - 2f * inset, h - 2f * inset)
    val innerSize = Size(w - 2f * (inset + gap), h - 2f * (inset + gap))
    val outerRadius = CornerRadius((radius - inset).coerceAtLeast(0f))
    val innerRadius = CornerRadius((radius - inset - gap).coerceAtLeast(0f))
    val outerColor = DesertPalette.Ice.copy(alpha = FRAME_OUTER_ALPHA)
    val innerColor = DesertPalette.Dune.copy(alpha = FRAME_INNER_ALPHA)
    val stroke = Stroke(width = DesertFrameWidth.toPx())
    val sheen = Brush.horizontalGradient(
        fade(DesertInk.light, 0f).let { ends -> listOf(ends[1], DesertInk.light.copy(alpha = SHEEN_ALPHA), ends[1]) }
    )
    onDrawBehind {
        sprites?.let {
            drawImage(it.dune, Offset(w - it.dune.width, 0f))
            drawImage(it.gauge, Offset(0f, h - it.gauge.height))
        }
        drawRoundRect(
            color = outerColor,
            topLeft = Offset(inset, inset),
            size = outerSize,
            cornerRadius = outerRadius,
            style = stroke
        )
        drawRoundRect(
            color = innerColor,
            topLeft = Offset(inset + gap, inset + gap),
            size = innerSize,
            cornerRadius = innerRadius,
            style = stroke
        )
        drawLine(brush = sheen, start = Offset(radius, 0.5f), end = Offset(w - radius, 0.5f), strokeWidth = 1f)
    }
}

/**
 * Pengganti [GlassCard] untuk tema Desert Titanium: pelat TIMBUL Neumorphism (bayangan ambient + kontak, isi
 * cembung, bevel cahaya kiri-atas; mesin `neoSurface` + bake yang sama dgn tema Neo) dengan tinta netral-dingin, lalu
 * ornamen kontur, skala, baut, bingkai ganda, dan kilau. Parameter & isi `ColumnScope` identik dgn [GlassCard].
 */
@Composable
internal fun DesertCard(
    modifier: Modifier = Modifier,
    animateSize: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val sprites = LocalDesertSprites.current
    val decoration = remember {
        Modifier
            .graphicsLayer { clip = false }
            .neoSurface(DesertRadius, NeoLevel.CARD, DesertCardFill, DesertCardFill) { 0f }
    }
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .then(decoration)
                .clip(RoundedCornerShape(DesertRadius))
                .desertOrnaments(sprites)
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
