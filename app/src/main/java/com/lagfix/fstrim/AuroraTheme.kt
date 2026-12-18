@file:Suppress("MagicNumber") // file token: angka literal (warna/dp/alpha) memang tempatnya di sini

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
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlin.math.sqrt

// Batch 1.4.56: tema ke-8 "Aurora Borealis" (DARK ONLY), adopsi penuh `aurora-borealis-dark-theme-config.txt` dalam
// SATU fase. Token bagian 2 dipakai PERSIS di `AuroraPalette` (dijaga AuroraThemeTest.auroraTokens_matchSpecExactly);
// nilai turunan (BUKAN token) hanya di tempat token spesifikasi tak memenuhi kontras teks 4,5 dan diberi nama sendiri.
//
// Pemetaan spesifikasi -> Compose:
// - tangga permukaan bg-void < bg-primary < bg-secondary < bg-elevated (< bg-hover) = tangga luminansi 4 tingkat mesin
//   relief (cekung < kanvas < permukaan < pelat timbul); bg-glass 0,72 = bilah navigasi (`NavBar`);
// - aurora-emerald = primer/CTA/indikator aktif, aurora-cyan = sekunder/tautan/info, aurora-teal = badge, aurora-violet
//   = tersier/gradien, aurora-magenta = sorotan (hanya gambar, bukan teks: kontras 4,54 di pelat = terlalu tipis);
// - text-on-accent #041019 = teks semua tombol berwarna terang (spesifikasi bagian 7);
// - gradien Aurora Wave (emerald -> cyan -> violet) = kilau sisi atas kartu + garis tepi bilah bawah; tombol utama =
//   dua ujung pertamanya (emerald -> cyan); ambient sky glow = latar (dua radial, titik henti dihitung seperti CSS
//   `circle ... transparent N%` lewat `AuroraGeometry.glowRadius`);
// - radius kartu 16 dp (rentang spesifikasi 12-16), border-subtle 1 dp pada kartu;
// - tipografi: Plus Jakarta Sans/Inter TIDAK dibundel (pilar 0 dependency/berkas font) -> `FontFamily.SansSerif` =
//   system-ui; letter-spacing heading -0,02em, body 0em, line-height heading 1,2 dan body 1,5 (kecuali `bodySmall`
//   tetap 1,33 M3: teks keterangan padat di Pengaturan/Riwayat; menaikkannya menambah tinggi tiap baris ~2 sp).
//
// DEPTH 3D ringan: kartu, tombol, chip, switch, bilah navigasi lewat mesin relief Neo yang sama (`neoSurface`, kulit
// `AuroraSkin`, tinta `AuroraInk`): ekstrusi padat + bevel + rim, 0 blur/shader/`RenderEffect`. "Frosted
// glass" spesifikasi (backdrop-filter blur 12 px) SENGAJA tidak ada: blur berat dilarang pilar GPU; tepi kaca =
// hairline + kilau.
// Glow hanya pada elemen aktif/CTA: dinding ekstrusi tombol utama berwarna zamrud-tua (neon tepi), nav aktif memakai
// emerald; tak ada shadow ganda dan tak ada glow di kartu biasa.
//
// Kontras (WCAG 2.x, dijaga AuroraThemeTest): semua teks >= 4,5 di atas pelat terterang (bg-elevated). `text-muted`
// (3,36) hanya untuk garis/outline/placeholder; violet/danger mentah (3,78/4,36) tak dipakai sbg teks: peran
// tersier dan error memakai turunan `VioletText` (5,88) dan `DangerText` (5,94).
internal object AuroraPalette {
    // --- Token spesifikasi (bagian 2 dokumen; nilai persis) ---
    val Void = Color(0xFF050811) // bg-void
    val Primary = Color(0xFF090E1A) // bg-primary
    val Secondary = Color(0xFF0F172A) // bg-secondary
    val Elevated = Color(0xFF16213A) // bg-elevated
    val Hover = Color(0xFF1E2C4D) // bg-hover
    val Emerald = Color(0xFF00F5A0) // aurora-emerald
    val Cyan = Color(0xFF00D9F5) // aurora-cyan (= status-info, border-focus)
    val Teal = Color(0xFF0ABFBC) // aurora-teal
    val Violet = Color(0xFF8B5CF6) // aurora-violet
    val Magenta = Color(0xFFEC4899) // aurora-magenta
    val TextPrimary = Color(0xFFE6F1FF) // text-primary
    val TextSecondary = Color(0xFF94A3B8) // text-secondary
    val TextMuted = Color(0xFF64748B) // text-muted
    val TextOnAccent = Color(0xFF041019) // text-on-accent
    val BorderSubtle = Color(0xFF1E293B) // border-subtle
    val BorderDefault = Color(0xFF2D3B55) // border-default
    val Success = Color(0xFF10B981) // status-success
    val Warning = Color(0xFFF59E0B) // status-warning
    val Danger = Color(0xFFF43F5E) // status-danger
    val NavBar = Color(0xB80F172A) // bg-glass rgba(15, 23, 42, 0.72)

    // --- Turunan (BUKAN token spesifikasi) ---
    val EmeraldLit = Color(0xFF00DE90) // ujung terang tombol utama: emerald sedikit gelap agar bevel terbaca (>= 1,1)
    val VioletText = Color(0xFFA78BFA) // violet utk peran tersier berteks (5,88 di pelat)
    val DangerText = Color(0xFFFB7185) // danger utk peran error berteks (5,94 di pelat)
}

internal val auroraScheme = darkColorScheme(
    primary = AuroraPalette.Emerald,
    onPrimary = AuroraPalette.TextOnAccent,
    primaryContainer = Color(0xFF0B3B33),
    onPrimaryContainer = Color(0xFFC2FFE6),
    inversePrimary = Color(0xFF00794F),
    secondary = AuroraPalette.Cyan,
    onSecondary = AuroraPalette.TextOnAccent,
    secondaryContainer = Color(0xFF0C3A4A),
    onSecondaryContainer = Color(0xFFC5F6FF),
    tertiary = AuroraPalette.VioletText,
    onTertiary = Color(0xFF1E0B4B),
    tertiaryContainer = Color(0xFF2E1F66),
    onTertiaryContainer = Color(0xFFE6DEFF),
    background = AuroraPalette.Primary,
    onBackground = AuroraPalette.TextPrimary,
    surface = AuroraPalette.Secondary,
    onSurface = AuroraPalette.TextPrimary,
    surfaceVariant = AuroraPalette.BorderSubtle,
    onSurfaceVariant = AuroraPalette.TextSecondary,
    inverseSurface = AuroraPalette.TextPrimary, // snackbar = pelat putih-kebiruan; teks 17,5:1, aksi 4,8:1
    inverseOnSurface = AuroraPalette.Void,
    error = AuroraPalette.DangerText,
    onError = Color(0xFF3A0610),
    errorContainer = Color(0xFF5A1424),
    onErrorContainer = Color(0xFFFFD9DF),
    outline = AuroraPalette.TextMuted,
    outlineVariant = AuroraPalette.BorderDefault,
    surfaceDim = AuroraPalette.Void,
    surfaceBright = AuroraPalette.Elevated,
    surfaceContainerLowest = AuroraPalette.Void,
    surfaceContainerLow = AuroraPalette.Primary,
    surfaceContainer = AuroraPalette.Secondary,
    surfaceContainerHigh = AuroraPalette.Elevated,
    surfaceContainerHighest = AuroraPalette.Hover
)

// Spesifikasi bagian 2E: success #10B981, warning #F59E0B (keduanya lolos 4,5 di pelat).
internal val auroraStatusColors = StatusColors(success = AuroraPalette.Success, warning = AuroraPalette.Warning)

/** Tinta relief Aurora: bayangan biru-malam di bawah bg-void, cahaya bevel = text-primary (pantulan dari kiri-atas). */
internal val AuroraInk = NeoInk(
    shadow = Color(0xFF02040A),
    inset = Color(0xFF010206),
    light = AuroraPalette.TextPrimary
)

/** Tinta tombol utama: dinding ekstrusi zamrud-tua = "glow" tepi CTA tanpa blur; cahaya bevel mint-putih. */
internal val AuroraPrimaryInk = NeoInk(
    shadow = Color(0xFF00583D),
    inset = Color(0xFF003324),
    light = Color(0xFFF4FFFB)
)

/** Isi pelat kartu: bg-elevated (kiri-atas) -> bg-secondary (kanan-bawah) = cembung halus; keduanya token. */
internal val AuroraPlate = NeoFill(AuroraPalette.Elevated, AuroraPalette.Secondary, AuroraInk)

/**
 * Kulit komponen Aurora di atas mesin Neo: tombol utama emerald -> cyan (teks text-on-accent), sekunder = bg-hover ->
 * bg-elevated (teks text-primary), chip senada (terpilih = sumur bertinta emerald), switch hidup = trek
 * zamrud-tua dengan knob emerald. Kontras teks dijaga AuroraThemeTest (>= 4,5 di ujung terterang gradien isi).
 */
internal val AuroraSkin = NeoSkin(
    primary = NeoVariant(
        raised = NeoFill(AuroraPalette.EmeraldLit, AuroraPalette.Cyan, AuroraPrimaryInk),
        sunk = NeoFill(Color(0xFF00C27F), Color(0xFF00AFC4), AuroraPrimaryInk),
        text = AuroraPalette.TextOnAccent
    ),
    tonal = NeoVariant(
        raised = NeoFill(Color(0xFF22325A), Color(0xFF1B2746), AuroraInk),
        sunk = NeoFill(Color(0xFF0B1224), AuroraPalette.Secondary, AuroraInk),
        text = AuroraPalette.TextPrimary
    ),
    chip = NeoVariant(
        raised = NeoFill(Color(0xFF1F2C4D), Color(0xFF18223F), AuroraInk),
        sunk = NeoFill(AuroraPalette.Void, Color(0xFF0A1020), AuroraInk),
        text = AuroraPalette.TextPrimary,
        accent = AuroraPalette.Emerald
    ),
    disabled = NeoFill(Color(0xFF151E33), Color(0xFF111829), AuroraInk),
    switch = NeoSwitchSkin(
        trackOn = NeoFill(Color(0xFF096B50), Color(0xFF0B7A5C), AuroraInk),
        trackOff = NeoFill(AuroraPalette.Void, Color(0xFF0B1020), AuroraInk),
        knobOn = NeoFill(AuroraPalette.TextPrimary, AuroraPalette.Emerald, AuroraInk),
        knobOff = NeoFill(Color(0xFF7C8DA8), AuroraPalette.TextMuted, AuroraInk)
    )
)

private val AuroraRadius = 16.dp
private val AuroraFrameWidth = 1.dp

/** Radius spesifikasi kartu 12-16 dp: kecil 8 dp, sedang 12 dp, besar ke atas 16 dp. */
internal val auroraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(AuroraRadius),
    extraLarge = RoundedCornerShape(AuroraRadius)
)

// Tipografi: sans sistem; letter-spacing heading -0,02em, body 0em; line-height heading 1,2 dan body 1,5. SEMUA satuan
// WAJIB `sp` (dihitung dari fontSize bawaan M3 yg juga `sp`), JANGAN `em`: label `OutlinedTextField` menginterpolasi
// `bodyLarge` <-> `bodySmall` (`lerp(TextStyle)`) dan campuran `em`/`sp` pada lineHeight/letterSpacing melempar
// "Units must be the same type" (crash saat sheet "Atur jarak sendiri" dibuka, Batch 1.4.56; dijaga
// `auroraTypography_usesOnlySpUnits`). Heading SemiBold, label tombol SemiBold (spesifikasi: tombol utama 600).
private const val HEADING_TRACKING_RATIO = -0.02f
private const val HEADING_LINE_RATIO = 1.2f
private const val BODY_LINE_RATIO = 1.5f

private fun TextStyle.lineRatio(ratio: Float): TextStyle = copy(lineHeight = (fontSize.value * ratio).sp)

private fun TextStyle.heading(weight: FontWeight): TextStyle = copy(
    fontFamily = FontFamily.SansSerif,
    fontWeight = weight,
    letterSpacing = (fontSize.value * HEADING_TRACKING_RATIO).sp
).lineRatio(HEADING_LINE_RATIO)

private fun TextStyle.body(): TextStyle = copy(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    letterSpacing = 0.sp
)

private val auroraBaseTypography = Typography()
internal val auroraTypography = auroraBaseTypography.copy(
    displayLarge = auroraBaseTypography.displayLarge.heading(FontWeight.Light),
    displayMedium = auroraBaseTypography.displayMedium.heading(FontWeight.Light),
    displaySmall = auroraBaseTypography.displaySmall.heading(FontWeight.Light),
    headlineLarge = auroraBaseTypography.headlineLarge.heading(FontWeight.SemiBold),
    headlineMedium = auroraBaseTypography.headlineMedium.heading(FontWeight.SemiBold),
    headlineSmall = auroraBaseTypography.headlineSmall.heading(FontWeight.SemiBold),
    titleLarge = auroraBaseTypography.titleLarge.heading(FontWeight.SemiBold),
    titleMedium = auroraBaseTypography.titleMedium.heading(FontWeight.SemiBold),
    bodyLarge = auroraBaseTypography.bodyLarge.body().lineRatio(BODY_LINE_RATIO),
    bodyMedium = auroraBaseTypography.bodyMedium.body().lineRatio(BODY_LINE_RATIO),
    bodySmall = auroraBaseTypography.bodySmall.body(),
    labelLarge = auroraBaseTypography.labelLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold
    )
)

/**
 * Geometri latar & kartu Aurora: fungsi murni (tanpa Compose) supaya bisa diuji unit. Ornamen kartu hanya di tepi atas
 * (di dalam padding isi) dan alpha <= 0,20, jadi tak pernah menurunkan kontras teks di bawah 4,5.
 */
internal object AuroraGeometry {
    // Ambient sky glow (bagian 3): `circle at X% Y%, rgba(..., A), transparent N%`.
    const val SKY_EMERALD_X = 0.20f
    const val SKY_EMERALD_Y = 0.20f
    const val SKY_EMERALD_ALPHA = 0.12f
    const val SKY_EMERALD_STOP = 0.40f
    const val SKY_VIOLET_X = 0.80f
    const val SKY_VIOLET_Y = 0.10f
    const val SKY_VIOLET_ALPHA = 0.14f
    const val SKY_VIOLET_STOP = 0.45f

    /** Tirai aurora di tepi atas kartu: pita emerald [CURTAIN_ALPHA] memudar ke 0 sedalam <= [CURTAIN_MAX_DP]. */
    const val CURTAIN_ALPHA = 0.10f
    const val CURTAIN_MAX_DP = 10f
    const val CURTAIN_FRACTION = 0.25f

    /** Kilau gelombang aurora 1 dp di sisi atas kartu, dan garis tepi bilah bawah. */
    const val SHEEN_ALPHA = 0.55f
    const val FRAME_ALPHA = 0.85f
    const val EDGE_ALPHA = 0.55f

    /** Latar bake setengah resolusi (gradien mulus, aman di-upscale). */
    const val BAKE_SCALE = 0.5f

    /**
     * Jari-jari radial CSS `circle at (cx, cy)` dengan titik henti [stop] (pecahan jarak ke sudut TERJAUH, bawaan CSS)
     * pada kanvas [w] x [h]; [cx]/[cy] dalam piksel. Murni.
     */
    fun glowRadius(w: Float, h: Float, cx: Float, cy: Float, stop: Float): Float {
        val dx = maxOf(cx, w - cx)
        val dy = maxOf(cy, h - cy)
        return stop * sqrt(dx * dx + dy * dy)
    }

    /** Kedalaman tirai (px): [maxPx], tapi tak lebih dari [CURTAIN_FRACTION] tinggi kartu (kartu pendek). */
    fun curtainDepth(height: Float, maxPx: Float): Float = minOf(maxPx, height * CURTAIN_FRACTION).coerceAtLeast(0f)
}

/** Penggambar latar Aurora Borealis: kanvas bg-primary -> bg-void + ambient sky glow emerald (kiri-atas) & violet. */
internal object AuroraPainter {
    fun backdrop(s: DrawScope) = with(s) {
        val g = AuroraGeometry
        drawRect(
            brush = Brush.verticalGradient(listOf(AuroraPalette.Primary, AuroraPalette.Primary, AuroraPalette.Void))
        )
        val emerald = Offset(size.width * g.SKY_EMERALD_X, size.height * g.SKY_EMERALD_Y)
        val emeraldReach = g.glowRadius(size.width, size.height, emerald.x, emerald.y, g.SKY_EMERALD_STOP)
        drawSkyGlow(AuroraPalette.Emerald, g.SKY_EMERALD_ALPHA, emerald, emeraldReach)
        val violet = Offset(size.width * g.SKY_VIOLET_X, size.height * g.SKY_VIOLET_Y)
        val violetReach = g.glowRadius(size.width, size.height, violet.x, violet.y, g.SKY_VIOLET_STOP)
        drawSkyGlow(AuroraPalette.Violet, g.SKY_VIOLET_ALPHA, violet, violetReach)
    }
}

private fun DrawScope.drawSkyGlow(tint: Color, alpha: Float, center: Offset, radius: Float) {
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(tint.copy(alpha = alpha), tint.copy(alpha = 0f)),
            center = center,
            radius = radius
        )
    )
}

/**
 * Latar Aurora Borealis: digambar SEKALI ke bitmap setengah resolusi (dibangun ulang hanya bila ukuran berubah), lalu 1
 * `drawImage` per frame dengan `BlendMode.Src` (bitmap buram penuh; pola sama dengan Phosphor/Ember).
 */
internal fun Modifier.auroraBackdrop(): Modifier = this.drawWithCache {
    val bw = (size.width * AuroraGeometry.BAKE_SCALE).roundToInt().coerceAtLeast(1)
    val bh = (size.height * AuroraGeometry.BAKE_SCALE).roundToInt().coerceAtLeast(1)
    val bitmap = bakeNeoBitmap(bw, bh, 0, this) { AuroraPainter.backdrop(this) }
    val target = IntSize(size.width.roundToInt(), size.height.roundToInt())
    onDrawBehind { drawImage(bitmap, dstSize = target, blendMode = BlendMode.Src) }
}

/** Gelombang aurora (emerald -> cyan -> violet) pada [alpha]: satu-satunya sumber gradien utama (bagian 3). */
private fun auroraWave(alpha: Float): Brush = Brush.horizontalGradient(
    listOf(
        AuroraPalette.Emerald.copy(alpha = alpha),
        AuroraPalette.Cyan.copy(alpha = alpha),
        AuroraPalette.Violet.copy(alpha = alpha)
    )
)

/** Garis tepi atas bilah bawah: gelombang aurora 2 px (garis pembatas bilah navigasi). */
internal fun Modifier.auroraTopEdge(): Modifier = this.drawWithContent {
    drawContent()
    drawLine(
        brush = auroraWave(AuroraGeometry.EDGE_ALPHA),
        start = Offset.Zero,
        end = Offset(size.width, 0f),
        strokeWidth = 2f
    )
}

/**
 * Ornamen kartu di atas pelat timbul, semuanya statis dan di BELAKANG isi: tirai emerald (alpha 0,10) di tepi atas,
 * border-subtle 1 dp, dan kilau gelombang aurora 1 dp di sisi atas. Dipasang SESUDAH `clip` bentuk kartu. Anggaran: 1
 * gradien + 1 bingkai + 1 garis.
 */
private fun Modifier.auroraOrnaments(): Modifier = this.drawWithCache {
    val w = size.width
    val h = size.height
    val radius = AuroraRadius.toPx()
    val half = AuroraFrameWidth.toPx() / 2f
    val stroke = Stroke(width = AuroraFrameWidth.toPx())
    val frameColor = AuroraPalette.BorderSubtle.copy(alpha = AuroraGeometry.FRAME_ALPHA)
    val depth = AuroraGeometry.curtainDepth(h, AuroraGeometry.CURTAIN_MAX_DP.dp.toPx())
    val curtain = Brush.verticalGradient(
        colors = listOf(
            AuroraPalette.Emerald.copy(alpha = AuroraGeometry.CURTAIN_ALPHA),
            AuroraPalette.Emerald.copy(alpha = 0f)
        ),
        startY = 0f,
        endY = depth
    )
    val sheen = auroraWave(AuroraGeometry.SHEEN_ALPHA)
    onDrawBehind {
        drawRect(curtain, size = Size(w, depth))
        drawRoundRect(
            color = frameColor,
            topLeft = Offset(half, half),
            size = Size(w - 2f * half, h - 2f * half),
            cornerRadius = CornerRadius((radius - half).coerceAtLeast(0f)),
            style = stroke
        )
        drawLine(brush = sheen, start = Offset(radius, 0.5f), end = Offset(w - radius, 0.5f), strokeWidth = 1f)
    }
}

/**
 * Pengganti [GlassCard] untuk tema Aurora Borealis: pelat TIMBUL 3D mesin `neoSurface` (ekstrusi 5 dp + bevel + rim,
 * bake otomatis) dengan tinta [AuroraInk], lalu tirai + bingkai + kilau gelombang. Parameter & isi `ColumnScope`
 * identik dgn [GlassCard].
 */
@Composable
internal fun AuroraCard(
    modifier: Modifier = Modifier,
    animateSize: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val decoration = remember {
        Modifier
            .graphicsLayer { clip = false }
            .neoSurface(AuroraRadius, NeoLevel.CARD, AuroraPlate, AuroraPlate) { 0f }
    }
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .then(decoration)
                .clip(RoundedCornerShape(AuroraRadius))
                .auroraOrnaments()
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
