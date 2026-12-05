@file:Suppress("MagicNumber") // file token: angka literal (warna/dp/alpha) memang tempatnya di sini

package com.lagfix.fstrim

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import kotlin.math.roundToInt

// v142: tema ke-2 "Neo Burgundy" (Neumorphism, DARK ONLY). Dipilih user di Pengaturan > Tampilan; Glass tetap default.
//
// Prinsip (keputusan user: realistis, BUKAN trik cahaya murahan yang menyatu dgn latar):
// 1. Pelat timbul SELALU beda nada dgn latar (pelat lebih terang; rasio kontras plat/latar dijaga tes), jadi tak
//    "nyaru" walau bayangan gelap tak terlihat di AMOLED.
// 2. Satu sumber cahaya (kiri-atas) konsisten: bayangan jatuh ke kanan-bawah, tepi pelat memantulkan cahaya di
//    kiri-atas dan gelap di kanan-bawah (bevel 1,2dp), permukaan sedikit cembung (gradien diagonal halus).
// 3. Bayangan = DUA lapis fisik (ambient lebar-lembut + kontak sempit-tegas), keduanya hitam-anggur. TANPA bayangan
//    putih/terang tandingan (itulah trik murahan yg membuat pelat menyatu dgn latar).
// 4. Cekung (sumur) = gradien lebih gelap + bayangan dalam berjenjang dari tepi kiri-atas + bibir terang tipis di
//    kanan-bawah. Dipakai utk lencana, trek switch, chip terpilih, dan tombol saat ditekan.
// Semua digambar statis dgn jenjang bentuk (drawRoundRect), tanpa BlurMaskFilter/dependency/animasi abadi.
//
// Palet: burgundy (primer) + sage (sekunder, tenang & senada) + champagne (aksen tersier, tipis). Teks gading hangat.
// Kontras (WCAG 2.x, dihitung skrip; dijaga NeoThemeTest): onSurface 11.1, onSurfaceVariant 7.1, primary 5.7,
// secondary 7.3, tertiary 8.2, error 6.8, success 7.4, warning 7.7 (semua di atas pelat terterang); tombol
// burgundy teks gading >= 6.6; knob switch vs trek >= 3.2.
internal object NeoPalette {
    val BackdropTop = Color(0xFF2C1B20)
    val BackdropBottom = Color(0xFF1F1115)
    val PlateTop = Color(0xFF3E2830)
    val PlateBottom = Color(0xFF2F1E24)
    val ControlTop = Color(0xFF3A252C)
    val ControlBottom = Color(0xFF2E1D23)
    val WellTop = Color(0xFF1A0D11)
    val WellBottom = Color(0xFF26161B)
    val Shadow = Color(0xFF0A0407)
    val InsetShadow = Color(0xFF07020A)
    val Highlight = Color(0xFFFFE8E0)
    val Ivory = Color(0xFFF1E7DB)
    val Muted = Color(0xFFC9B8B2)
    val Rose = Color(0xFFDA95A1)
    val Sage = Color(0xFFB5C2AA)
    val SageText = Color(0xFFE3EDD8)
    val Champagne = Color(0xFFDCC79C)
    val BurgundyTop = Color(0xFF8E2C45)
    val BurgundyBottom = Color(0xFF611828)
    val BurgundyPressedTop = Color(0xFF4A1626)
    val BurgundyPressedBottom = Color(0xFF5A1D30)
    val SageTop = Color(0xFF46543F)
    val SageBottom = Color(0xFF34402F)
    val SagePressedTop = Color(0xFF2A3326)
    val SagePressedBottom = Color(0xFF34402F)
    val DisabledTop = Color(0xFF35252B)
    val DisabledBottom = Color(0xFF2D1F24)
    val TrackOnTop = Color(0xFF3A0F1C)
    val TrackOnBottom = Color(0xFF4A1626)
    val KnobOnTop = Color(0xFFD86A86)
    val KnobOnBottom = Color(0xFFBE5270)
    val KnobOffTop = Color(0xFF948082)
    val KnobOffBottom = Color(0xFF7C696D)
    val NavBar = Color(0xFF2A1A20)
    val Success = Color(0xFF9CCB9F)
    val Warning = Color(0xFFE6BE6A)
}

internal val neoScheme = darkColorScheme(
    primary = NeoPalette.Rose,
    onPrimary = Color(0xFF2E0A15),
    primaryContainer = Color(0xFF6B1A2D),
    onPrimaryContainer = Color(0xFFF8DCE1),
    inversePrimary = NeoPalette.Rose,
    secondary = NeoPalette.Sage,
    onSecondary = Color(0xFF1F2B1B),
    secondaryContainer = Color(0xFF34402F),
    onSecondaryContainer = Color(0xFFE0EBD5),
    tertiary = NeoPalette.Champagne,
    onTertiary = Color(0xFF2E2410),
    tertiaryContainer = Color(0xFF4D3F1F),
    onTertiaryContainer = Color(0xFFF4E6C4),
    background = Color(0xFF241519),
    onBackground = NeoPalette.Ivory,
    surface = Color(0xFF2B1B20),
    onSurface = NeoPalette.Ivory,
    surfaceVariant = Color(0xFF3A262D),
    onSurfaceVariant = NeoPalette.Muted,
    inverseSurface = Color(0xFF4A323C), // v145: snackbar = pelat anggur (bukan krem terang); ivory 9,5 / rose 4,9
    inverseOnSurface = NeoPalette.Ivory,
    error = Color(0xFFF5A29A),
    onError = Color(0xFF3A0A08),
    errorContainer = Color(0xFF5C1F1B),
    onErrorContainer = Color(0xFFFFDAD5),
    outline = Color(0xFF9A8680),
    outlineVariant = Color(0xFF4A3439),
    surfaceDim = Color(0xFF1F1115),
    surfaceBright = Color(0xFF46303A),
    surfaceContainerLowest = Color(0xFF1D1013),
    surfaceContainerLow = Color(0xFF271A1D),
    surfaceContainer = NeoPalette.PlateBottom,
    surfaceContainerHigh = Color(0xFF36232A),
    surfaceContainerHighest = NeoPalette.PlateTop
)

internal val neoStatusColors = StatusColors(success = NeoPalette.Success, warning = NeoPalette.Warning)

internal val neoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

// --- Tipografi -----------------------------------------------------------------------------------
// Judul = TeX Gyre Chorus (kaligrafi Chancery miring; jarang dipakai, kesan kertas surat tua). Isi/label = Caladea
// (serif layar yang tegas, bukan Roboto). Font DI-BUNDLE UTUH di res/font (lisensi: docs/licenses/FONTS.md).
// Bobot: Chorus hanya satu bobot -> semua gaya judul meminta Normal (tanpa faux-bold); Caladea punya Normal & Bold.
private val neoTitleFont = FontFamily(Font(R.font.neo_title, FontWeight.Normal))
private val neoBodyFont = FontFamily(
    Font(R.font.neo_body, FontWeight.Normal),
    Font(R.font.neo_body_bold, FontWeight.Bold)
)

private fun neoStyle(font: FontFamily, size: Int, line: Int, weight: FontWeight, track: Float): TextStyle =
    TextStyle(
        fontFamily = font,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = track.sp
    )

internal val neoTypography = Typography(
    displayLarge = neoStyle(neoTitleFont, 57, 64, FontWeight.Normal, 0f),
    displayMedium = neoStyle(neoTitleFont, 45, 52, FontWeight.Normal, 0f),
    displaySmall = neoStyle(neoTitleFont, 36, 44, FontWeight.Normal, 0f),
    headlineLarge = neoStyle(neoTitleFont, 32, 40, FontWeight.Normal, 0f),
    headlineMedium = neoStyle(neoTitleFont, 28, 36, FontWeight.Normal, 0f),
    headlineSmall = neoStyle(neoTitleFont, 24, 32, FontWeight.Normal, 0f),
    titleLarge = neoStyle(neoTitleFont, 26, 32, FontWeight.Normal, 0.2f),
    titleMedium = neoStyle(neoTitleFont, 20, 26, FontWeight.Normal, 0.2f),
    titleSmall = neoStyle(neoBodyFont, 16, 22, FontWeight.Bold, 0.2f),
    bodyLarge = neoStyle(neoBodyFont, 17, 24, FontWeight.Normal, 0.2f),
    bodyMedium = neoStyle(neoBodyFont, 15, 21, FontWeight.Normal, 0.2f),
    bodySmall = neoStyle(neoBodyFont, 13, 18, FontWeight.Normal, 0.3f),
    labelLarge = neoStyle(neoBodyFont, 15, 20, FontWeight.Bold, 0.6f),
    labelMedium = neoStyle(neoBodyFont, 13, 18, FontWeight.Normal, 0.6f),
    labelSmall = neoStyle(neoBodyFont, 12, 16, FontWeight.Normal, 0.6f)
)

// --- Latar ---------------------------------------------------------------------------------------
// Gradien vertikal anggur-gelap + cahaya lembut kiri-atas (sumber cahaya) + peredam gelap kanan-bawah.
// v145: digambar SEKALI ke bitmap kecil (1/8 resolusi; gradien mulus, aman di-upscale) lalu 1 draw bitmap per frame,
// menggantikan 3 pass gradien layar-penuh (hemat fill-rate GPU saat scroll). Cache dibangun ulang bila ukuran berubah.
private const val BACKDROP_DOWNSCALE = 8

internal fun Modifier.neoBackdrop(): Modifier = this.drawWithCache {
    val bw = (size.width / BACKDROP_DOWNSCALE).roundToInt().coerceAtLeast(1)
    val bh = (size.height / BACKDROP_DOWNSCALE).roundToInt().coerceAtLeast(1)
    val bitmap = ImageBitmap(bw, bh)
    CanvasDrawScope().draw(this, layoutDirection, Canvas(bitmap), Size(bw.toFloat(), bh.toFloat())) {
        val reach = size.maxDimension
        drawRect(Brush.verticalGradient(listOf(NeoPalette.BackdropTop, NeoPalette.BackdropBottom)))
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(NeoPalette.Highlight.copy(alpha = 0.06f), NeoPalette.Highlight.copy(alpha = 0f)),
                center = Offset(size.width * 0.1f, size.height * 0.05f),
                radius = reach * 0.9f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.28f), Color.Black.copy(alpha = 0f)),
                center = Offset(size.width, size.height),
                radius = reach * 0.9f
            )
        )
    }
    val target = IntSize(size.width.roundToInt(), size.height.roundToInt())
    onDrawBehind { drawImage(bitmap, dstSize = target) }
}

// --- Relief: bayangan, pelat, bevel, sumur ---------------------------------------------------------
/**
 * Satu lapis bayangan. `alphas` dihitung SEKALI (bukan per gambar). `coreWidth` = lebar cincin inti (dp): cukup
 * menjangkau dari tepi luar inti sampai wilayah yg PASTI tertutup pelat (translasi hypot(dx, dy) + 1 langkah margin),
 * jadi bagian inti di bawah pelat tak digambar (dulu persegi penuh = overdraw sia-sia).
 */
internal class ShadowSpec(val dx: Dp, val dy: Dp, val blur: Dp, val spread: Dp, val peak: Float, val steps: Int) {
    val alphas: List<Float> = shadowBandAlphas(steps, peak)
    val coreWidth: Dp = (hypot(dx.value, dy.value) + 2f * blur.value / steps + spread.value).dp
}

/** Tingkat ketinggian pelat: kartu (tinggi), kontrol (tombol/chip), knob (kecil). `relief` = skala kedalaman sumur. */
internal enum class NeoLevel(val ambient: ShadowSpec, val contact: ShadowSpec, val relief: Float) {
    CARD(
        ShadowSpec(8.dp, 10.dp, 16.dp, (-5).dp, 0.50f, 8),
        ShadowSpec(2.5.dp, 3.5.dp, 5.dp, (-1).dp, 0.55f, 5),
        1f
    ),
    CONTROL(
        ShadowSpec(4.dp, 5.dp, 9.dp, (-3).dp, 0.45f, 6),
        ShadowSpec(1.5.dp, 2.dp, 3.dp, (-0.5).dp, 0.50f, 4),
        0.8f
    ),
    KNOB(
        ShadowSpec(2.dp, 3.dp, 5.dp, (-1.5).dp, 0.45f, 5),
        ShadowSpec(1.dp, 1.5.dp, 2.dp, 0.dp, 0.50f, 3),
        0.8f
    )
}

/** Warna relief satu tema: bayangan jatuh, bayangan dalam sumur, dan pantulan cahaya tepi (Batch 1.3.0). */
internal class NeoInk(val shadow: Color, val inset: Color, val light: Color)

internal val WineInk = NeoInk(NeoPalette.Shadow, NeoPalette.InsetShadow, NeoPalette.Highlight)

/** Pasangan warna gradien pelat (kiri-atas -> kanan-bawah) + tinta relief ([ink]; bawaan = anggur Neo). */
internal class NeoFill(val top: Color, val bottom: Color, val ink: NeoInk = WineInk)

private val BevelWidth = 1.2.dp
private val InsetReach = 7.dp
private val InsetShiftX = 2.5.dp
private val InsetShiftY = 3.dp
private val LipWidth = 1.2.dp
private val NavShadowReach = 14.dp
// Batch 1.1.0: nilai asli (10 goresan, 0,075) dipulihkan; sejak bake (NeoBake.kt) goresan = ongkos CPU sekali.
private const val INSET_STEPS = 10
private const val INSET_STEP_ALPHA = 0.075f

/**
 * Alpha tiap PITA bayangan, dari pita TERDALAM (indeks 0) ke terluar. Pita i (1 = terdalam) membentang sampai jarak
 * blur*i/steps dari tepi dgn alpha peak*(1-t)^2 (t = (i-0.5)/steps): kepekatan turun halus (mendekati Gaussian)
 * tanpa BlurMaskFilter. Pita tak saling menumpuk -> tiap piksel digambar ~1x (bukan N lapis). Murni (diuji unit).
 */
internal fun shadowBandAlphas(steps: Int, peak: Float): List<Float> = List(steps) { k ->
    val t = (k + 0.5f) / steps
    peak * (1f - t) * (1f - t)
}

// Inti = cincin tebal (bukan persegi penuh) + (N-1) cincin tipis non-tumpang-tindih. `strength` 0..1 meredam alpha
// (dipakai saat pelat menekan ke bawah). Alpha efektif per wilayah = pita bertingkat, sama dgn tumpukan lapis lama.
private fun DrawScope.drawShadowBands(spec: ShadowSpec, radius: Float, strength: Float, ink: NeoInk) {
    val dx = spec.dx.toPx()
    val dy = spec.dy.toPx()
    val step = spec.blur.toPx() / spec.steps
    val spread = spec.spread.toPx()
    val coreWidth = spec.coreWidth.toPx()
    val coreCenter = step + spread - coreWidth / 2f
    drawRoundRect(
        color = ink.shadow.copy(alpha = spec.alphas[0] * strength),
        topLeft = Offset(dx - coreCenter, dy - coreCenter),
        size = Size(size.width + 2f * coreCenter, size.height + 2f * coreCenter),
        cornerRadius = CornerRadius((radius + coreCenter).coerceAtLeast(0f)),
        style = Stroke(width = coreWidth)
    )
    for (i in 1 until spec.steps) {
        val center = step * (i + 0.5f) + spread
        drawRoundRect(
            color = ink.shadow.copy(alpha = spec.alphas[i] * strength),
            topLeft = Offset(dx - center, dy - center),
            size = Size(size.width + 2f * center, size.height + 2f * center),
            cornerRadius = CornerRadius((radius + center).coerceAtLeast(0f)),
            style = Stroke(width = step)
        )
    }
}

// Tepi pelat: pantulan cahaya hangat di kiri-atas, gelap di kanan-bawah. Antar-warna memakai RGB yg sama dgn alpha 0
// (bukan Transparent hitam) supaya tak ada pinggiran abu-abu.
private fun DrawScope.drawBevel(radius: Float, strength: Float, ink: NeoInk) {
    val width = BevelWidth.toPx()
    val half = width / 2f
    val hi = ink.light.copy(alpha = 0.22f * strength)
    val lo = Color.Black.copy(alpha = 0.38f * strength)
    drawRoundRect(
        brush = Brush.linearGradient(
            0f to hi,
            0.45f to hi.copy(alpha = 0f),
            0.55f to lo.copy(alpha = 0f),
            1f to lo,
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        ),
        topLeft = Offset(half, half),
        size = Size(size.width - width, size.height - width),
        cornerRadius = CornerRadius((radius - half).coerceAtLeast(0f)),
        style = Stroke(width = width)
    )
}

// Relief cekung di DALAM bentuk (dipanggil di dalam clipPath): bayangan dalam berjenjang yg digeser ke kanan-bawah
// (jadi menebal di tepi kiri-atas) + bibir terang tipis di tepi kanan-bawah. `depth` 0..1 menskalakan semuanya.
private fun DrawScope.drawInsetRelief(radius: Float, depth: Float, ink: NeoInk) {
    val reach = InsetReach.toPx() * depth
    val shade = ink.inset.copy(alpha = INSET_STEP_ALPHA * depth)
    translate(InsetShiftX.toPx() * depth, InsetShiftY.toPx() * depth) {
        for (i in INSET_STEPS downTo 1) {
            drawRoundRect(
                color = shade,
                cornerRadius = CornerRadius(radius),
                style = Stroke(width = reach * i / INSET_STEPS)
            )
        }
    }
    val lip = LipWidth.toPx()
    val lipHi = ink.light.copy(alpha = 0.16f * depth)
    drawRoundRect(
        brush = Brush.linearGradient(
            0f to lipHi.copy(alpha = 0f),
            0.45f to lipHi.copy(alpha = 0f),
            1f to lipHi,
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        ),
        topLeft = Offset(lip / 2f, lip / 2f),
        size = Size(size.width - lip, size.height - lip),
        cornerRadius = CornerRadius((radius - lip / 2f).coerceAtLeast(0f)),
        style = Stroke(width = lip)
    )
}

/**
 * Permukaan neumorphic satu-pintu. `depth()` = fraksi tenggelam 0 (timbul) .. 1 (cekung), DIBACA DI FASE GAMBAR
 * (State dari animasi -> hanya gambar ulang, tanpa recomposition). 0 = bayangan ambient+kontak + isi cembung + bevel;
 * 1 = isi sumur + relief dalam; di antaranya = peralihan mulus (tekan/pilih terasa taktil). Isi tak dipotong.
 */
internal fun Modifier.neoSurface(
    radius: Dp,
    level: NeoLevel,
    raised: NeoFill,
    sunk: NeoFill,
    depth: () -> Float
): Modifier = this.drawWithCache {
    // Batch 1.1.0: bitmap bake (NeoBake.kt) bila siap; selain itu gambar langsung `drawNeoSurface`.
    val baker = NeoSurfaceBaker(this, size, radius, level, raised, sunk)
    onDrawBehind { baker.draw(this, depth()) }
}

/** Gambar langsung satu pelat NEO pada kedalaman [d] (0 timbul .. 1 cekung); dipakai juga untuk membake bitmap. */
internal fun DrawScope.drawNeoSurface(r: Float, level: NeoLevel, raised: NeoFill, sunk: NeoFill, d: Float) {
    val ink = raised.ink
    if (d < 1f) {
        drawShadowBands(level.ambient, r, 1f - d, ink)
        drawShadowBands(level.contact, r, 1f - d, ink)
    }
    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(lerp(raised.top, sunk.top, d), lerp(raised.bottom, sunk.bottom, d)),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        ),
        cornerRadius = CornerRadius(r)
    )
    if (d < 1f) drawBevel(r, 1f - d, ink)
    if (d > 0f) {
        val bounds = RoundRect(0f, 0f, size.width, size.height, CornerRadius(r))
        clipPath(Path().apply { addRoundRect(bounds) }) { drawInsetRelief(r, d * level.relief, ink) }
    }
}

/** Pelat TIMBUL statis (kartu, knob). */
internal fun Modifier.neoRaised(
    radius: Dp,
    level: NeoLevel,
    top: Color,
    bottom: Color,
    ink: NeoInk = WineInk
): Modifier = this.neoSurface(radius, level, NeoFill(top, bottom, ink), NeoFill(top, bottom, ink)) { 0f }

/** Sumur CEKUNG statis (lencana, trek switch). */
internal fun Modifier.neoInset(
    radius: Dp,
    level: NeoLevel = NeoLevel.CARD,
    top: Color = NeoPalette.WellTop,
    bottom: Color = NeoPalette.WellBottom,
    ink: NeoInk = WineInk
): Modifier = this.neoSurface(radius, level, NeoFill(top, bottom, ink), NeoFill(top, bottom, ink)) { 1f }

// Bilah navigasi: bayangan naik ke atas (bar terangkat dari latar) + garis cahaya di tepi atas.
internal fun Modifier.neoTopEdge(): Modifier = this.drawWithContent {
    drawContent()
    val reach = NavShadowReach.toPx()
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(NeoPalette.Shadow.copy(alpha = 0f), NeoPalette.Shadow.copy(alpha = 0.34f)),
            startY = -reach,
            endY = 0f
        ),
        topLeft = Offset(0f, -reach),
        size = Size(size.width, reach)
    )
    drawLine(
        color = NeoPalette.Highlight.copy(alpha = 0.18f),
        start = Offset.Zero,
        end = Offset(size.width, 0f),
        strokeWidth = 2f
    )
}

// --- Komponen --------------------------------------------------------------------------------------
private val CardRadius = 24.dp
private val ControlRadius = 18.dp
private val ChipRadius = 16.dp
private val SwitchTrackWidth = 52.dp
private val SwitchTrackHeight = 30.dp
private val SwitchKnob = 24.dp
private val SwitchPad = 3.dp
private const val PRESS_MS = 90

private val CardFill = NeoFill(NeoPalette.PlateTop, NeoPalette.PlateBottom)
private val ChipRaised = NeoFill(NeoPalette.ControlTop, NeoPalette.ControlBottom)
private val ChipSunk = NeoFill(NeoPalette.WellTop, NeoPalette.WellBottom)
private val BurgundyRaised = NeoFill(NeoPalette.BurgundyTop, NeoPalette.BurgundyBottom)
private val BurgundySunk = NeoFill(NeoPalette.BurgundyPressedTop, NeoPalette.BurgundyPressedBottom)
private val SageRaised = NeoFill(NeoPalette.SageTop, NeoPalette.SageBottom)
private val SageSunk = NeoFill(NeoPalette.SagePressedTop, NeoPalette.SagePressedBottom)
private val DisabledFill = NeoFill(NeoPalette.DisabledTop, NeoPalette.DisabledBottom)

/** Satu nada tombol/chip: isi timbul, isi cekung (ditekan/terpilih), warna teks, dan warna aksen terpilih. */
internal class NeoVariant(val raised: NeoFill, val sunk: NeoFill, val text: Color, val accent: Color = text)

/** Trek dan knob switch (hidup/mati). */
internal class NeoSwitchSkin(val trackOn: NeoFill, val trackOff: NeoFill, val knobOn: NeoFill, val knobOff: NeoFill)

/**
 * Kulit komponen Neo satu tema (Batch 1.3.0): Neo = anggur ([WineSkin]); Midnight Forest = zamrud/ultramarine
 * (`ForestSkin`). Komponen membaca [LocalNeoSkin]; nilai bawaan = tampilan Neo lama, byte-identik.
 */
internal class NeoSkin(
    val primary: NeoVariant,
    val tonal: NeoVariant,
    val chip: NeoVariant,
    val disabled: NeoFill,
    val switch: NeoSwitchSkin
)

internal val WineSkin = NeoSkin(
    primary = NeoVariant(BurgundyRaised, BurgundySunk, NeoPalette.Ivory),
    tonal = NeoVariant(SageRaised, SageSunk, NeoPalette.SageText),
    chip = NeoVariant(ChipRaised, ChipSunk, NeoPalette.Muted, NeoPalette.Rose),
    disabled = DisabledFill,
    switch = NeoSwitchSkin(
        trackOn = NeoFill(NeoPalette.TrackOnTop, NeoPalette.TrackOnBottom),
        trackOff = NeoFill(NeoPalette.WellTop, NeoPalette.WellBottom),
        knobOn = NeoFill(NeoPalette.KnobOnTop, NeoPalette.KnobOnBottom),
        knobOff = NeoFill(NeoPalette.KnobOffTop, NeoPalette.KnobOffBottom)
    )
)

internal val LocalNeoSkin = staticCompositionLocalOf { WineSkin }

/**
 * Pengganti [GlassCard] utk tema Neo: kartu pelat timbul. Parameter & isi `ColumnScope` identik.
 * v145: dekorasi (bayangan+pelat) punya LAYER sendiri & modifier di-`remember` -> animasi/ubah ukuran satu kartu tak
 * merekam ulang dekorasi kartu lain, dan isi kartu (layer `clip` terpisah) tak memicu rekam ulang dekorasi.
 */
@Composable
internal fun NeoCard(
    modifier: Modifier = Modifier,
    animateSize: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val sprites = LocalReliefSprites.current
    val decoration = remember {
        Modifier
            .graphicsLayer { clip = false }
            .neoSurface(CardRadius, NeoLevel.CARD, CardFill, CardFill) { 0f }
    }
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .then(decoration)
                .clip(RoundedCornerShape(CardRadius))
                .reliefOrnament(sprites)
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

internal enum class NeoTone { BURGUNDY, SAGE }

/** Tombol Neo: pelat timbul (burgundy = utama, sage = tonal); ditekan -> tenggelam mulus jadi cekung. Tanpa ripple. */
@Composable
internal fun NeoButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: NeoTone = NeoTone.BURGUNDY,
    content: @Composable RowScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink = animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = tween(durationMillis = PRESS_MS),
        label = "neoPress"
    )
    val skin = LocalNeoSkin.current
    val palette = if (tone == NeoTone.BURGUNDY) skin.primary else skin.tonal
    val raised = if (enabled) palette.raised else skin.disabled
    val sunk = if (enabled) palette.sunk else skin.disabled
    val level = if (enabled) NeoLevel.CONTROL else NeoLevel.KNOB
    val surface = remember(raised, sunk, level) {
        Modifier.neoSurface(ControlRadius, level, raised, sunk) { sink.value }
    }
    val contentColor = if (enabled) palette.text else skin.primary.text.copy(alpha = 0.38f)
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(surface)
            .clip(RoundedCornerShape(ControlRadius))
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) { content() }
        }
    }
}

/** Chip Neo: tak terpilih = pelat timbul kecil; terpilih (atau ditekan) = tenggelam mulus jadi sumur, teks rose. */
@Composable
internal fun NeoChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink = animateFloatAsState(
        targetValue = if (selected || pressed) 1f else 0f,
        animationSpec = tween(durationMillis = PRESS_MS),
        label = "neoChip"
    )
    val chip = LocalNeoSkin.current.chip
    val surface = remember(chip) {
        Modifier.neoSurface(ChipRadius, NeoLevel.CONTROL, chip.raised, chip.sunk) { sink.value }
    }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(surface)
            .clip(RoundedCornerShape(ChipRadius))
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val tint = if (selected) chip.accent else chip.text
        CompositionLocalProvider(LocalContentColor provides tint) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge, label)
        }
    }
}

/** Switch Neo (visual saja; sentuhan ditangani `toggleable` di pemanggil): trek cekung + knob timbul. */
@Composable
internal fun NeoSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val travel = SwitchTrackWidth - SwitchKnob - SwitchPad * 2
    val shift by animateDpAsState(
        targetValue = if (checked) travel else 0.dp,
        animationSpec = tween(durationMillis = LagMotion.FADE_MS),
        label = "neoKnob"
    )
    val skin = LocalNeoSkin.current.switch
    val track = if (checked) skin.trackOn else skin.trackOff
    val knob = if (checked) skin.knobOn else skin.knobOff
    Box(
        modifier
            .size(width = SwitchTrackWidth, height = SwitchTrackHeight)
            .neoInset(SwitchTrackHeight / 2, NeoLevel.CONTROL, track.top, track.bottom, track.ink)
    ) {
        Box(
            Modifier
                .padding(SwitchPad)
                .offset { IntOffset(shift.roundToPx(), 0) } // lambda: dibaca di fase layout (lint State-backed offset)
                .size(SwitchKnob)
                .neoRaised(SwitchKnob / 2, NeoLevel.KNOB, knob.top, knob.bottom, knob.ink)
        )
    }
}
