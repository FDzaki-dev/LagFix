@file:Suppress("MagicNumber") // file token: angka literal (warna/dp/alpha) memang tempatnya di sini

package com.lagfix.fstrim

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

// Batch 1.4.37: tema ke-7 "Phosphor CRT" (DARK ONLY), FASE 1 dari adopsi penuh `phosphor-crt-agnostic-system.txt`
// (sistem desain agnostik; token bagian 2 dipakai PERSIS di `PhosphorPalette`, tanpa nilai karangan untuk token itu).
// Pemetaan token -> Compose: canvas/surface/elevated/recessed = tangga luminansi 4 tingkat (cekung < kanvas < pelat
// timbul; persis tangga yang dituntut mesin relief 1.4.24), ink-bright/primary/secondary/muted = tinta fosfor P31,
// accent-phosphor = primer + status aktif, accent-amber = sekunder + peringatan, radius 2/4 px -> 2/4 dp.
//
// DEPTH 3D: seluruh kartu, tombol, chip, switch, dan bilah navigasi lewat mesin relief Neo yang sama (`neoSurface`,
// kulit `PhosphorSkin`, tinta `PhosphorInk`): ekstrusi padat kanan-bawah (kartu 5 dp, kontrol 3 dp, knob 2 dp) +
// bevel fosfor kiri-atas + garis kunci rim, 0 blur/shader. Dinding ekstrusi lebih gelap dari kanvas, jadi siluet pelat
// terbaca walau kontras isi pelat-kanvas rendah.
//
// Peta fase (1 fase per giliran): [1] token + skema + relief 3D + latar + kartu berbingkai (SELESAI, CI run 99);
// [2] .crt-panel pada kartu: tabung cekung (sumur dalam), vinyet tepi kaca, scanline (Batch 1.4.38, berkas ini);
// [3] .crt-display/.crt-badge/.crt-led diterapkan ke hero Utama (Batch 1.4.39, berkas ini + HomeHero.kt); .crt-btn
// mekanis (.is-active = sumur) SUDAH dari mesin Neo (tekan/terpilih = `sunk`); .crt-slider/.crt-list tak punya pemakai
// (app tanpa Slider/daftar bergulir) jadi sengaja tak dibuat;
// [4] tes ornamen (`PhosphorGeometry`) + penyetelan GPU/jank.
//
// KONSEKUENSI TERUKUR (bukan tebakan): kontras pelat-kanvas = 1,19 (Elevated vs Canvas) dan pelat bawah-langit bawah =
// 1,12 (Surface vs Recessed), di bawah target 1,7 "pelajaran Desert" karena tangga spesifikasi sengaja low-glare.
// Jika user menilai "agak mid", naikkan `PlateTop` (turunan), JANGAN mengubah token spesifikasi.
//
// Kontras (WCAG 2.x, dijaga NeoThemeTest): semua teks >= 4,5 di atas pelat terterang (Elevated). `InkSecondary`
// (3,13 di pelat) hanya untuk garis/tepi aktif; teks kecil memakai turunan `InkSecondaryText` (5,01).
internal object PhosphorPalette {
    // --- Token spesifikasi (bagian 2 dokumen; nilai persis) ---
    val Canvas = Color(0xFF0B0F0E) // --crt-bg-canvas
    val Surface = Color(0xFF131917) // --crt-bg-surface
    val Elevated = Color(0xFF1A221F) // --crt-bg-elevated
    val Recessed = Color(0xFF070A09) // --crt-bg-recessed
    val InkBright = Color(0xFFCBE8DB) // --crt-ink-bright
    val InkPrimary = Color(0xFF84BCA2) // --crt-ink-primary = --crt-accent-phosphor
    val InkSecondary = Color(0xFF567367) // --crt-ink-secondary
    val InkMuted = Color(0xFF34473F) // --crt-ink-muted
    val Amber = Color(0xFFC99A63) // --crt-accent-amber
    val BorderSubtle = Color(0xFF1F2925) // --crt-border-subtle
    val BorderStrong = Color(0xFF31423B) // --crt-border-strong
    val GlowPhosphor = Color(0x3884BCA2) // --crt-glow-phosphor (alpha 0,22)
    val GlowAmber = Color(0x38C99A63) // --crt-glow-amber (alpha 0,22)

    // --- Turunan (BUKAN token spesifikasi; dipakai di mana token tak memenuhi kontras teks 4,5) ---
    val InkSecondaryText = Color(0xFF6D9884) // titik tengah InkSecondary-InkPrimary: 5,01 di Elevated
    val NavBar = Color(0xCC0B0F0E) // Canvas 80%
}

internal val phosphorScheme = darkColorScheme(
    primary = PhosphorPalette.InkPrimary,
    onPrimary = Color(0xFF06120D),
    primaryContainer = Color(0xFF1F3A2F),
    onPrimaryContainer = PhosphorPalette.InkBright,
    inversePrimary = Color(0xFF2C6A4F),
    secondary = PhosphorPalette.Amber,
    onSecondary = Color(0xFF2A1A07),
    secondaryContainer = Color(0xFF3F2E1A),
    onSecondaryContainer = Color(0xFFF2DDBF),
    tertiary = PhosphorPalette.InkBright,
    onTertiary = PhosphorPalette.Canvas,
    tertiaryContainer = PhosphorPalette.BorderStrong,
    onTertiaryContainer = PhosphorPalette.InkBright,
    background = PhosphorPalette.Canvas,
    onBackground = PhosphorPalette.InkBright,
    surface = PhosphorPalette.Surface,
    onSurface = PhosphorPalette.InkBright,
    surfaceVariant = PhosphorPalette.BorderSubtle,
    onSurfaceVariant = PhosphorPalette.InkSecondaryText,
    inverseSurface = PhosphorPalette.InkBright, // snackbar = pelat fosfor terang; teks 14,8:1, aksi 4,8:1
    inverseOnSurface = PhosphorPalette.Canvas,
    error = Color(0xFFE0958A),
    onError = Color(0xFF3A0A06),
    errorContainer = Color(0xFF5A1F1A),
    onErrorContainer = Color(0xFFFFDAD4),
    outline = PhosphorPalette.InkSecondary,
    outlineVariant = PhosphorPalette.BorderStrong,
    surfaceDim = PhosphorPalette.Recessed,
    surfaceBright = PhosphorPalette.Elevated,
    surfaceContainerLowest = PhosphorPalette.Recessed,
    surfaceContainerLow = PhosphorPalette.Canvas,
    surfaceContainer = PhosphorPalette.Surface,
    surfaceContainerHigh = PhosphorPalette.Elevated,
    surfaceContainerHighest = Color(0xFF222C28)
)

// Spesifikasi: accent-phosphor = "status aktif", accent-amber = "peringatan".
internal val phosphorStatusColors = StatusColors(success = PhosphorPalette.InkPrimary, warning = PhosphorPalette.Amber)

/** Tinta relief Phosphor CRT: bayangan hitam kehijauan, cahaya bevel = ink-bright (pantulan fosfor dari kiri-atas). */
internal val PhosphorInk = NeoInk(
    shadow = Color(0xFF020403),
    inset = Color(0xFF010202),
    light = PhosphorPalette.InkBright
)

/** Isi pelat kartu: Elevated (kiri-atas) -> Surface (kanan-bawah) = cembung halus, keduanya token spesifikasi. */
internal val PhosphorPlate = NeoFill(PhosphorPalette.Elevated, PhosphorPalette.Surface, PhosphorInk)

/**
 * Kulit komponen Phosphor CRT di atas mesin Neo: tombol utama fosfor (aksen tegas, teks gelap), tonal hijau-arang,
 * chip & switch senada. Kontras teks dijaga NeoThemeTest (>= 4,5 di ujung terterang gradien isi).
 */
internal val PhosphorSkin = NeoSkin(
    primary = NeoVariant(
        raised = NeoFill(PhosphorPalette.InkPrimary, Color(0xFF6B9F85), PhosphorInk),
        sunk = NeoFill(Color(0xFF5E927A), Color(0xFF6B9F85), PhosphorInk),
        text = Color(0xFF06120D)
    ),
    tonal = NeoVariant(
        raised = NeoFill(Color(0xFF26332E), Color(0xFF1F2A26), PhosphorInk),
        sunk = NeoFill(Color(0xFF0E1412), Color(0xFF131A17), PhosphorInk),
        text = PhosphorPalette.InkBright
    ),
    chip = NeoVariant(
        raised = NeoFill(Color(0xFF24302B), Color(0xFF1D2723), PhosphorInk),
        sunk = NeoFill(PhosphorPalette.Recessed, Color(0xFF0C1210), PhosphorInk),
        text = PhosphorPalette.InkPrimary,
        accent = PhosphorPalette.InkPrimary
    ),
    disabled = NeoFill(Color(0xFF1C2421), Color(0xFF171E1B), PhosphorInk),
    switch = NeoSwitchSkin(
        trackOn = NeoFill(Color(0xFF214636), Color(0xFF2F6049), PhosphorInk),
        trackOff = NeoFill(PhosphorPalette.Recessed, Color(0xFF0D1311), PhosphorInk),
        knobOn = NeoFill(PhosphorPalette.InkBright, PhosphorPalette.InkPrimary, PhosphorInk),
        knobOff = NeoFill(Color(0xFF6B8A7C), PhosphorPalette.InkSecondary, PhosphorInk)
    )
)

/** Bentuk "bezel CRT": radius spesifikasi 2 dp (kecil) dan 4 dp (sedang ke atas); tanpa asimetri. */
internal val phosphorShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(4.dp)
)

// Tipografi: spesifikasi = mono (Courier-class) untuk tampilan terminal + sans sistem untuk isi. Mono HANYA di judul
// (headline/title); isi & label tetap default M3, jadi pembungkusan baris tombol/nav/chip tidak berubah (mono ~20%
// lebih lebar; judul panjang di layar sempit sudah dijaga FitText/FitPage).
private fun TextStyle.terminal(): TextStyle =
    copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Normal, letterSpacing = 0.sp)

private val phosphorBaseTypography = Typography()
internal val phosphorTypography = phosphorBaseTypography.copy(
    headlineMedium = phosphorBaseTypography.headlineMedium.terminal(),
    headlineSmall = phosphorBaseTypography.headlineSmall.terminal(),
    titleLarge = phosphorBaseTypography.titleLarge.terminal(),
    titleMedium = phosphorBaseTypography.titleMedium.terminal()
)

private const val PHOSPHOR_BAKE_SCALE = 0.5f
private const val BACKDROP_GLOW_ALPHA = 0.07f // glow-phosphor spesifikasi (0,22) diredam ~1/3: latar low-glare

/** Penggambar latar Phosphor CRT (fase 1: kanvas gelap + pendar fosfor lembut dari atas; panel/scanline = fase 2). */
internal object PhosphorPainter {
    /** Latar penuh buram: Canvas -> Canvas -> Recessed, ditambah pendar fosfor radial di tengah-atas. */
    fun backdrop(s: DrawScope) = with(s) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(PhosphorPalette.Canvas, PhosphorPalette.Canvas, PhosphorPalette.Recessed)
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    PhosphorPalette.InkPrimary.copy(alpha = BACKDROP_GLOW_ALPHA),
                    PhosphorPalette.InkPrimary.copy(alpha = 0f)
                ),
                center = Offset(size.width * 0.50f, size.height * 0.02f),
                radius = size.height * 0.55f
            )
        )
    }
}

/**
 * Latar Phosphor CRT: digambar SEKALI ke bitmap setengah resolusi (dibangun ulang hanya bila ukuran berubah), lalu 1
 * `drawImage` per frame dengan `BlendMode.Src` (bitmap buram penuh; pola sama dengan Ember).
 */
internal fun Modifier.phosphorBackdrop(): Modifier = this.drawWithCache {
    val bw = (size.width * PHOSPHOR_BAKE_SCALE).roundToInt().coerceAtLeast(1)
    val bh = (size.height * PHOSPHOR_BAKE_SCALE).roundToInt().coerceAtLeast(1)
    val bitmap = bakeNeoBitmap(bw, bh, 0, this) { PhosphorPainter.backdrop(this) }
    val target = IntSize(size.width.roundToInt(), size.height.roundToInt())
    onDrawBehind { drawImage(bitmap, dstSize = target, blendMode = BlendMode.Src) }
}

/** Garis tepi atas bilah bawah: fosfor ke amber, memudar di kedua ujung (garis pembatas terminal .crt-bar). */
internal fun Modifier.phosphorTopEdge(): Modifier = this.drawWithContent {
    drawContent()
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(
                PhosphorPalette.InkPrimary.copy(alpha = 0.10f),
                PhosphorPalette.InkPrimary.copy(alpha = 0.55f),
                PhosphorPalette.Amber.copy(alpha = 0.45f),
                PhosphorPalette.Amber.copy(alpha = 0.10f)
            )
        ),
        start = Offset.Zero,
        end = Offset(size.width, 0f),
        strokeWidth = 2f
    )
}

/**
 * Geometri panel CRT: fungsi murni (tanpa Compose) supaya bisa diuji unit. Semua ornamen panel GELAP (tinta bayangan)
 * dan digambar DI BELAKANG isi, jadi hanya menaikkan kontras teks terang; tak ada ornamen terang di bawah teks.
 */
internal object PhosphorGeometry {
    /** Jarak scanline (dp): cukup rapat untuk kesan CRT, cukup renggang agar tak jadi moire di layar padat. */
    const val SCAN_SPACING_DP = 3f
    const val SCAN_ALPHA = 0.16f

    /** Vinyet tepi kaca: gelap [VIGNETTE_ALPHA] di tepi, memudar ke 0 sedalam maks [VIGNETTE_MAX_DP]. */
    const val VIGNETTE_ALPHA = 0.40f
    const val VIGNETTE_MAX_DP = 20f
    const val VIGNETTE_FRACTION = 0.35f

    /** Sumur tabung cekung: pita gelap [WELL_DEPTH_DP] kiri+atas, digeser [BEZEL_DP] ke dalam (bevel tak tertutup). */
    const val WELL_DEPTH_DP = 3f
    const val WELL_ALPHA = 0.55f
    const val BEZEL_DP = 2f

    /** Sumur kotak `.crt-display`: lebih tipis dari panel (teks dekat tepi); halo LED = glow spesifikasi (0,22). */
    const val DISPLAY_WELL_DP = 2f
    const val LED_HALO_ALPHA = 0.22f

    /** Posisi y (px) tiap scanline untuk tinggi [height]: tengah tiap jalur [spacing]; semuanya di [0, height). */
    fun scanlineYs(height: Float, spacing: Float): FloatArray {
        if (spacing <= 0f || height <= 0f) return FloatArray(0)
        return FloatArray((height / spacing).toInt()) { (it + 0.5f) * spacing }
    }

    /** Kedalaman vinyet (px): [maxPx], tapi tak lebih dari [VIGNETTE_FRACTION] sisi terpendek (kartu kecil). */
    fun vignetteDepth(width: Float, height: Float, maxPx: Float): Float =
        minOf(maxPx, minOf(width, height) * VIGNETTE_FRACTION)
}

private val PhosphorRadius = 4.dp
private val PhosphorFrameWidth = 1.dp
private const val FRAME_ALPHA = 0.60f
private const val SHEEN_ALPHA = 0.14f

private val LedBox = 14.dp
private const val LED_CORE_FRACTION = 0.57f // inti lampu = 8 dp dari kotak 14 dp
private const val LED_OFF_ALPHA = 0.5f

/**
 * `.crt-display` (kotak cekung teks): isi `Recessed` + sumur tabung (pita gelap kiri+atas) + bingkai hairline [edge].
 * Seluruhnya digambar DI BELAKANG isi dan GELAP, jadi teks terang/tinta fosfor di atasnya justru lebih kontras dari
 * di pelat kartu. Satu `drawWithCache`, tanpa blur/shader. Dipakai juga sbg `.crt-badge` (bingkai berwarna status).
 */
internal fun Modifier.phosphorDisplay(edge: Color = PhosphorPalette.BorderStrong): Modifier = this.drawWithCache {
    val radius = PhosphorRadius.toPx()
    val half = PhosphorFrameWidth.toPx() / 2f
    val stroke = Stroke(width = PhosphorFrameWidth.toPx())
    val well = PhosphorInk.inset.copy(alpha = PhosphorGeometry.WELL_ALPHA)
    onDrawBehind {
        drawRoundRect(color = PhosphorPalette.Recessed, cornerRadius = CornerRadius(radius))
        drawWellInset(radius, PhosphorGeometry.DISPLAY_WELL_DP, well)
        drawRoundRect(
            color = edge,
            topLeft = Offset(half, half),
            size = Size(size.width - 2f * half, size.height - 2f * half),
            cornerRadius = CornerRadius((radius - half).coerceAtLeast(0f)),
            style = stroke
        )
    }
}

/**
 * `.crt-led`: titik lampu [tint] (fosfor = sukses, amber = peringatan) dengan halo glow-spesifikasi (alpha 0,22) bila
 * [lit]; padam = inti redup `InkMuted`. Dua lingkaran terisi, tanpa blur. Dekoratif: arti status selalu ada di teks
 * sebelahnya, jadi tak masuk semantik TalkBack.
 */
@Composable
internal fun PhosphorLed(tint: Color, modifier: Modifier = Modifier, lit: Boolean = true, diameter: Dp = LedBox) {
    Box(
        modifier
            .size(diameter)
            .drawBehind {
                if (lit) drawCircle(tint.copy(alpha = PhosphorGeometry.LED_HALO_ALPHA))
                drawCircle(
                    color = if (lit) tint else PhosphorPalette.InkMuted.copy(alpha = LED_OFF_ALPHA),
                    radius = this.size.minDimension * LED_CORE_FRACTION / 2f
                )
            }
    )
}

/** Vinyet tepi kaca: empat pita gradien gelap ke dalam (sudut menumpuk = lebih gelap, seperti tabung sungguhan). */
private fun DrawScope.drawVignette(depth: Float) {
    val dark = PhosphorInk.shadow.copy(alpha = PhosphorGeometry.VIGNETTE_ALPHA)
    val clear = PhosphorInk.shadow.copy(alpha = 0f)
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(dark, clear), startY = 0f, endY = depth), size = Size(w, depth))
    drawRect(
        Brush.verticalGradient(listOf(clear, dark), startY = h - depth, endY = h),
        topLeft = Offset(0f, h - depth),
        size = Size(w, depth)
    )
    drawRect(Brush.horizontalGradient(listOf(dark, clear), startX = 0f, endX = depth), size = Size(depth, h))
    drawRect(
        Brush.horizontalGradient(listOf(clear, dark), startX = w - depth, endX = w),
        topLeft = Offset(w - depth, 0f),
        size = Size(depth, h)
    )
}

/** Semua scanline dalam SATU operasi gambar (`drawPoints`, pasangan titik = satu garis). */
private fun DrawScope.drawScanlines(lines: List<Offset>, strokePx: Float) {
    drawPoints(
        points = lines,
        pointMode = PointMode.Lines,
        color = PhosphorInk.shadow.copy(alpha = PhosphorGeometry.SCAN_ALPHA),
        strokeWidth = strokePx
    )
}

/**
 * Ornamen kartu di atas pelat timbul, semuanya statis dan di BELAKANG isi: (fase 2) vinyet tepi kaca, scanline, dan
 * sumur tabung cekung (pita gelap kiri+atas digeser [PhosphorGeometry.BEZEL_DP] ke dalam supaya bevel pelat tetap
 * terlihat: timbul di luar, cekung di dalam); (fase 1) bingkai hairline `BorderStrong` dan kilau fosfor sisi atas.
 * Dipasang SESUDAH `clip` bentuk kartu. Anggaran: 4 gradien + 1 `drawPoints` + 1 sumur + bingkai + kilau.
 */
private fun Modifier.phosphorOrnaments(): Modifier = this.drawWithCache {
    val w = size.width
    val h = size.height
    val half = PhosphorFrameWidth.toPx() / 2f
    val radius = PhosphorRadius.toPx()
    val frameColor = PhosphorPalette.BorderStrong.copy(alpha = FRAME_ALPHA)
    val stroke = Stroke(width = PhosphorFrameWidth.toPx())
    val sheen = Brush.horizontalGradient(
        listOf(
            PhosphorPalette.InkBright.copy(alpha = 0f),
            PhosphorPalette.InkBright.copy(alpha = SHEEN_ALPHA),
            PhosphorPalette.InkBright.copy(alpha = 0f)
        )
    )
    val vignette = PhosphorGeometry.vignetteDepth(w, h, PhosphorGeometry.VIGNETTE_MAX_DP.dp.toPx())
    val scanlines = PhosphorGeometry.scanlineYs(h, PhosphorGeometry.SCAN_SPACING_DP.dp.toPx())
        .flatMap { y -> listOf(Offset(0f, y), Offset(w, y)) }
    val scanStroke = 0.5.dp.toPx().coerceAtLeast(1f)
    val bezel = PhosphorGeometry.BEZEL_DP.dp.toPx()
    val wellColor = PhosphorInk.inset.copy(alpha = PhosphorGeometry.WELL_ALPHA)
    onDrawBehind {
        drawVignette(vignette)
        drawScanlines(scanlines, scanStroke)
        inset(bezel) { drawWellInset((radius - bezel).coerceAtLeast(0f), PhosphorGeometry.WELL_DEPTH_DP, wellColor) }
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
 * Pengganti [GlassCard] untuk tema Phosphor CRT: pelat TIMBUL 3D mesin `neoSurface` (ekstrusi 5 dp + bevel + rim,
 * bake otomatis) dengan tinta [PhosphorInk], lalu bingkai + kilau. Parameter & isi `ColumnScope` identik dgn
 * [GlassCard].
 */
@Composable
internal fun PhosphorCard(
    modifier: Modifier = Modifier,
    animateSize: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val decoration = remember {
        Modifier
            .graphicsLayer { clip = false }
            .neoSurface(PhosphorRadius, NeoLevel.CARD, PhosphorPlate, PhosphorPlate) { 0f }
    }
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .then(decoration)
                .clip(RoundedCornerShape(PhosphorRadius))
                .phosphorOrnaments()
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
