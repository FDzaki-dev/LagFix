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
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Batch 1.4.2: tema ke-5 "Abyssal Teal" (DARK ONLY), dipilih di Pengaturan > Tampilan (pilihan user: opsi 3 dari
// inspirasi tema). Badan = laut dalam (pelat navy-teal, teks busa-pucat); AKSEN = biolumin teal (primer) dan coral
// lembut (sekunder, hangat); kabut-biru (Mist) jadi tersier. Latar = kolom air (gradien nyaris hitam) dengan tiga
// berkas cahaya miring, dua kelompok cincin kaustik di dekat permukaan, butiran salju-laut, dan gelembung. Kartu
// = pelat TIMBUL mesin Neo (`neoSurface`, kulit `AbyssSkin`) + ornamen statis: kolom gelembung naik (kanan-atas),
// sonar seperempat lingkaran dengan ping coral (kiri-bawah), bingkai ganda hairline, kilau sisi atas.
// Sprite kartu dibake SEKALI per kepadatan layar, latar dibake SEKALI per ukuran (setengah resolusi), lalu dipakai
// bersama semua kartu. Tanpa blur/shader/animasi abadi/dependency/font baru. Geometri ornamen = fungsi murni
// (`AbyssGeometry`, deterministik, diuji unit); `AbyssPainter` hanya menggambarnya.
//
// Pelajaran Desert (laporan user "tema nya agak mid") dibawa sejak awal: pelat dibuat jelas lebih terang dari
// langit (kontras pelat-langit 1,84), satu aksen tegas (tombol utama teal TERANG berteks gelap), tombol tonal
// berbeda rona (coral), chip/switch senada.
//
// Kontras (WCAG 2.x, dijaga AbyssThemeTest): teks di atas pelat terterang >= 4.5, termasuk skenario terburuk saat
// teks menimpa dua kelompok cincin terkuat, gelembung, tanda sonar, aksen, atau ping (warna ornamen = Drift,
// alpha <= 0,20; aksen teal <= 0,26; ping coral <= 0,30).
internal object AbyssPalette {
    val SkyTop = Color(0xFF04121A)
    val SkyMid = Color(0xFF061A22)
    val GroundBottom = Color(0xFF01080C)
    val PlateTop = Color(0xFF22495A)
    val PlateBottom = Color(0xFF183846)
    val Biolume = Color(0xFF63DCCB)
    val Coral = Color(0xFFF8B2A2)
    val Mist = Color(0xFF9ACBD4)
    val Drift = Color(0xFF5E8A92)
    val Foam = Color(0xFFE6F4F3)
    val FoamMuted = Color(0xFFC2D9DB)
    val Success = Color(0xFF8EE5A8)
    val Warning = Color(0xFFF2C46D)
    val NavBar = Color(0xCC07161D)
}

internal val abyssScheme = darkColorScheme(
    primary = AbyssPalette.Biolume,
    onPrimary = Color(0xFF00332D),
    primaryContainer = Color(0xFF0F4A44),
    onPrimaryContainer = Color(0xFFC4F5EE),
    inversePrimary = Color(0xFF00695F),
    secondary = AbyssPalette.Coral,
    onSecondary = Color(0xFF4A1B12),
    secondaryContainer = Color(0xFF6B3A31),
    onSecondaryContainer = Color(0xFFFFE0D8),
    tertiary = AbyssPalette.Mist,
    onTertiary = Color(0xFF06282F),
    tertiaryContainer = Color(0xFF2C4F59),
    onTertiaryContainer = Color(0xFFD2EEF3),
    background = AbyssPalette.SkyMid,
    onBackground = AbyssPalette.Foam,
    surface = Color(0xFF0E2229),
    onSurface = AbyssPalette.Foam,
    surfaceVariant = Color(0xFF21404B),
    onSurfaceVariant = AbyssPalette.FoamMuted,
    inverseSurface = Color(0xFFE3F1F0), // snackbar = pelat busa; teks 13,1:1, aksi 5,7:1
    inverseOnSurface = Color(0xFF16292C),
    error = Color(0xFFFFB0AB),
    onError = Color(0xFF4A0A0A),
    errorContainer = Color(0xFF6B1F22),
    onErrorContainer = Color(0xFFFFDAD8),
    outline = Color(0xFF7FA3A8),
    outlineVariant = Color(0xFF2F4F58),
    surfaceDim = Color(0xFF0A1A20),
    surfaceBright = Color(0xFF2B4B57),
    surfaceContainerLowest = Color(0xFF08161B),
    surfaceContainerLow = Color(0xFF0E2128),
    surfaceContainer = Color(0xFF12272F),
    surfaceContainerHigh = Color(0xFF1B343E),
    surfaceContainerHighest = Color(0xFF254250)
)

internal val abyssStatusColors = StatusColors(success = AbyssPalette.Success, warning = AbyssPalette.Warning)

/** Tinta relief Abyssal Teal: bayangan hitam kebiruan, pantulan cahaya putih-teal dari kiri-atas. */
internal val AbyssInk = NeoInk(
    shadow = Color(0xFF010608),
    inset = Color(0xFF010507),
    light = Color(0xFFD6FBF5)
)

/**
 * Kulit komponen Abyssal Teal di atas mesin Neo: tombol utama teal terang (aksen tegas), tonal coral gelap, chip &
 * switch senada. Kontras teks dijaga AbyssThemeTest (>= 4.5 di ujung terterang gradien isi).
 */
internal val AbyssSkin = NeoSkin(
    primary = NeoVariant(
        raised = NeoFill(Color(0xFF7EE4D4), Color(0xFF4FC9B9), AbyssInk),
        sunk = NeoFill(Color(0xFF3FB3A5), Color(0xFF49BDAE), AbyssInk),
        text = Color(0xFF03231F)
    ),
    tonal = NeoVariant(
        raised = NeoFill(Color(0xFF744A42), Color(0xFF5E3B35), AbyssInk),
        sunk = NeoFill(Color(0xFF3F2724), Color(0xFF47302C), AbyssInk),
        text = Color(0xFFFFE9E2)
    ),
    chip = NeoVariant(
        raised = NeoFill(Color(0xFF2A4651), Color(0xFF203A44), AbyssInk),
        sunk = NeoFill(Color(0xFF0D1F26), Color(0xFF13272F), AbyssInk),
        text = AbyssPalette.FoamMuted,
        accent = AbyssPalette.Biolume
    ),
    disabled = NeoFill(Color(0xFF2A3C42), Color(0xFF233237), AbyssInk),
    switch = NeoSwitchSkin(
        trackOn = NeoFill(Color(0xFF0B4A45), Color(0xFF14706A), AbyssInk),
        trackOff = NeoFill(Color(0xFF0C1A20), Color(0xFF11242B), AbyssInk),
        knobOn = NeoFill(Color(0xFFD8FBF5), Color(0xFF8EE8DB), AbyssInk),
        knobOff = NeoFill(Color(0xFF8DA9AD), Color(0xFF7A9599), AbyssInk)
    )
)

/** Bentuk "kerikil laut": sudut bulat dan organik (8-34 dp), tanpa asimetri. */
internal val abyssShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

// Tipografi: judul = sans sistem medium dengan jarak huruf lebar (kesan humanis lapang); isi/label tetap default M3
// (ukuran & jarak identik, jadi pembungkusan baris tak berubah).
private fun TextStyle.wide(weight: FontWeight): TextStyle = copy(fontWeight = weight, letterSpacing = 0.5.sp)

private val abyssBaseTypography = Typography()
internal val abyssTypography = abyssBaseTypography.copy(
    headlineMedium = abyssBaseTypography.headlineMedium.wide(FontWeight.Medium),
    headlineSmall = abyssBaseTypography.headlineSmall.wide(FontWeight.Medium),
    titleLarge = abyssBaseTypography.titleLarge.wide(FontWeight.Medium),
    titleMedium = abyssBaseTypography.titleMedium.wide(FontWeight.Medium)
)

private const val HASH_A = 739818605
private const val HASH_B = 696462649
private const val HASH_C = 462510375
private const val HASH_SHIFT_A = 15
private const val HASH_SHIFT_B = 13
private const val HASH_MASK = 0xFFFFFF
private const val HASH_RANGE = 16777216f

/** Hash bilangan bulat -> 0..1 (deterministik, tanpa keadaan/`java.util.Random`): ornamen sama tiap pemasangan. */
private fun hash01(seed: Int, i: Int): Float {
    var h = seed * HASH_A + i * HASH_B
    h = (h xor (h ushr HASH_SHIFT_A)) * HASH_C
    h = h xor (h ushr HASH_SHIFT_B)
    return (h and HASH_MASK) / HASH_RANGE
}

private const val TWO_PI = 6.2831855f
private const val RAD_PER_DEG = 0.017453292f
private const val QUARTER_DEG = 90f

/**
 * Satu berkas cahaya miring dari permukaan: pusat atas ([topX], pecahan lebar), setengah lebar atas/bawah (pecahan
 * lebar), kemiringan ([lean], pecahan lebar; negatif = ke kiri-bawah), dan jangkauan ([reach], pecahan tinggi).
 */
internal class LightShaft(
    val topX: Float,
    val topHalf: Float,
    val bottomHalf: Float,
    val lean: Float,
    val reach: Float
)

/** Satu kelompok cincin kaustik: pusat (pecahan lebar/tinggi layar) dan jari-jari terluar (dp). */
internal class CausticSpot(val x: Float, val y: Float, val radiusDp: Float)

/**
 * Geometri ornamen Abyssal Teal: fungsi murni (tanpa Compose/gambar) supaya deterministik dan bisa diuji unit.
 * Koordinat sprite = satuan [0, 1] terhadap sisi sprite persegi; ukuran nyata dikalikan painter.
 */
internal object AbyssGeometry {
    /** Alpha tertinggi ornamen berwarna Drift (cincin terkuat per kelompok; teks tetap >= 4.5, lihat tes). */
    val RING_ALPHAS = floatArrayOf(0.10f, 0.08f, 0.06f)

    /** Jari-jari tiga busur sonar (satuan sprite) dari pusat sudut kiri-bawah. */
    val SONAR_RADII = floatArrayOf(0.34f, 0.58f, 0.82f)

    val SHAFTS = listOf(
        LightShaft(topX = 0.30f, topHalf = 0.020f, bottomHalf = 0.080f, lean = -0.10f, reach = 0.70f),
        LightShaft(topX = 0.58f, topHalf = 0.030f, bottomHalf = 0.110f, lean = -0.14f, reach = 0.85f),
        LightShaft(topX = 0.86f, topHalf = 0.018f, bottomHalf = 0.070f, lean = -0.08f, reach = 0.60f)
    )

    val CAUSTICS = listOf(
        CausticSpot(x = 0.80f, y = 0.07f, radiusDp = 34f),
        CausticSpot(x = 0.18f, y = 0.03f, radiusDp = 26f)
    )

    const val BUBBLE_ALPHA = 0.20f
    const val TICK_MAJOR_ALPHA = 0.20f
    const val TICK_MINOR_ALPHA = 0.13f
    const val ACCENT_ALPHA = 0.26f
    const val PING_ALPHA = 0.30f
    const val SHAFT_ALPHA = 0.07f
    const val CAUSTIC_ALPHA = 0.09f
    const val CAUSTIC_FADE = 0.015f
    const val CAUSTIC_RINGS = 4
    const val CAUSTIC_SQUASH = 0.55f

    private const val CAUSTIC_R0 = 0.30f
    private const val CAUSTIC_DR = 0.22f
    private const val CAUSTIC_WOBBLE = 0.06f
    private const val CAUSTIC_LOBES = 3f
    private const val CAUSTIC_PHASE = 1.1f
    private const val BUBBLE_Y_BOTTOM = 0.86f
    private const val BUBBLE_Y_TOP = 0.16f
    private const val BUBBLE_X = 0.66f
    private const val BUBBLE_SWAY = 0.10f
    private const val BUBBLE_FREQ = 1.9f
    private const val BUBBLE_R0 = 0.028f
    private const val BUBBLE_R1 = 0.075f

    /**
     * Tebaran deterministik [count] titik: tiap titik = 3 angka berurutan (x 0..1, y [yMin]..[yMax], k 0..1 untuk
     * ukuran/terang). Dipakai butiran salju-laut dan gelembung latar.
     */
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
     * Segi empat miring satu berkas cahaya pada layar [width] x [height]: 8 angka (kiri-atas, kanan-atas, kanan-bawah,
     * kiri-bawah). Sisi atas di y = 0, sisi bawah di y = `reach * height`, melebar ke bawah.
     */
    fun shaft(spec: LightShaft, width: Float, height: Float): FloatArray {
        val topCenter = spec.topX * width
        val bottomCenter = topCenter + spec.lean * width
        val bottomY = spec.reach * height
        return floatArrayOf(
            topCenter - spec.topHalf * width, 0f,
            topCenter + spec.topHalf * width, 0f,
            bottomCenter + spec.bottomHalf * width, bottomY,
            bottomCenter - spec.bottomHalf * width, bottomY
        )
    }

    /**
     * Satu cincin kaustik tertutup (elips pipih bergelombang) berpusat di (0, 0), jari-jari dasar tumbuh per [index];
     * [samples] + 1 titik (titik terakhir = titik pertama). Satuan: 1,0 = jari-jari terluar kelompok.
     */
    fun causticRing(index: Int, samples: Int): FloatArray {
        val out = FloatArray((samples + 1) * 2)
        val base = CAUSTIC_R0 + CAUSTIC_DR * index
        for (i in 0..samples) {
            val theta = TWO_PI * i / samples
            val r = base * (1f + CAUSTIC_WOBBLE * sin(CAUSTIC_LOBES * theta + index * CAUSTIC_PHASE))
            out[i * 2] = r * cos(theta)
            out[i * 2 + 1] = r * sin(theta) * CAUSTIC_SQUASH
        }
        return out
    }

    /** Busur sonar ke-[index]: [samples] + 1 titik dari atas (0, 1 - r) ke kanan (r, 1), pusat sudut kiri-bawah. */
    fun sonarArc(index: Int, samples: Int): FloatArray {
        val out = FloatArray((samples + 1) * 2)
        val r = SONAR_RADII[index]
        for (i in 0..samples) {
            val theta = (-QUARTER_DEG + QUARTER_DEG * i / samples) * RAD_PER_DEG
            out[i * 2] = r * cos(theta)
            out[i * 2 + 1] = 1f + r * sin(theta)
        }
        return out
    }

    /** [count] jari-jari sonar merata dari atas (-90 derajat) ke kanan (0): tiap jari = 4 angka (x1, y1, x2, y2). */
    fun sonarSpokes(count: Int, inner: Float, outer: Float): FloatArray {
        val out = FloatArray(count * 4)
        val step = if (count > 1) QUARTER_DEG / (count - 1) else 0f
        for (i in 0 until count) {
            val theta = (-QUARTER_DEG + step * i) * RAD_PER_DEG
            out[i * 4] = inner * cos(theta)
            out[i * 4 + 1] = 1f + inner * sin(theta)
            out[i * 4 + 2] = outer * cos(theta)
            out[i * 4 + 3] = 1f + outer * sin(theta)
        }
        return out
    }

    /** Titik pada busur sonar ke-[arcIndex] di sudut [degrees] (-90..0): (x, y) dalam satuan sprite. */
    fun sonarPoint(arcIndex: Int, degrees: Float): FloatArray {
        val r = SONAR_RADII[arcIndex]
        val theta = degrees * RAD_PER_DEG
        return floatArrayOf(r * cos(theta), 1f + r * sin(theta))
    }

    /**
     * Kolom [count] gelembung naik (>= 2): tiap gelembung = 3 angka (x, y, jari-jari) satuan sprite. Makin ke atas
     * makin besar (gelembung memuai saat naik) dan bergoyang kiri-kanan secara sinus.
     */
    fun bubbleColumn(count: Int): FloatArray {
        val out = FloatArray(count * 3)
        for (i in 0 until count) {
            val t = if (count > 1) i.toFloat() / (count - 1) else 0f
            out[i * 3] = BUBBLE_X + BUBBLE_SWAY * sin(i * BUBBLE_FREQ)
            out[i * 3 + 1] = BUBBLE_Y_BOTTOM - (BUBBLE_Y_BOTTOM - BUBBLE_Y_TOP) * t
            out[i * 3 + 2] = BUBBLE_R0 + (BUBBLE_R1 - BUBBLE_R0) * t
        }
        return out
    }
}

/** Dua sprite ornamen kartu (dibake sekali per kepadatan layar, dipakai bersama semua kartu). */
@Immutable
internal class AbyssSprites(val bubbles: ImageBitmap, val sonar: ImageBitmap)

internal val LocalAbyssSprites = staticCompositionLocalOf<AbyssSprites?> { null }

/** Dua warna: [color] beralpha [from] memudar ke transparan (RGB sama, tanpa pinggiran abu-abu). */
private fun fade(color: Color, from: Float): List<Color> = listOf(color.copy(alpha = from), color.copy(alpha = 0f))

private fun polygon(points: FloatArray): Path = Path().apply {
    moveTo(points[0], points[1])
    for (i in 2 until points.size step 2) lineTo(points[i], points[i + 1])
    close()
}

private fun polyline(points: FloatArray, scale: Float, dx: Float = 0f, dy: Float = 0f): Path = Path().apply {
    moveTo(points[0] * scale + dx, points[1] * scale + dy)
    for (i in 2 until points.size step 2) lineTo(points[i] * scale + dx, points[i + 1] * scale + dy)
}

private const val ABYSS_BAKE_SCALE = 0.5f
private const val BUBBLE_SPRITE_DP = 84f
private const val SONAR_SPRITE_DP = 64f
private const val BUBBLE_COUNT = 6
private const val BUBBLE_ACCENT_INDEX = 3
private const val GLINT_SCALE = 0.2f
private const val GLINT_SHIFT = 0.35f
private const val SONAR_SAMPLES = 24
private const val SPOKE_COUNT = 4
private const val SPOKE_INNER = 0.10f
private const val SPOKE_OUTER = 0.88f
private const val PING_ARC = 1
private const val PING_DEG = -38f
private const val CAUSTIC_SAMPLES = 36
private const val SNOW_COUNT = 60
private const val SNOW_SEED = 17
private const val FIELD_BUBBLE_COUNT = 12
private const val FIELD_BUBBLE_SEED = 29
private const val GLOW_TEAL_ALPHA = 0.16f
private const val GLOW_CORAL_ALPHA = 0.06f

/** Penggambar ornamen Abyssal Teal (hanya menggambar geometri [AbyssGeometry]; dipanggil saat bake). */
internal object AbyssPainter {
    /** Latar penuh: kolom air, berkas cahaya, cincin kaustik, salju-laut, gelembung. [u] = piksel per dp. */
    fun backdrop(s: DrawScope, u: Float) {
        sky(s)
        shafts(s)
        caustics(s, u)
        snow(s, u)
        bubbles(s, u)
    }

    private fun sky(s: DrawScope) = with(s) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(AbyssPalette.SkyTop, AbyssPalette.SkyMid, AbyssPalette.GroundBottom)
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = fade(AbyssPalette.Biolume, GLOW_TEAL_ALPHA),
                center = Offset(size.width * 0.78f, size.height * 0.05f),
                radius = size.height * 0.55f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = fade(AbyssPalette.Coral, GLOW_CORAL_ALPHA),
                center = Offset(size.width * 0.12f, size.height * 0.97f),
                radius = size.height * 0.60f
            )
        )
    }

    private fun shafts(s: DrawScope) = with(s) {
        for (spec in AbyssGeometry.SHAFTS) {
            drawPath(
                polygon(AbyssGeometry.shaft(spec, size.width, size.height)),
                brush = Brush.verticalGradient(
                    colors = fade(AbyssPalette.Biolume, AbyssGeometry.SHAFT_ALPHA),
                    startY = 0f,
                    endY = size.height * spec.reach
                )
            )
        }
    }

    private fun caustics(s: DrawScope, u: Float) = with(s) {
        for (spot in AbyssGeometry.CAUSTICS) {
            val cx = size.width * spot.x
            val cy = size.height * spot.y
            for (index in 0 until AbyssGeometry.CAUSTIC_RINGS) {
                val ring = AbyssGeometry.causticRing(index, CAUSTIC_SAMPLES)
                val alpha = AbyssGeometry.CAUSTIC_ALPHA - AbyssGeometry.CAUSTIC_FADE * index
                drawPath(
                    polyline(ring, spot.radiusDp * u, cx, cy),
                    AbyssPalette.Mist.copy(alpha = alpha),
                    style = Stroke(width = 0.8f * u)
                )
            }
        }
    }

    private fun snow(s: DrawScope, u: Float) = with(s) {
        val field = AbyssGeometry.scatter(SNOW_COUNT, SNOW_SEED, 0.03f, 0.97f)
        for (i in field.indices step 3) {
            val k = field[i + 2]
            drawCircle(
                AbyssPalette.Foam.copy(alpha = 0.10f + 0.30f * k),
                radius = (0.4f + 0.6f * k) * u,
                center = Offset(field[i] * size.width, field[i + 1] * size.height)
            )
        }
    }

    private fun bubbles(s: DrawScope, u: Float) = with(s) {
        val field = AbyssGeometry.scatter(FIELD_BUBBLE_COUNT, FIELD_BUBBLE_SEED, 0.12f, 0.95f)
        for (i in field.indices step 3) {
            val k = field[i + 2]
            val c = Offset(field[i] * size.width, field[i + 1] * size.height)
            val r = (1.6f + 3.4f * k) * u
            drawCircle(
                AbyssPalette.Mist.copy(alpha = 0.10f + 0.12f * k),
                radius = r,
                center = c,
                style = Stroke(width = 0.7f * u)
            )
            drawCircle(
                AbyssPalette.Mist.copy(alpha = 0.16f),
                radius = r * GLINT_SCALE,
                center = Offset(c.x - r * GLINT_SHIFT, c.y - r * GLINT_SHIFT)
            )
        }
    }

    /** Sprite kanan-atas kartu: kolom gelembung naik (satu gelembung beraksen teal). Sisi sprite = lebar bitmap. */
    private fun bubbleSprite(s: DrawScope, u: Float) = with(s) {
        val side = size.width
        val column = AbyssGeometry.bubbleColumn(BUBBLE_COUNT)
        val ring = AbyssPalette.Drift.copy(alpha = AbyssGeometry.BUBBLE_ALPHA)
        val accentRing = AbyssPalette.Biolume.copy(alpha = AbyssGeometry.ACCENT_ALPHA)
        for (i in column.indices step 3) {
            val accent = i / 3 == BUBBLE_ACCENT_INDEX
            val c = Offset(column[i] * side, column[i + 1] * side)
            val r = column[i + 2] * side
            drawCircle(
                if (accent) accentRing else ring,
                radius = r,
                center = c,
                style = Stroke(width = (if (accent) 1.2f else 0.9f) * u)
            )
            drawCircle(
                ring,
                radius = r * GLINT_SCALE,
                center = Offset(c.x - r * GLINT_SHIFT, c.y - r * GLINT_SHIFT)
            )
        }
    }

    /** Sprite kiri-bawah kartu: sonar seperempat lingkaran (busur, jari-jari) dan satu ping coral. */
    private fun sonarSprite(s: DrawScope, u: Float) = with(s) {
        val side = size.width
        for (index in AbyssGeometry.SONAR_RADII.indices) {
            drawPath(
                polyline(AbyssGeometry.sonarArc(index, SONAR_SAMPLES), side),
                AbyssPalette.Drift.copy(alpha = AbyssGeometry.RING_ALPHAS[index]),
                style = Stroke(width = 0.9f * u)
            )
        }
        val spokes = AbyssGeometry.sonarSpokes(SPOKE_COUNT, SPOKE_INNER, SPOKE_OUTER)
        for (i in spokes.indices step 4) {
            val major = i / 4 == 0 || i / 4 == SPOKE_COUNT - 1
            drawLine(
                color = AbyssPalette.Drift.copy(
                    alpha = if (major) AbyssGeometry.TICK_MAJOR_ALPHA else AbyssGeometry.TICK_MINOR_ALPHA
                ),
                start = Offset(spokes[i] * side, spokes[i + 1] * side),
                end = Offset(spokes[i + 2] * side, spokes[i + 3] * side),
                strokeWidth = 0.7f * u
            )
        }
        val ping = AbyssGeometry.sonarPoint(PING_ARC, PING_DEG)
        val c = Offset(ping[0] * side, ping[1] * side)
        val pingColor = AbyssPalette.Coral.copy(alpha = AbyssGeometry.PING_ALPHA)
        drawCircle(pingColor, radius = 2.4f * u, center = c)
        drawCircle(pingColor, radius = 5f * u, center = c, style = Stroke(width = 0.8f * u))
    }

    /** Membake dua sprite kartu pada kepadatan [density] (utas pemanggil; kecil: puluhan KB). */
    fun bakeSprites(density: Density): AbyssSprites {
        val u = density.density
        val bubbleSide = (BUBBLE_SPRITE_DP * u).roundToInt()
        val sonarSide = (SONAR_SPRITE_DP * u).roundToInt()
        val bubbles = bakeNeoBitmap(bubbleSide, bubbleSide, 0, density) { bubbleSprite(this, u) }
        val sonar = bakeNeoBitmap(sonarSide, sonarSide, 0, density) { sonarSprite(this, u) }
        return AbyssSprites(bubbles, sonar)
    }
}

/** Sprite kartu untuk tema Abyss (null di tema lain); dibake ulang hanya saat kepadatan layar atau tema berganti. */
@Composable
internal fun rememberAbyssSprites(active: Boolean): AbyssSprites? {
    val density = LocalDensity.current
    return remember(active, density.density) { if (active) AbyssPainter.bakeSprites(density) else null }
}

/**
 * Latar Abyssal Teal: digambar SEKALI ke bitmap setengah resolusi (dibangun ulang hanya bila ukuran berubah), lalu
 * 1 `drawImage` per frame. Setengah resolusi cukup: gradien mulus, berkas cahaya dan cincin lembut.
 */
internal fun Modifier.abyssBackdrop(): Modifier = this.drawWithCache {
    val bw = (size.width * ABYSS_BAKE_SCALE).roundToInt().coerceAtLeast(1)
    val bh = (size.height * ABYSS_BAKE_SCALE).roundToInt().coerceAtLeast(1)
    val px = density * ABYSS_BAKE_SCALE
    val bitmap = bakeNeoBitmap(bw, bh, 0, this) { AbyssPainter.backdrop(this, px) }
    val target = IntSize(size.width.roundToInt(), size.height.roundToInt())
    onDrawBehind { drawImage(bitmap, dstSize = target) }
}

/** Garis tepi atas bilah bawah: teal ke coral, memudar di kedua ujung. */
internal fun Modifier.abyssTopEdge(): Modifier = this.drawWithContent {
    drawContent()
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(
                AbyssPalette.Biolume.copy(alpha = 0.10f),
                AbyssPalette.Biolume.copy(alpha = 0.55f),
                AbyssPalette.Coral.copy(alpha = 0.55f),
                AbyssPalette.Coral.copy(alpha = 0.10f)
            )
        ),
        start = Offset.Zero,
        end = Offset(size.width, 0f),
        strokeWidth = 2f
    )
}

private val AbyssRadius = 24.dp
private val AbyssFrameInset = 6.dp
private val AbyssFrameGap = 3.dp
private val AbyssFrameWidth = 0.75.dp
private const val FRAME_OUTER_ALPHA = 0.12f
private const val FRAME_INNER_ALPHA = 0.10f
private const val SHEEN_ALPHA = 0.18f
private val AbyssCardFill = NeoFill(AbyssPalette.PlateTop, AbyssPalette.PlateBottom, AbyssInk)

/**
 * Ornamen kartu Abyssal Teal di atas pelat timbul: kolom gelembung (kanan-atas), sonar + ping coral (kiri-bawah),
 * bingkai ganda hairline (teal luar, drift dalam), dan kilau sisi atas. Dipasang SESUDAH `clip` bentuk kartu, jadi
 * sprite yang menjorok keluar sudut terpotong rapi. Statis.
 */
private fun Modifier.abyssOrnaments(sprites: AbyssSprites?): Modifier = this.drawWithCache {
    val w = size.width
    val h = size.height
    val inset = AbyssFrameInset.toPx()
    val gap = AbyssFrameGap.toPx()
    val radius = AbyssRadius.toPx()
    val outerSize = Size(w - 2f * inset, h - 2f * inset)
    val innerSize = Size(w - 2f * (inset + gap), h - 2f * (inset + gap))
    val outerRadius = CornerRadius((radius - inset).coerceAtLeast(0f))
    val innerRadius = CornerRadius((radius - inset - gap).coerceAtLeast(0f))
    val outerColor = AbyssPalette.Biolume.copy(alpha = FRAME_OUTER_ALPHA)
    val innerColor = AbyssPalette.Drift.copy(alpha = FRAME_INNER_ALPHA)
    val stroke = Stroke(width = AbyssFrameWidth.toPx())
    val sheen = Brush.horizontalGradient(
        fade(AbyssInk.light, 0f).let { ends -> listOf(ends[1], AbyssInk.light.copy(alpha = SHEEN_ALPHA), ends[1]) }
    )
    onDrawBehind {
        sprites?.let {
            drawImage(it.bubbles, Offset(w - it.bubbles.width, 0f))
            drawImage(it.sonar, Offset(0f, h - it.sonar.height))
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
 * Pengganti [GlassCard] untuk tema Abyssal Teal: pelat TIMBUL Neumorphism (bayangan ambient + kontak, isi cembung,
 * bevel cahaya kiri-atas; mesin `neoSurface` + bake yang sama dgn tema Neo) dengan tinta biru-teal gelap, lalu
 * ornamen gelembung, sonar, bingkai ganda, dan kilau. Parameter & isi `ColumnScope` identik dgn [GlassCard].
 */
@Composable
internal fun AbyssCard(
    modifier: Modifier = Modifier,
    animateSize: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val sprites = LocalAbyssSprites.current
    val decoration = remember {
        Modifier
            .graphicsLayer { clip = false }
            .neoSurface(AbyssRadius, NeoLevel.CARD, AbyssCardFill, AbyssCardFill) { 0f }
    }
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .then(decoration)
                .clip(RoundedCornerShape(AbyssRadius))
                .abyssOrnaments(sprites)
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
