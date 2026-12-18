@file:Suppress("MagicNumber") // file token: angka literal (warna/dp/alpha) memang tempatnya di sini

package com.lagfix.fstrim

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

// Batch 1.4.56: tema ke-8 "Aurora Borealis" (DARK ONLY), adopsi penuh `aurora-borealis-dark-theme-config.txt` dalam
// SATU fase. Token bagian 2 dipakai PERSIS di `AuroraPalette` (dijaga AuroraThemeTest.auroraTokens_matchSpecExactly);
// nilai turunan (BUKAN token) hanya di tempat token spesifikasi tak memenuhi kontras teks 4,5 dan diberi nama sendiri.
//
// Batch 1.4.58 (upgrade bertahap, FASE 1 dari `aurora-borealis-dark-theme-config-v3.txt` = ornamen STATIS bagian 3):
// kanvas ditambah bintang mikro 22 dp + bintang sian 58 dp + kisi topografi 44 dp (3A; dibake sekali bersama latar),
// kartu ditambah siku HUD 10 dp kiri-atas/kanan-bawah (3C) dan strip aksen 2 dp di puncak (3D). Siklus 4 fase warna
// berkala (bagian 2B/4B) = FASE 2 (Batch 1.4.59): `AuroraPhases` (4 fase, token persis) + jam di `rememberAuroraPhase`
// (SATU `LaunchedEffect` di penyedia tema; tiap 20 dtk menukar SATU `IntState`, jalan hanya saat jendela fokus,
// terkunci fase 0 bila hemat baterai / skala animasi sistem 0). Hanya ORNAMEN (strip, siku HUD, tirai, tepi bilah) yang
// memakai warna fase, dibaca di fase gambar (`drawWithCache`/`drawWithContent`): TANPA rekomposisi dan tanpa mengubah
// `colorScheme` (teks aman kontras: magenta/violet fase 2-3 < 4,5 sebagai teks). Tanpa transisi 0,7 dtk spesifikasi
// (pilar: dilarang animasi tema): tukar warna seketika. Latar (bake) tetap emerald + violet.
//
// Batch 1.4.60 (FASE 3): sekat berornamen `AuroraDivider` (3D) menggantikan `SectionDivider` di tema ini: garis 1 dp
// memudar di kedua ujung + berlian 4 dp di tengah berwarna kedua fase. Silang mikro header (3C) dan paket glif (3E)
// TIDAK dibuat: butuh komposabel header baru / glif font (risiko glif jatuh ke font cadangan).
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

/** Satu fase siklus aurora (bagian 2B): warna aktif utama/kedua/ketiga. HANYA untuk ornamen, bukan teks. */
internal class AuroraPhase(val primary: Color, val secondary: Color, val tertiary: Color)

/**
 * Empat fase siklus warna berkala (Boreal Emerald -> Glacial Cyan -> Cosmic Violet -> Solar Magenta); nilai = token
 * spesifikasi bagian 2B (dijaga `auroraPhases_matchSpecExactly`). Murni kecuali [motionLocked] dan [cycle].
 */
internal object AuroraPhases {
    const val COUNT = 4
    const val CYCLE_MS = 20_000L

    private val Boreal = AuroraPhase(AuroraPalette.Emerald, AuroraPalette.Cyan, AuroraPalette.Teal)
    private val Glacial = AuroraPhase(AuroraPalette.Cyan, Color(0xFF38BDF8), Color(0xFF818CF8))
    private val Cosmic = AuroraPhase(Color(0xFFA855F7), AuroraPalette.Cyan, AuroraPalette.Magenta)
    private val Solar = AuroraPhase(Color(0xFFF472B6), AuroraPalette.Emerald, AuroraPalette.Violet)

    /** Fase ke-[index] (dibulatkan ke 0 until [COUNT], juga untuk indeks negatif). */
    fun at(index: Int): AuroraPhase = when (index.mod(COUNT)) {
        0 -> Boreal
        1 -> Glacial
        2 -> Cosmic
        else -> Solar
    }

    /** Indeks fase berikutnya; [locked] (animasi dimatikan) = selalu fase 0. */
    fun next(current: Int, locked: Boolean): Int = if (locked) 0 else (current + 1).mod(COUNT)

    /** Hemat baterai atau skala animasi sistem 0 = siklus terkunci di fase 0 (spesifikasi 1.4). */
    fun motionLocked(context: Context): Boolean {
        val scale = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        return scale <= 0f || context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
    }

    /** Menukar [phase] tiap [CYCLE_MS] sampai dibatalkan (jendela kehilangan fokus / tema diganti). */
    suspend fun cycle(context: Context, phase: MutableIntState) {
        while (true) {
            delay(CYCLE_MS)
            phase.intValue = next(phase.intValue, motionLocked(context))
        }
    }
}

/** Indeks fase aktif (null = tak ada penyedia: fase 0). Dibaca HANYA di fase gambar, jangan di komposisi. */
internal val LocalAuroraPhase = compositionLocalOf<State<Int>?> { null }

/**
 * Jam siklus: satu `IntState` yang berganti tiap [AuroraPhases.CYCLE_MS] selama [active] dan jendela berfokus
 * (layar mati / app di latar = fokus hilang = coroutine berhenti, 0 kerja). Dipasang SEKALI di penyedia tema.
 */
@Composable
internal fun rememberAuroraPhase(active: Boolean): State<Int> {
    val phase = remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val windowInfo = LocalWindowInfo.current
    LaunchedEffect(active, windowInfo, context) {
        if (active) {
            snapshotFlow { windowInfo.isWindowFocused }.collectLatest { focused ->
                if (focused) AuroraPhases.cycle(context, phase)
            }
        }
    }
    return phase
}

/**
 * Sekat berornamen Aurora (3D): garis 1 dp transparan -> teks 0,18 -> warna kedua fase -> teks 0,18 -> transparan,
 * berlian 4 dp di tengah. Menggantikan `HorizontalDivider` di tema ini; fase dibaca di fase gambar (cache dibangun
 * ulang 1x/20 dtk). Anggaran: 1 garis + 1 path.
 */
@Composable
internal fun AuroraDivider() {
    val clock = LocalAuroraPhase.current
    Spacer(
        Modifier
            .fillMaxWidth()
            .height(AuroraGeometry.DIVIDER_HEIGHT_DP.dp)
            .drawWithCache {
                val g = AuroraGeometry
                val phase = AuroraPhases.at(clock?.value ?: 0)
                val ink = AuroraPalette.TextPrimary.copy(alpha = g.DIVIDER_ALPHA)
                val line = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.2f to ink,
                    0.5f to phase.secondary.copy(alpha = g.DIVIDER_CENTER_ALPHA),
                    0.8f to ink,
                    1f to Color.Transparent
                )
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = g.DIVIDER_DIAMOND_DP.dp.toPx() / 2f
                val diamond = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                val color = phase.secondary
                onDrawBehind {
                    drawLine(line, Offset(0f, cy), Offset(size.width, cy), 1.dp.toPx())
                    drawPath(diamond, color)
                }
            }
    )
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
 * Geometri latar & kartu Aurora: fungsi murni (tanpa Compose) supaya bisa diuji unit. Ornamen kartu yang bisa berada di
 * bawah teks (tirai atas) beralpha <= 0,20; strip 2 dp dan siku HUD hanya di margin padding isi (tak pernah di bawah
 * teks), jadi kontras teks tetap >= 4,5.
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

    /** Strip aksen gelombang aurora 2 dp di puncak kartu (3D; padding atas terkecil 4 dp), dan tepi bilah bawah. */
    const val STRIP_DP = 2f
    const val STRIP_ALPHA = 0.85f
    const val FRAME_ALPHA = 0.85f
    const val EDGE_ALPHA = 0.55f

    // Latar statis (3A/4A), satuan dp: radial-gradient `color Npx` = titik berjari-jari N, berpusat di tengah ubin
    // (22 -> 11, 58 -> 29 + `background-position` 11,17); kisi = garis 1 px di tepi ubin 44.
    const val MICRO_STAR_STEP_DP = 22f
    const val MICRO_STAR_ORIGIN_DP = 11f
    const val MICRO_STAR_DIAMETER_DP = 2f
    const val MICRO_STAR_ALPHA = 0.11f
    const val CYAN_STAR_STEP_DP = 58f
    const val CYAN_STAR_ORIGIN_X_DP = 40f
    const val CYAN_STAR_ORIGIN_Y_DP = 46f
    const val CYAN_STAR_DIAMETER_DP = 2.4f
    const val CYAN_STAR_ALPHA = 0.15f
    const val GRID_STEP_DP = 44f
    const val GRID_ALPHA = 0.36f

    /** Siku HUD (3C): garis 2 dp, tepi luar 5 dp dari tepi kartu, lengan sampai 14 dp (padding isi >= 16 dp). */
    const val BRACKET_INSET_DP = 5f
    const val BRACKET_ARM_DP = 9f
    const val BRACKET_STROKE_DP = 2f
    const val BRACKET_ALPHA = 0.75f

    /** Sekat (3D): tinggi 5 dp, berlian 4 dp; garis memudar (stop 0 / 0,2 / 0,5 / 0,8 / 1), alpha = sekat lama. */
    const val DIVIDER_HEIGHT_DP = 5f
    const val DIVIDER_DIAMOND_DP = 4f
    const val DIVIDER_ALPHA = 0.18f
    const val DIVIDER_CENTER_ALPHA = 0.75f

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

    /** Titik kisi tiap [step] px mulai ([ox], [oy]) pada kanvas [w] x [h], urut baris; kosong bila [step] <= 0. */
    fun lattice(w: Float, h: Float, step: Float, ox: Float, oy: Float): List<Offset> {
        if (step <= 0f) return emptyList()
        val points = ArrayList<Offset>()
        var y = oy
        while (y < h) {
            var x = ox
            while (x < w) {
                points += Offset(x, y)
                x += step
            }
            y += step
        }
        return points
    }

    /** Garis kisi tiap [step] px (tanpa tepi 0): semua garis tegak dulu, lalu mendatar; pasangan titik = satu garis. */
    fun gridLines(w: Float, h: Float, step: Float): List<Offset> {
        if (step <= 0f) return emptyList()
        val lines = ArrayList<Offset>()
        var x = step
        while (x < w) {
            lines += Offset(x, 0f)
            lines += Offset(x, h)
            x += step
        }
        var y = step
        while (y < h) {
            lines += Offset(0f, y)
            lines += Offset(w, y)
            y += step
        }
        return lines
    }

    /**
     * Dua siku HUD sebagai 6 titik garis-tengah (tiga per siku: ujung lengan tegak, sudut, ujung lengan mendatar):
     * kiri-atas lalu kanan-bawah. [edge] = jarak sudut ke tepi kartu, [length] = panjang lengan dari sudut.
     */
    fun bracketPoints(w: Float, h: Float, edge: Float, length: Float): List<Offset> = listOf(
        Offset(edge, edge + length), Offset(edge, edge), Offset(edge + length, edge),
        Offset(w - edge, h - edge - length), Offset(w - edge, h - edge), Offset(w - edge - length, h - edge)
    )
}

/**
 * Penggambar latar Aurora Borealis: kanvas bg-primary -> bg-void, kisi topografi + bintang mikro + bintang sian
 * (statis, satu `drawPoints` per lapis), lalu ambient sky glow emerald (kiri-atas) & violet. [px] = piksel bake per dp.
 */
internal object AuroraPainter {
    fun backdrop(s: DrawScope, px: Float) = with(s) {
        val g = AuroraGeometry
        drawRect(
            brush = Brush.verticalGradient(listOf(AuroraPalette.Primary, AuroraPalette.Primary, AuroraPalette.Void))
        )
        drawTopography(px)
        drawStars(px)
        val emerald = Offset(size.width * g.SKY_EMERALD_X, size.height * g.SKY_EMERALD_Y)
        val emeraldReach = g.glowRadius(size.width, size.height, emerald.x, emerald.y, g.SKY_EMERALD_STOP)
        drawSkyGlow(AuroraPalette.Emerald, g.SKY_EMERALD_ALPHA, emerald, emeraldReach)
        val violet = Offset(size.width * g.SKY_VIOLET_X, size.height * g.SKY_VIOLET_Y)
        val violetReach = g.glowRadius(size.width, size.height, violet.x, violet.y, g.SKY_VIOLET_STOP)
        drawSkyGlow(AuroraPalette.Violet, g.SKY_VIOLET_ALPHA, violet, violetReach)
    }

    /** Kisi topografi: garis 1 dp border-subtle (alpha 0,36) tiap 44 dp, SATU `drawPoints`. */
    private fun DrawScope.drawTopography(px: Float) {
        val g = AuroraGeometry
        drawPoints(
            points = g.gridLines(size.width, size.height, g.GRID_STEP_DP * px),
            pointMode = PointMode.Lines,
            color = AuroraPalette.BorderSubtle.copy(alpha = g.GRID_ALPHA),
            strokeWidth = px
        )
    }

    /** Bintang mikro (text-primary, 22 dp) dan bintang sian (aurora-cyan, 58 dp): dua `drawPoints` titik bulat. */
    private fun DrawScope.drawStars(px: Float) {
        val g = AuroraGeometry
        drawPoints(
            points = g.lattice(
                size.width, size.height, g.MICRO_STAR_STEP_DP * px,
                g.MICRO_STAR_ORIGIN_DP * px, g.MICRO_STAR_ORIGIN_DP * px
            ),
            pointMode = PointMode.Points,
            color = AuroraPalette.TextPrimary.copy(alpha = g.MICRO_STAR_ALPHA),
            strokeWidth = g.MICRO_STAR_DIAMETER_DP * px,
            cap = StrokeCap.Round
        )
        drawPoints(
            points = g.lattice(
                size.width, size.height, g.CYAN_STAR_STEP_DP * px,
                g.CYAN_STAR_ORIGIN_X_DP * px, g.CYAN_STAR_ORIGIN_Y_DP * px
            ),
            pointMode = PointMode.Points,
            color = AuroraPalette.Cyan.copy(alpha = g.CYAN_STAR_ALPHA),
            strokeWidth = g.CYAN_STAR_DIAMETER_DP * px,
            cap = StrokeCap.Round
        )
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
    val px = density * AuroraGeometry.BAKE_SCALE
    val bitmap = bakeNeoBitmap(bw, bh, 0, this) { AuroraPainter.backdrop(this, px) }
    val target = IntSize(size.width.roundToInt(), size.height.roundToInt())
    onDrawBehind { drawImage(bitmap, dstSize = target, blendMode = BlendMode.Src) }
}

/** Gelombang aurora (utama -> kedua -> ketiga fase) pada [alpha]: satu-satunya sumber gradien utama (bagian 3). */
private fun auroraWave(phase: AuroraPhase, alpha: Float): Brush = Brush.horizontalGradient(
    listOf(
        phase.primary.copy(alpha = alpha),
        phase.secondary.copy(alpha = alpha),
        phase.tertiary.copy(alpha = alpha)
    )
)

/** Garis tepi atas bilah bawah: gelombang aurora 2 px berwarna fase (indeks dibaca di fase gambar). */
internal fun Modifier.auroraTopEdge(): Modifier = composed {
    val clock = LocalAuroraPhase.current
    Modifier.drawWithContent {
        drawContent()
        drawLine(
            brush = auroraWave(AuroraPhases.at(clock?.value ?: 0), AuroraGeometry.EDGE_ALPHA),
            start = Offset.Zero,
            end = Offset(size.width, 0f),
            strokeWidth = 2f
        )
    }
}

/**
 * Ornamen kartu di atas pelat timbul, semuanya statis dan di BELAKANG isi: tirai warna utama fase (alpha 0,10) di tepi
 * atas, border-subtle 1 dp, strip aksen gelombang aurora 2 dp di puncak, dan siku HUD warna kedua fase di sudut
 * kiri-atas/kanan-bawah
 * (di dalam padding 16 dp, jadi tak pernah di bawah teks). Dipasang SESUDAH `clip` bentuk kartu. Anggaran: 1 gradien +
 * 1 bingkai + 1 garis + 1 path.
 */
private fun Modifier.auroraOrnaments(clock: State<Int>?): Modifier = this.drawWithCache {
    val g = AuroraGeometry
    val phase = AuroraPhases.at(clock?.value ?: 0) // dibaca di cache: ganti fase = bangun ulang 1x/20 dtk
    val w = size.width
    val h = size.height
    val radius = AuroraRadius.toPx()
    val half = AuroraFrameWidth.toPx() / 2f
    val stroke = Stroke(width = AuroraFrameWidth.toPx())
    val frameColor = AuroraPalette.BorderSubtle.copy(alpha = g.FRAME_ALPHA)
    val depth = g.curtainDepth(h, g.CURTAIN_MAX_DP.dp.toPx())
    val curtain = Brush.verticalGradient(
        colors = listOf(
            phase.primary.copy(alpha = g.CURTAIN_ALPHA),
            phase.primary.copy(alpha = 0f)
        ),
        startY = 0f,
        endY = depth
    )
    val stripWidth = g.STRIP_DP.dp.toPx()
    val strip = auroraWave(phase, g.STRIP_ALPHA)
    val bracketStroke = g.BRACKET_STROKE_DP.dp.toPx()
    val edge = g.BRACKET_INSET_DP.dp.toPx() + bracketStroke / 2f
    val length = (g.BRACKET_INSET_DP + g.BRACKET_ARM_DP).dp.toPx() - edge
    val brackets = Path().apply {
        val p = g.bracketPoints(w, h, edge, length)
        for (i in p.indices step 3) {
            moveTo(p[i].x, p[i].y)
            lineTo(p[i + 1].x, p[i + 1].y)
            lineTo(p[i + 2].x, p[i + 2].y)
        }
    }
    val bracketStyle = Stroke(width = bracketStroke, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
    val bracketColor = phase.secondary.copy(alpha = g.BRACKET_ALPHA)
    onDrawBehind {
        drawRect(curtain, size = Size(w, depth))
        drawRoundRect(
            color = frameColor,
            topLeft = Offset(half, half),
            size = Size(w - 2f * half, h - 2f * half),
            cornerRadius = CornerRadius((radius - half).coerceAtLeast(0f)),
            style = stroke
        )
        drawLine(strip, Offset(radius, stripWidth / 2f), Offset(w - radius, stripWidth / 2f), stripWidth)
        drawPath(brackets, bracketColor, style = bracketStyle)
    }
}

/**
 * Pengganti [GlassCard] untuk tema Aurora Borealis: pelat TIMBUL 3D mesin `neoSurface` (ekstrusi 5 dp + bevel + rim,
 * bake otomatis) dengan tinta [AuroraInk], lalu tirai + bingkai + strip gelombang + siku HUD. Parameter & isi
 * `ColumnScope` identik dgn [GlassCard].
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
    val clock = LocalAuroraPhase.current
    val ornaments = remember(clock) { Modifier.auroraOrnaments(clock) } // instans stabil: cache gambar tak dibuang
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .then(decoration)
                .clip(RoundedCornerShape(AuroraRadius))
                .then(ornaments)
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
