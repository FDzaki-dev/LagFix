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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Batch 1.4.3: tema ke-6 "Ember Basalt" (DARK ONLY), dipilih di Pengaturan > Tampilan (pilihan user: opsi 1 dari
// opsi tema ke-6). Badan = basalt vulkanik (pelat cokelat-arang, teks gading hangat); AKSEN = bara jingga (primer) dan
// slate-biru dingin (sekunder); abu-batu hangat (Ash) jadi tersier. Latar = langit basalt nyaris hitam dengan cahaya
// lava dari bawah, tiga rekahan magma bergerigi, dan percikan bara. Kartu = pelat TIMBUL mesin Neo (`neoSurface`,
// kulit `EmberSkin`) + ornamen statis: SATU sprite rekahan yang merambat dari sudut kanan-atas (empat retak + dua
// ranting, ujung retak terpanjang = bara), satu bingkai hairline, dan kilau sisi atas.
//
// Anggaran GPU (bukti perangkat 1.4.2: frame_metrics Abyss 120 Hz gpu rata-rata 17,3 ms, tertinggi dari 21 sesi):
// tema ini sejak awal memakai SATU sprite per kartu (Desert/Abyss 1.4.2 = dua) dan SATU bingkai (bukan dua); latar
// penuh dibake setengah resolusi lalu digambar sekali dengan `BlendMode.Src` (bitmap latar buram penuh, jadi
// pencampuran tak perlu). Tanpa blur/shader/animasi abadi/dependency/font baru. Geometri ornamen = fungsi murni
// (`EmberGeometry`, deterministik, diuji unit); `EmberPainter` hanya menggambarnya.
//
// Pelajaran Desert ("agak mid") dibawa sejak awal: pelat jelas lebih terang dari langit (kontras pelat-langit 1,90),
// satu aksen tegas (tombol utama bara TERANG berteks gelap), tonal berbeda rona (slate-biru), chip/switch senada.
//
// Kontras (WCAG 2.x, dijaga EmberThemeTest): teks di atas pelat terterang >= 4.5, termasuk skenario terburuk saat
// teks menimpa tiga retak bertumpuk, bara, atau bingkai (warna retak = Cinder, alpha <= 0,16; bara <= 0,26).
internal object EmberPalette {
    val SkyTop = Color(0xFF0F0C0B)
    val SkyMid = Color(0xFF151110)
    val GroundBottom = Color(0xFF080605)
    val PlateTop = Color(0xFF504036)
    val PlateBottom = Color(0xFF3D2F27)
    val Ember = Color(0xFFFFB27F)
    val Slate = Color(0xFFA9C2DE)
    val Ash = Color(0xFFD6C3B4)
    val Cinder = Color(0xFF8A7566)
    val Ivory = Color(0xFFF6EBE4)
    val IvoryMuted = Color(0xFFDACBC1)
    val Success = Color(0xFF8EE5A8)
    val Warning = Color(0xFFF5D76E)
    val NavBar = Color(0xCC110D0B)
}

internal val emberScheme = darkColorScheme(
    primary = EmberPalette.Ember,
    onPrimary = Color(0xFF3A1A06),
    primaryContainer = Color(0xFF5E3318),
    onPrimaryContainer = Color(0xFFFFDCC6),
    inversePrimary = Color(0xFF9A4B14),
    secondary = EmberPalette.Slate,
    onSecondary = Color(0xFF0F2236),
    secondaryContainer = Color(0xFF2F445C),
    onSecondaryContainer = Color(0xFFDCE9F8),
    tertiary = EmberPalette.Ash,
    onTertiary = Color(0xFF33261C),
    tertiaryContainer = Color(0xFF4A3C32),
    onTertiaryContainer = Color(0xFFF2E2D6),
    background = EmberPalette.SkyMid,
    onBackground = EmberPalette.Ivory,
    surface = Color(0xFF1B1513),
    onSurface = EmberPalette.Ivory,
    surfaceVariant = Color(0xFF3A2F29),
    onSurfaceVariant = EmberPalette.IvoryMuted,
    inverseSurface = Color(0xFFF1E6DF), // snackbar = pelat gading; teks 12,8:1, aksi 5,0:1
    inverseOnSurface = Color(0xFF2B211C),
    error = Color(0xFFFF9AA2),
    onError = Color(0xFF4A0A12),
    errorContainer = Color(0xFF6B1F26),
    onErrorContainer = Color(0xFFFFDAD8),
    outline = Color(0xFFA08C80),
    outlineVariant = Color(0xFF54463E),
    surfaceDim = Color(0xFF120E0D),
    surfaceBright = Color(0xFF3F322B),
    surfaceContainerLowest = Color(0xFF100C0B),
    surfaceContainerLow = Color(0xFF181311),
    surfaceContainer = Color(0xFF1D1714),
    surfaceContainerHigh = Color(0xFF28201C),
    surfaceContainerHighest = Color(0xFF342A24)
)

internal val emberStatusColors = StatusColors(success = EmberPalette.Success, warning = EmberPalette.Warning)

/** Tinta relief Ember Basalt: bayangan hitam kecokelatan, pantulan cahaya putih-hangat dari kiri-atas. */
internal val EmberInk = NeoInk(
    shadow = Color(0xFF050302),
    inset = Color(0xFF040201),
    light = Color(0xFFFFE3CF)
)

/**
 * Kulit komponen Ember Basalt di atas mesin Neo: tombol utama bara terang (aksen tegas), tonal slate-biru gelap, chip &
 * switch senada. Kontras teks dijaga EmberThemeTest (>= 4.5 di ujung terterang gradien isi).
 */
internal val EmberSkin = NeoSkin(
    primary = NeoVariant(
        raised = NeoFill(Color(0xFFFFB47E), Color(0xFFF58F4B), EmberInk),
        sunk = NeoFill(Color(0xFFE58540), Color(0xFFEE8F4B), EmberInk),
        text = Color(0xFF2A1205)
    ),
    tonal = NeoVariant(
        raised = NeoFill(Color(0xFF3F4B5C), Color(0xFF333E4D), EmberInk),
        sunk = NeoFill(Color(0xFF232B36), Color(0xFF2A323E), EmberInk),
        text = Color(0xFFE4EEFB)
    ),
    chip = NeoVariant(
        raised = NeoFill(Color(0xFF4A3A31), Color(0xFF3B2E27), EmberInk),
        sunk = NeoFill(Color(0xFF1B1513), Color(0xFF241C18), EmberInk),
        text = EmberPalette.IvoryMuted,
        accent = EmberPalette.Ember
    ),
    disabled = NeoFill(Color(0xFF3A322E), Color(0xFF2F2825), EmberInk),
    switch = NeoSwitchSkin(
        trackOn = NeoFill(Color(0xFF5A2F14), Color(0xFF8A4C22), EmberInk),
        trackOff = NeoFill(Color(0xFF1A1412), Color(0xFF231C18), EmberInk),
        knobOn = NeoFill(Color(0xFFFFE2CC), Color(0xFFFFB27F), EmberInk),
        knobOff = NeoFill(Color(0xFFA8958A), Color(0xFF93827A), EmberInk)
    )
)

/** Bentuk "blok basalt": sudut tegas (6-24 dp), tanpa asimetri. */
internal val emberShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

// Tipografi: judul = sans sistem medium dengan jarak huruf rapat (-0,2 sp; kesan pahatan, baris tak lebih lebar dari
// bawaan M3); isi/label tetap default M3 (ukuran & jarak identik, jadi pembungkusan baris tak berubah).
private fun TextStyle.chiseled(weight: FontWeight): TextStyle = copy(fontWeight = weight, letterSpacing = (-0.2).sp)

private val emberBaseTypography = Typography()
internal val emberTypography = emberBaseTypography.copy(
    headlineMedium = emberBaseTypography.headlineMedium.chiseled(FontWeight.Medium),
    headlineSmall = emberBaseTypography.headlineSmall.chiseled(FontWeight.Medium),
    titleLarge = emberBaseTypography.titleLarge.chiseled(FontWeight.Medium),
    titleMedium = emberBaseTypography.titleMedium.chiseled(FontWeight.Medium)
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

private const val RAD_PER_DEG = 0.017453292f

/** Satu ranting: tumbuh dari simpul [node] retak [crack], berbelok [turnDeg] derajat, panjang [length] (sprite). */
internal class TwigSpec(val crack: Int, val node: Int, val turnDeg: Float, val length: Float)

/**
 * Geometri ornamen Ember Basalt: fungsi murni (tanpa Compose/gambar) supaya deterministik dan bisa diuji unit.
 * Koordinat sprite = satuan [0, 1] terhadap sisi sprite persegi (x ke kanan, y ke bawah); sudut kanan-atas = (1, 0).
 * Koordinat rekahan latar = pecahan lebar/tinggi layar.
 */
internal object EmberGeometry {
    const val CRACK_COUNT = 4
    const val CRACK_SEGMENTS = 5

    /** Retak yang diberi alpha "mayor" (terkuat); sisanya "minor". */
    const val MAJOR_CRACKS = 2

    /** Arah tiap retak dari sudut kanan-atas: derajat dari arah kiri (0) berputar ke bawah (90). */
    val CRACK_ANGLES = floatArrayOf(14f, 33f, 54f, 74f)

    /** Panjang total tiap retak (satuan sprite). */
    val CRACK_LENGTHS = floatArrayOf(0.94f, 0.78f, 0.64f, 0.50f)

    val TWIGS = listOf(
        TwigSpec(crack = 0, node = 3, turnDeg = 38f, length = 0.17f),
        TwigSpec(crack = 1, node = 3, turnDeg = -34f, length = 0.15f)
    )

    /** Pusat x (pecahan lebar) dan tinggi jangkauan (pecahan tinggi layar) tiap rekahan latar, dari tepi bawah. */
    val FISSURE_X = floatArrayOf(0.16f, 0.52f, 0.88f)
    val FISSURE_REACH = floatArrayOf(0.44f, 0.60f, 0.36f)

    const val FISSURE_SEGMENTS = 9

    /** Alpha ornamen berwarna Cinder (retak mayor/minor/ranting/bingkai; teks tetap >= 4.5, lihat tes). */
    const val CRACK_MAJOR_ALPHA = 0.16f
    const val CRACK_MINOR_ALPHA = 0.10f
    const val TWIG_ALPHA = 0.10f
    const val FRAME_ALPHA = 0.12f

    /** Bara ujung retak terpanjang (aksen). */
    const val TIP_ALPHA = 0.26f

    /** Rekahan latar (warna Ember): goresan lebar = pendar, tipis = retakan; teks bilah judul tetap >= 4.5. */
    const val FISSURE_GLOW_ALPHA = 0.06f
    const val FISSURE_LINE_ALPHA = 0.20f
    /** Batch 1.4.4: alpha guratan gelap (tinta bayangan) di bawah garis ornamen kartu: ukir, bukan cat terang. */
    const val GROOVE_ALPHA = 0.70f

    private const val CRACK_SEED = 53
    private const val CRACK_JITTER = 0.035f
    private const val FISSURE_SEED = 61
    private const val FISSURE_JITTER = 0.035f

    /**
     * Tebaran deterministik [count] titik: tiap titik = 3 angka berurutan (x 0..1, y [yMin]..[yMax], k 0..1 untuk
     * ukuran/terang). Dipakai percikan bara latar.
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
     * Retak ke-[index]: [segments] + 1 titik (x, y) dari sudut kanan-atas (1, 0) menjauh ke arah [CRACK_ANGLES], tiap
     * titik digeser menyamping sedikit (bergerigi, deterministik). Jarak dari sudut selalu naik; semua titik di [0, 1].
     */
    fun crack(index: Int, segments: Int): FloatArray {
        val out = FloatArray((segments + 1) * 2)
        val theta = CRACK_ANGLES[index] * RAD_PER_DEG
        val dx = -cos(theta)
        val dy = sin(theta)
        out[0] = 1f
        out[1] = 0f
        for (k in 1..segments) {
            val along = CRACK_LENGTHS[index] * k / segments
            val lateral = CRACK_JITTER * (2f * hash01(CRACK_SEED + index, k) - 1f)
            out[k * 2] = (1f + dx * along - dy * lateral).coerceIn(0f, 1f)
            out[k * 2 + 1] = (dy * along + dx * lateral).coerceIn(0f, 1f)
        }
        return out
    }

    /**
     * Ranting dari simpul [node] (>= 1) sebuah retak ([parent], hasil [crack]): 4 angka (x1, y1, x2, y2). Arah = arah
     * ruas retak yang masuk ke simpul itu, dibelokkan [turnDeg] derajat; panjang tepat [length].
     */
    fun twig(parent: FloatArray, node: Int, turnDeg: Float, length: Float): FloatArray {
        val x0 = parent[node * 2]
        val y0 = parent[node * 2 + 1]
        val heading = atan2(y0 - parent[node * 2 - 1], x0 - parent[node * 2 - 2]) + turnDeg * RAD_PER_DEG
        return floatArrayOf(x0, y0, x0 + length * cos(heading), y0 + length * sin(heading))
    }

    /**
     * Rekahan latar ke-[index]: [segments] + 1 titik (x, y; pecahan layar) dari tepi bawah (y = 1) naik ke y =
     * 1 - [FISSURE_REACH], x berjalan acak halus (deterministik) dan tetap di [0, 1]. y selalu turun.
     */
    fun fissure(index: Int, segments: Int): FloatArray {
        val out = FloatArray((segments + 1) * 2)
        var x = FISSURE_X[index]
        out[0] = x
        out[1] = 1f
        for (k in 1..segments) {
            x = (x + FISSURE_JITTER * (2f * hash01(FISSURE_SEED + index, k) - 1f)).coerceIn(0f, 1f)
            out[k * 2] = x
            out[k * 2 + 1] = 1f - FISSURE_REACH[index] * k / segments
        }
        return out
    }
}

/** Satu-satunya sprite ornamen kartu (dibake sekali per kepadatan layar, dipakai bersama semua kartu). */
@Immutable
internal class EmberSprites(val fracture: ImageBitmap)

internal val LocalEmberSprites = staticCompositionLocalOf<EmberSprites?> { null }

/** Dua warna: [color] beralpha [from] memudar ke transparan (RGB sama, tanpa pinggiran abu-abu). */
private fun fade(color: Color, from: Float): List<Color> = listOf(color.copy(alpha = from), color.copy(alpha = 0f))

private fun polyline(points: FloatArray, scale: Float): Path = Path().apply {
    moveTo(points[0] * scale, points[1] * scale)
    for (i in 2 until points.size step 2) lineTo(points[i] * scale, points[i + 1] * scale)
}

private const val EMBER_BAKE_SCALE = 0.5f
private const val FRACTURE_SPRITE_DP = 112f
private const val SPARK_COUNT = 48
private const val SPARK_SEED = 41
private const val GLOW_LAVA_ALPHA = 0.16f
private const val GLOW_SLATE_ALPHA = 0.06f

/** Penggambar ornamen Ember Basalt (hanya menggambar geometri [EmberGeometry]; dipanggil saat bake). */
internal object EmberPainter {
    /** Latar penuh: langit basalt, cahaya lava, rekahan magma, percikan bara. [u] = piksel per dp. */
    fun backdrop(s: DrawScope, u: Float) {
        sky(s)
        fissures(s, u)
        sparks(s, u)
    }

    private fun sky(s: DrawScope) = with(s) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(EmberPalette.SkyTop, EmberPalette.SkyMid, EmberPalette.GroundBottom)
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = fade(EmberPalette.Ember, GLOW_LAVA_ALPHA),
                center = Offset(size.width * 0.50f, size.height * 1.02f),
                radius = size.height * 0.55f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = fade(EmberPalette.Slate, GLOW_SLATE_ALPHA),
                center = Offset(size.width * 0.85f, size.height * 0.04f),
                radius = size.height * 0.50f
            )
        )
    }

    /** Tiap rekahan digambar dua kali: goresan lebar beralpha rendah (pendar) lalu goresan tipis (retakan). */
    private fun fissures(s: DrawScope, u: Float) = with(s) {
        for (index in EmberGeometry.FISSURE_X.indices) {
            val path = scaledFissure(index, size.width, size.height)
            val glow = EmberPalette.Ember.copy(alpha = EmberGeometry.FISSURE_GLOW_ALPHA)
            val line = EmberPalette.Ember.copy(alpha = EmberGeometry.FISSURE_LINE_ALPHA)
            drawPath(path, glow, style = Stroke(width = 3.2f * u))
            drawPath(path, line, style = Stroke(width = 0.9f * u))
        }
    }

    /** Rekahan [index] diskalakan ke layar [width] x [height] (titik pecahan: x terhadap lebar, y terhadap tinggi). */
    private fun scaledFissure(index: Int, width: Float, height: Float): Path {
        val p = EmberGeometry.fissure(index, EmberGeometry.FISSURE_SEGMENTS)
        return Path().apply {
            moveTo(p[0] * width, p[1] * height)
            for (i in 2 until p.size step 2) lineTo(p[i] * width, p[i + 1] * height)
        }
    }

    private fun sparks(s: DrawScope, u: Float) = with(s) {
        val field = EmberGeometry.scatter(SPARK_COUNT, SPARK_SEED, 0.25f, 0.98f)
        for (i in field.indices step 3) {
            val k = field[i + 2]
            drawCircle(
                EmberPalette.Ember.copy(alpha = 0.10f + 0.28f * k),
                radius = (0.5f + 0.9f * k) * u,
                center = Offset(field[i] * size.width, field[i + 1] * size.height)
            )
        }
    }

    /**
     * Sprite kanan-atas kartu: rekahan dari sudut (empat retak, dua ranting; ujung retak terpanjang = bara). Sisi
     * sprite = lebar bitmap.
     */
    private fun fractureSprite(s: DrawScope, u: Float) = with(s) {
        val side = size.width
        val major = EmberPalette.Cinder.copy(alpha = EmberGeometry.CRACK_MAJOR_ALPHA)
        val minor = EmberPalette.Cinder.copy(alpha = EmberGeometry.CRACK_MINOR_ALPHA)
        val groove = EmberInk.shadow.copy(alpha = EmberGeometry.GROOVE_ALPHA)
        val cracks = Array(EmberGeometry.CRACK_COUNT) { EmberGeometry.crack(it, EmberGeometry.CRACK_SEGMENTS) }
        for (index in cracks.indices) {
            val isMajor = index < EmberGeometry.MAJOR_CRACKS
            val path = polyline(cracks[index], side)
            drawPath(path, groove, style = Stroke(width = (if (isMajor) 2.4f else 1.8f) * u, cap = StrokeCap.Round))
            drawPath(
                path,
                if (isMajor) major else minor,
                style = Stroke(width = (if (isMajor) 1.0f else 0.8f) * u)
            )
        }
        for (spec in EmberGeometry.TWIGS) {
            val t = EmberGeometry.twig(cracks[spec.crack], spec.node, spec.turnDeg, spec.length)
            val from = Offset(t[0] * side, t[1] * side)
            val to = Offset(t[2] * side, t[3] * side)
            drawLine(groove, from, to, strokeWidth = 1.5f * u, cap = StrokeCap.Round)
            drawLine(
                color = EmberPalette.Cinder.copy(alpha = EmberGeometry.TWIG_ALPHA),
                start = from,
                end = to,
                strokeWidth = 0.7f * u
            )
        }
        val tip = cracks[0]
        val c = Offset(tip[tip.size - 2] * side, tip[tip.size - 1] * side)
        val hot = EmberPalette.Ember.copy(alpha = EmberGeometry.TIP_ALPHA)
        drawCircle(hot, radius = 2.4f * u, center = c)
        drawCircle(hot, radius = 5f * u, center = c, style = Stroke(width = 0.8f * u))
    }

    /** Membake sprite kartu pada kepadatan [density] (utas pemanggil; kecil: puluhan KB). */
    fun bakeSprites(density: Density): EmberSprites {
        val u = density.density
        val side = (FRACTURE_SPRITE_DP * u).roundToInt()
        return EmberSprites(bakeNeoBitmap(side, side, 0, density) { fractureSprite(this, u) })
    }
}

/** Sprite kartu untuk tema Ember (null di tema lain); dibake ulang hanya saat kepadatan layar atau tema berganti. */
@Composable
internal fun rememberEmberSprites(active: Boolean): EmberSprites? {
    val density = LocalDensity.current
    return remember(active, density.density) { if (active) EmberPainter.bakeSprites(density) else null }
}

/**
 * Latar Ember Basalt: digambar SEKALI ke bitmap setengah resolusi (dibangun ulang hanya bila ukuran berubah), lalu
 * 1 `drawImage` per frame. Bitmap latar buram penuh (gradien langit menutup seluruh bidang), jadi `BlendMode.Src`
 * dipakai supaya GPU tak mencampur 2,6 juta piksel per frame.
 */
internal fun Modifier.emberBackdrop(): Modifier = this.drawWithCache {
    val bw = (size.width * EMBER_BAKE_SCALE).roundToInt().coerceAtLeast(1)
    val bh = (size.height * EMBER_BAKE_SCALE).roundToInt().coerceAtLeast(1)
    val px = density * EMBER_BAKE_SCALE
    val bitmap = bakeNeoBitmap(bw, bh, 0, this) { EmberPainter.backdrop(this, px) }
    val target = IntSize(size.width.roundToInt(), size.height.roundToInt())
    onDrawBehind { drawImage(bitmap, dstSize = target, blendMode = BlendMode.Src) }
}

/** Garis tepi atas bilah bawah: bara ke slate, memudar di kedua ujung. */
internal fun Modifier.emberTopEdge(): Modifier = this.drawWithContent {
    drawContent()
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(
                EmberPalette.Ember.copy(alpha = 0.10f),
                EmberPalette.Ember.copy(alpha = 0.55f),
                EmberPalette.Slate.copy(alpha = 0.55f),
                EmberPalette.Slate.copy(alpha = 0.10f)
            )
        ),
        start = Offset.Zero,
        end = Offset(size.width, 0f),
        strokeWidth = 2f
    )
}

private val EmberRadius = 18.dp
private val EmberFrameInset = 6.dp
private val EmberFrameWidth = 0.75.dp
private const val SHEEN_ALPHA = 0.18f
private val EmberCardFill = NeoFill(EmberPalette.PlateTop, EmberPalette.PlateBottom, EmberInk)

/**
 * Ornamen kartu Ember Basalt di atas pelat timbul: sprite rekahan (kanan-atas), SATU bingkai hairline, dan kilau sisi
 * atas (3 operasi gambar per kartu di luar pelat). Dipasang SESUDAH `clip` bentuk kartu, jadi sprite yang menjorok
 * keluar sudut terpotong rapi. Statis.
 */
private fun Modifier.emberOrnaments(sprites: EmberSprites?): Modifier = this.drawWithCache {
    val w = size.width
    val h = size.height
    val inset = EmberFrameInset.toPx()
    val radius = EmberRadius.toPx()
    val frameSize = Size(w - 2f * inset, h - 2f * inset)
    val frameRadius = CornerRadius((radius - inset).coerceAtLeast(0f))
    val frameColor = EmberPalette.Cinder.copy(alpha = EmberGeometry.FRAME_ALPHA)
    val stroke = Stroke(width = EmberFrameWidth.toPx())
    val sheen = Brush.horizontalGradient(
        fade(EmberInk.light, 0f).let { ends -> listOf(ends[1], EmberInk.light.copy(alpha = SHEEN_ALPHA), ends[1]) }
    )
    onDrawBehind {
        sprites?.let { drawImage(it.fracture, Offset(w - it.fracture.width, 0f)) }
        drawRoundRect(
            color = frameColor,
            topLeft = Offset(inset, inset),
            size = frameSize,
            cornerRadius = frameRadius,
            style = stroke
        )
        drawLine(brush = sheen, start = Offset(radius, 0.5f), end = Offset(w - radius, 0.5f), strokeWidth = 1f)
    }
}

/**
 * Pengganti [GlassCard] untuk tema Ember Basalt: pelat TIMBUL Neumorphism (bayangan ambient + kontak, isi cembung,
 * bevel cahaya kiri-atas; mesin `neoSurface` + bake yang sama dgn tema Neo) dengan tinta cokelat-arang, lalu ornamen
 * rekahan, bingkai, dan kilau. Parameter & isi `ColumnScope` identik dgn [GlassCard].
 */
@Composable
internal fun EmberCard(
    modifier: Modifier = Modifier,
    animateSize: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val sprites = LocalEmberSprites.current
    val decoration = remember {
        Modifier
            .graphicsLayer { clip = false }
            .neoSurface(EmberRadius, NeoLevel.CARD, EmberCardFill, EmberCardFill) { 0f }
    }
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .then(decoration)
                .clip(RoundedCornerShape(EmberRadius))
                .emberOrnaments(sprites)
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
