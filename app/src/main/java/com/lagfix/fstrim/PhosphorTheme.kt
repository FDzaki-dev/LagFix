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
// Peta fase (1 fase per giliran): [1] token + skema + relief 3D + latar + kartu berbingkai (berkas ini);
// [2] primitif panel: .crt-panel (tabung cekung, vinyet, scanline), .crt-bar, .crt-display, .crt-badge;
// [3] .crt-btn mekanis (.is-active), .crt-led, .crt-slider fader, .crt-list; [4] tes kontras ornamen + penyetelan.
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

private val PhosphorRadius = 4.dp
private val PhosphorFrameWidth = 1.dp
private const val FRAME_ALPHA = 0.60f
private const val SHEEN_ALPHA = 0.14f

/**
 * Ornamen kartu fase 1 di atas pelat timbul: bingkai hairline `BorderStrong` dan kilau fosfor sisi atas (2 operasi
 * gambar per kartu di luar pelat). Dipasang SESUDAH `clip` bentuk kartu. Statis. Tabung cekung, vinyet, dan scanline
 * `.crt-panel` menyusul di fase 2.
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
    onDrawBehind {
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
