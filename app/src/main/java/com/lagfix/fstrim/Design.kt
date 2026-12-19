@file:Suppress("MagicNumber") // file token: angka literal (warna/dp) memang tempatnya di sini

package com.lagfix.fstrim

import android.app.Activity
import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.graphics.drawable.toDrawable
import kotlin.math.roundToInt

// Batch 1.2.0: tema ke-3 "Midnight Forest" ada di ForestTheme.kt.
// v142: tema ke-2 "Neo Burgundy" (Neumorphism) ada di NeoTheme.kt; berkas ini = pilihan tema (AppTheme, disimpan di
// prefs SENDIRI `lagfix_theme`, Prefs DO-NOT-TOUCH), pembungkus komponen yg berganti rupa per tema (LagButton dst.),
// dan isi baris Pengaturan > Tampilan (Batch 1.4.17: dulu kartu sendiri) + baris lipat `CollapsibleSection`. Tema Glass
// di bawah TIDAK berubah (default, perilaku identik v141).
//
// v61: sumber tunggal token UI — DARK ONLY + gaya Glassmorphism & Glow (keputusan user).
// Visual-only: 0 perubahan state/callback/logic. Mode terang & "ikuti sistem" dihapus dari UI
// (ThemeMode/Prefs.themeMode tetap ada tapi tak dipakai: Prefs DO-NOT-TOUCH).
//
// Palet: midnight blue (dasar + glow utama) + 2 sekunder senada: cyan (dingin, kontras lembut) dan
// violet (hangat-dingin, menjembatani ke biru). Tidak ada putih/hitam pekat: teks lavender-putih
// #EDF0FF, latar #060A1E-#0A1233 -> tidak silau, nyaman di mata. Glow berintensitas rendah (alpha
// 0.12-0.22) dan statis (0 animasi -> 0 beban baterai/recomposition).
//
// Kaca = pendekatan Compose tanpa dependency: kartu translusen (gradien periwinkle alpha ~0.10)
// di atas backdrop berglow + border gradien 1dp + glow sudut dalam. BUKAN blur backdrop sungguhan
// (Modifier.blur hanya mengaburkan konten sendiri, bukan latar di belakangnya).
// Kontras (WCAG 2.x, dihitung di skenario terburuk: 3 glow menumpuk + fill kaca + glow sudut):
// onSurface 7.5, onSurfaceVariant 5.3, primary 4.6, secondary 5.5, tertiary 4.8, error >=4.5,
// success 5.6, warning 5.2, outline 3.0 (komponen >=3:1).

// Skala spasi. Nilai = literal lama di MainActivity.kt (16/12/8/4 dp) -> layout tidak bergeser.
// 6.dp (3x spacedBy) SENGAJA tak dimigrasi: bukan bagian skala 4/8 (keputusan M3/M5).
internal object LagSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp // Batch 1.4.20: dipakai sbg bawah [TextCardPadding]
}

// Warna status Riwayat/Statistik (dipasang via CompositionLocal). `warning` = status "dilewati"
// (precondition Shizuku, bukan error eksekusi; v13 B4). Mint & amber lembut, selaras palet glass.
@Immutable
internal data class StatusColors(val success: Color, val warning: Color)

private val glassStatusColors = StatusColors(success = Color(0xFF6EE7B7), warning = Color(0xFFFBC06B))

internal val LocalStatusColors = staticCompositionLocalOf { glassStatusColors }

// --- Palet dasar ---------------------------------------------------------------------------------
private val MidnightDeep = Color(0xFF060A1E)
private val Midnight = Color(0xFF0A1233)
private val MidnightLow = Color(0xFF070C24)

// Glow (warna dasar; alpha diatur di titik pakai).
private val GlowBlue = Color(0xFF2F4FD8) // midnight blue terang (aksen utama)
private val GlowCyan = Color(0xFF22C6E0) // sekunder 1
private val GlowViolet = Color(0xFF8B5CF6) // sekunder 2

private val glassScheme = darkColorScheme(
    primary = Color(0xFFA3BEFF),
    onPrimary = Color(0xFF0A1440),
    primaryContainer = Color(0xFF1F2F7A),
    onPrimaryContainer = Color(0xFFDCE6FF),
    inversePrimary = Color(0xFFA3BEFF),
    secondary = Color(0xFF6FE0F2),
    onSecondary = Color(0xFF002B33),
    secondaryContainer = Color(0xFF0E4A5C),
    onSecondaryContainer = Color(0xFFCFF5FC),
    tertiary = Color(0xFFC9B8FF),
    onTertiary = Color(0xFF24104F),
    tertiaryContainer = Color(0xFF3D2A7A),
    onTertiaryContainer = Color(0xFFE8DEFF),
    background = Midnight,
    onBackground = Color(0xFFEDF0FF),
    surface = Color(0xFF0E1634),
    onSurface = Color(0xFFEDF0FF),
    surfaceVariant = Color(0xFF1A2550),
    onSurfaceVariant = Color(0xFFC3CBEC),
    inverseSurface = Color(0xFF1C2A66),
    inverseOnSurface = Color(0xFFEAF0FF),
    error = Color(0xFFFFB0B7),
    onError = Color(0xFF3F0710),
    errorContainer = Color(0xFF5A1A24),
    onErrorContainer = Color(0xFFFFD9DC),
    outline = Color(0xFF8C98CC),
    outlineVariant = Color(0xFF2C3868),
    surfaceDim = MidnightDeep,
    surfaceBright = Color(0xFF243063),
    surfaceContainerLowest = Color(0xFF0A1029),
    surfaceContainerLow = Color(0xFF0D1531),
    surfaceContainer = Color(0xFF111A3C),
    surfaceContainerHigh = Color(0xFF172247),
    surfaceContainerHighest = Color(0xFF1D2A56)
)

// Bentuk lebih membulat: kesan panel kaca lembut. Radius besar utk kartu (large) & dialog (extraLarge).
private val glassShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

// Tipografi: sans-serif sistem (0 dependency/font file), ukuran & line-height = default M3 (layout tak
// bergeser). Hierarki lewat bobot: display Light, judul SemiBold + glow halus (Shadow, blur 16px),
// body Normal, label Medium. Catatan: font sistem tanpa bobot 600 jatuh ke Bold; judul terpanjang
// ("Keandalan latar belakang (opsional)") perlu dicek tak membungkus di layar sempit.
private val glassFont = FontFamily.SansSerif
private val titleGlow = Shadow(color = Color(0x668EAEFF), offset = Offset.Zero, blurRadius = 16f)

private fun TextStyle.glass(weight: FontWeight, glow: Boolean = false): TextStyle =
    copy(fontFamily = glassFont, fontWeight = weight, shadow = if (glow) titleGlow else null)

private val baseTypography = Typography()
private val lagTypography = baseTypography.copy(
    displayLarge = baseTypography.displayLarge.glass(FontWeight.Light),
    displayMedium = baseTypography.displayMedium.glass(FontWeight.Light),
    displaySmall = baseTypography.displaySmall.glass(FontWeight.Light),
    headlineLarge = baseTypography.headlineLarge.glass(FontWeight.Normal),
    headlineMedium = baseTypography.headlineMedium.glass(FontWeight.Normal),
    headlineSmall = baseTypography.headlineSmall.glass(FontWeight.Normal),
    titleLarge = baseTypography.titleLarge.glass(FontWeight.SemiBold, glow = true),
    titleMedium = baseTypography.titleMedium.glass(FontWeight.SemiBold, glow = true),
    titleSmall = baseTypography.titleSmall.glass(FontWeight.Medium),
    bodyLarge = baseTypography.bodyLarge.glass(FontWeight.Normal),
    bodyMedium = baseTypography.bodyMedium.glass(FontWeight.Normal),
    bodySmall = baseTypography.bodySmall.glass(FontWeight.Normal),
    labelLarge = baseTypography.labelLarge.glass(FontWeight.Medium),
    labelMedium = baseTypography.labelMedium.glass(FontWeight.Medium),
    labelSmall = baseTypography.labelSmall.glass(FontWeight.Medium)
)

// --- Backdrop berglow (latar seluruh layar) ------------------------------------------------------
// Gradien vertikal midnight + 3 glow radial statis (biru kiri-atas, cyan kanan-tengah, violet
// kiri-bawah). Glow = sumber "cahaya" di belakang kaca; tanpanya kartu translusen terlihat datar.
// v164: digambar SEKALI ke bitmap kecil (1/8 resolusi; gradien mulus, aman di-upscale; pola sama dgn
// `neoBackdrop` v145) lalu 1 draw bitmap per frame, menggantikan 4 pass gradien layar-penuh yang
// diulang tiap frame saat scroll/animasi. Bukti latar: diag_frame_metrics Glass 18 & 20 Nov 2026
// (p50 ~23 ms, over1x = frames, cmd+swap ~6-7 ms). Cache dibangun ulang bila ukuran berubah.
private const val GLASS_BACKDROP_DOWNSCALE = 8
private val backdropBase = Brush.verticalGradient(listOf(MidnightDeep, Midnight, MidnightLow))

private fun Modifier.glassBackdrop(): Modifier = this.drawWithCache {
    val bw = (size.width / GLASS_BACKDROP_DOWNSCALE).roundToInt().coerceAtLeast(1)
    val bh = (size.height / GLASS_BACKDROP_DOWNSCALE).roundToInt().coerceAtLeast(1)
    val bitmap = ImageBitmap(bw, bh)
    CanvasDrawScope().draw(this, layoutDirection, Canvas(bitmap), Size(bw.toFloat(), bh.toFloat())) {
        val reach = size.maxDimension
        drawRect(backdropBase)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(GlowBlue.copy(alpha = 0.22f), GlowBlue.copy(alpha = 0f)),
                center = Offset(size.width * 0.15f, size.height * 0.08f),
                radius = reach * 0.75f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(GlowCyan.copy(alpha = 0.12f), GlowCyan.copy(alpha = 0f)),
                center = Offset(size.width * 0.95f, size.height * 0.45f),
                radius = reach * 0.6f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(GlowViolet.copy(alpha = 0.14f), GlowViolet.copy(alpha = 0f)),
                center = Offset(size.width * 0.1f, size.height * 0.95f),
                radius = reach * 0.65f
            )
        )
    }
    val target = IntSize(size.width.roundToInt(), size.height.roundToInt())
    onDrawBehind { drawImage(bitmap, dstSize = target) }
}

// --- Kartu kaca ----------------------------------------------------------------------------------
// Pengganti `Card(Modifier.fillMaxWidth())` di MainActivity.kt (signature & isi ColumnScope identik).
// Isi: fill gradien translusen + glow sudut kiri-atas + border gradien 1dp (terang di sudut atas,
// memudar ke bawah) = tepi kaca yang memantulkan cahaya.
private val glassFill = Brush.linearGradient(listOf(Color(0x1AA9BCFF), Color(0x08FFFFFF)))
// v175 (laporan user: "masih nyaru"): tepi tengah/bawah dulu alpha 12%/5% (nyaris tak tampak -> bagian bawah kartu
// menyatu dgn latar); kini 20%/14%. Tepi atas tetap 40%.
private val glassBorder = Brush.linearGradient(
    listOf(Color(0x66FFFFFF), Color(0x336F8CFF), Color(0x24FFFFFF))
)

// --- Motion (v71, M4) ----------------------------------------------------------------------------
// Semua animasi app = tween berdurasi tetap (<= 300 ms per animasi, P4), BUKAN loop abadi (baterai). Compose
// membaca skala animasi sistem (Opsi Pengembang) -> 0x = langsung ke keadaan akhir (INFERENSI, belum
// diuji device).
internal object LagMotion {
    const val TAB_SLIDE_MS = 300 // ketuk tab: geseran pager ke tab tujuan (Batch 1.3.9; dulu fade 100 + 200 ms, v76)
    const val CONTENT_MS = 250 // kartu menyesuaikan tinggi saat isinya berubah
    const val FADE_MS = 150 // progress run muncul/hilang
}

// --- Grafik Statistik (v80, M6) ------------------------------------------------------------------
// Ukuran grafik dalam dp (sebelumnya px literal di MainActivity.kt -> makin tipis di layar padat).
// Kontras elemen non-teks (WCAG 1.4.11, >=3:1) DIHITUNG dari nilai Color di atas vs latar kartu
// (permukaan 0E1634; skenario terburuk = glow biru 22% + kaca 10%): garis dasar onSurfaceVariant
// alpha 0.4 = 2.80 / 2.48 (GAGAL) -> alpha 0.6 = 4.72 / 3.75 (lolos); batang mint/amber/error
// 10.3-11.7 / 7.0-7.9; titik manual 11.1 / 7.5; garis rata-rata di latar 9.2 / 6.7 TAPI di atas
// batang cuma 1.1-1.3 -> diberi halo gelap (surface) di bawahnya (halo vs batang 10.3-11.7).
internal object LagChart {
    val HEIGHT = 80.dp
    val BAR_GAP = 2.dp
    val BAR_RADIUS = 2.dp
    val MIN_BAR_HEIGHT = 3.dp // durasi 0 (dilewati) tetap tampak sbg batang tipis
    val BASELINE_STROKE = 1.dp
    const val BASELINE_ALPHA = 0.6f
    val AVG_STROKE = 1.5.dp
    val AVG_HALO_STROKE = 3.5.dp
    const val AVG_HALO_ALPHA = 0.9f
    val AVG_DASH = 4.dp
    val AVG_DASH_GAP = 3.dp
    val MARKER_RADIUS = 2.dp
    val MARKER_OFFSET = 5.dp
}

// `animateSize = true` -> tinggi kartu berubah halus saat isinya berubah (mis. baris Riwayat baru,
// status pembaruan). animateContentSize diletakkan PALING DALAM (setelah border) supaya latar kaca &
// tepi ikut tumbuh bersama isi, bukan terpotong. Default false = semua pemanggil lama identik.
// Batch 1.4.55: `LocalCardSizeAnimation` = false mematikan animasi itu untuk satu subpohon. Hanya `FitPage` yang
// memakainya (slot `Probe` yang tak terlihat saat isi diperkecil: tinggi alaminya harus langsung final, bukan
// merayap per frame yang memaksa ukur ulang seluruh halaman); default true = perilaku lama.
internal val LocalCardSizeAnimation = compositionLocalOf { true }

@Composable
internal fun GlassCard(
    modifier: Modifier = Modifier,
    animateSize: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    // Batch 1.3.7: satu `when` tanpa `return` (detekt ReturnCount maks 2; 1.3.5 menambah cabang ke-3). Kompilator tetap
    // memaksa cabang eksplisit tiap tema (tanpa `else`); isi Glass dipindah ke `GlassPlate` apa adanya.
    val animate = animateSize && LocalCardSizeAnimation.current
    when (LocalAppTheme.current) {
        AppTheme.NEO -> NeoCard(modifier, animate, content) // v142: kartu pelat timbul
        AppTheme.FOREST -> ForestCard(modifier, animate, content) // Batch 1.2.0: kartu pelat daun berornamen
        AppTheme.DESERT -> DesertCard(modifier, animate, content) // Batch 1.3.5: kartu pelat titanium berornamen
        AppTheme.ABYSS -> AbyssCard(modifier, animate, content) // Batch 1.4.2: kartu pelat laut dalam berornamen
        AppTheme.EMBER -> EmberCard(modifier, animate, content) // Batch 1.4.3: kartu pelat basalt berornamen
        AppTheme.PHOSPHOR -> PhosphorCard(modifier, animate, content) // Batch 1.4.37: pelat CRT 3D berbingkai
        AppTheme.AURORA -> AuroraCard(modifier, animate, content) // Batch 1.4.56: pelat 3D aurora berkilau gelombang
        AppTheme.GLASS -> GlassPlate(modifier, animate, content)
    }
}

/** Kartu tema Glass (isi identik v141): kaca translusen + cahaya biru sudut kiri-atas + tepi 1dp. */
@Composable
private fun GlassPlate(
    modifier: Modifier,
    animateSize: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = MaterialTheme.shapes.large
    val sprites = LocalReliefSprites.current
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .clip(shape)
                .background(glassFill)
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(GlowBlue.copy(alpha = 0.16f), GlowBlue.copy(alpha = 0f)),
                            center = Offset.Zero,
                            radius = size.width * 0.8f
                        )
                    )
                }
                .reliefOrnament(sprites)
                .border(1.dp, glassBorder, shape)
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

// --- Bar atas/bawah kaca -------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun glassTopBarColors(): TopAppBarColors = TopAppBarDefaults.topAppBarColors(
    containerColor = Color.Transparent,
    scrolledContainerColor = Color.Transparent,
    // v142: tema Neo = judul champagne (tertiary); Glass tetap onBackground.
    titleContentColor = if (LocalAppTheme.current == AppTheme.NEO) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.onBackground
    }
)

// Bilah bawah translusen (alpha 0.72) di atas backdrop berglow + garis tepi atas tipis.
internal val GlassNavContainer = Color(0xB80B1233)

internal fun Modifier.glassTopEdge(): Modifier = this.drawWithContent {
    drawContent()
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(Color(0x1AFFFFFF), Color(0x4D8EAEFF), Color(0x1AFFFFFF))
        ),
        start = Offset.Zero,
        end = Offset(size.width, 0f),
        strokeWidth = 2f
    )
}

// --- Pilihan tema (v142) ---------------------------------------------------------------------------
internal enum class AppTheme(val label: String, val caption: String) {
    GLASS("Glassmorphism", "Kaca translusen dengan midnight biru."),
    NEO("Neumorphism", "Timbul dan cekung, burgundy dengan sage."),
    FOREST("Midnight Forest", "Hutan tengah malam: relief timbul zamrud dan ultramarine, daun pakis dan rasi bintang."),
    DESERT("Desert Titanium", "Titanium gurun malam: relief pasir-titanium beraksen es, riak bukit pasir, baut."),
    ABYSS("Abyssal Teal", "Laut dalam: relief navy-teal beraksen biolumin dan coral, berkas cahaya, gelembung."),
    EMBER("Ember Basalt", "Basalt vulkanik: relief cokelat-arang beraksen bara dan slate-biru, rekahan magma."),
    PHOSPHOR("Phosphor CRT", "Terminal fosfor: relief 3D hijau-arang beraksen amber, judul mono ala layar CRT."),
    AURORA("Aurora Borealis", "Langit malam kutub: relief 3D navy beraksen zamrud, sian, dan ungu kosmik.");

    /** Tema berelief Neumorphism: kartu/tombol/chip/switch memakai mesin Neo (kulit lewat [LocalNeoSkin]). */
    val raisedControls: Boolean get() = this != GLASS
}

private const val THEME_PREFS = "lagfix_theme"
private const val THEME_KEY = "theme"

/** Nama tersimpan -> tema; null/tak dikenal -> GLASS (default = tampilan lama, non-breaking). Murni (diuji unit). */
internal fun parseAppTheme(name: String?): AppTheme = AppTheme.entries.firstOrNull { it.name == name } ?: AppTheme.GLASS

internal fun readAppTheme(ctx: Context): AppTheme =
    parseAppTheme(ctx.getSharedPreferences(THEME_PREFS, Context.MODE_PRIVATE).getString(THEME_KEY, null))

internal fun writeAppTheme(ctx: Context, theme: AppTheme) {
    ctx.getSharedPreferences(THEME_PREFS, Context.MODE_PRIVATE).edit { putString(THEME_KEY, theme.name) }
}

/**
 * v144: latar JENDELA mengikuti tema (tampil sebelum frame Compose pertama: start dingin & rotasi). Tanpa ini tema Neo
 * berkedip midnight biru sesaat. Glass = warna resource asli (identik v141). Splash Android 12+ tetap statis.
 */
internal fun applyWindowBackground(activity: Activity, theme: AppTheme = readAppTheme(activity)) {
    val color = when (theme) {
        AppTheme.NEO -> NeoPalette.BackdropTop.toArgb()
        AppTheme.FOREST -> ForestPalette.SkyTop.toArgb()
        AppTheme.DESERT -> DesertPalette.SkyTop.toArgb()
        AppTheme.ABYSS -> AbyssPalette.SkyTop.toArgb()
        AppTheme.EMBER -> EmberPalette.SkyTop.toArgb()
        AppTheme.PHOSPHOR -> PhosphorPalette.Canvas.toArgb()
        AppTheme.AURORA -> AuroraPalette.Primary.toArgb()
        AppTheme.GLASS -> activity.getColor(R.color.lag_window_background)
    }
    activity.window.setBackgroundDrawable(color.toDrawable())
}

internal val LocalAppTheme = staticCompositionLocalOf { AppTheme.GLASS }
internal val LocalAppThemeSetter = staticCompositionLocalOf<(AppTheme) -> Unit> { { _ -> } }

/** Profil layar Phosphor (Batch 1.4.96, fase 2): dibaca hero Utama; diubah di Pengaturan > Tampilan (tema PHOSPHOR). */
internal val LocalRetroPreset = staticCompositionLocalOf { RetroScreenPreset.DEFAULT }
internal val LocalRetroPresetSetter = staticCompositionLocalOf<(RetroScreenPreset) -> Unit> { { _ -> } }

/** Lebar layar acuan (dp) tempat teks Pengaturan/Beranda sudah terbukti muat (rekaman 720 px = 360 dp). */
internal const val FIT_REFERENCE_WIDTH_DP = 360f

/** Faktor terkecil skala font dasar pada layar sempit/dpi tinggi. */
internal const val FIT_MIN_FACTOR = 0.75f

/**
 * Batch 1.4.27 (perintah user: bebas terbungkus/klip, dinamis mengikuti dpi): skala font efektif = skala sistem x
 * (lebar layar dp / [FIT_REFERENCE_WIDTH_DP]) dibatasi [FIT_MIN_FACTOR]..1. DPI tinggi / ukuran tampilan besar
 * = lebar dp kecil = font ikut mengecil secukupnya; layar lebih lebar dari acuan tidak membesarkan font. Lebar <= 0 =
 * tak diketahui = skala sistem apa adanya. Murni.
 */
internal fun fitFontScale(widthDp: Int, systemFontScale: Float): Float {
    if (widthDp <= 0) return systemFontScale
    return systemFontScale * (widthDp / FIT_REFERENCE_WIDTH_DP).coerceIn(FIT_MIN_FACTOR, 1f)
}

/** Indikasi sentuh kosong: tanpa ripple/riak di komponen mana pun yang memakai `LocalIndication`. */
internal object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = object : Modifier.Node() {}

    // CI run 210: `IndicationNodeFactory` mewajibkan `equals`/`hashCode`; objek tunggal = sama dengan dirinya.
    override fun hashCode(): Int = NO_INDICATION_HASH

    override fun equals(other: Any?): Boolean = other === this
}

private const val NO_INDICATION_HASH = 0x4E4F

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LagFixTheme(content: @Composable () -> Unit) {
    val appCtx = LocalContext.current.applicationContext
    val state = remember { mutableStateOf(readAppTheme(appCtx)) }
    val setTheme = remember { { t: AppTheme -> state.value = t; writeAppTheme(appCtx, t) } }
    val theme = state.value
    val presetState = remember { mutableStateOf(RetroScreenPreset.read(appCtx)) }
    val setPreset = remember { { p: RetroScreenPreset -> presetState.value = p; RetroScreenPreset.write(appCtx, p) } }
    val view = LocalView.current
    LaunchedEffect(theme) { (view.context as? Activity)?.let { applyWindowBackground(it, theme) } }
    FrameJankRecorder(theme) // v146: metrik frame mentah -> diag_frame_metrics (ukur jank scroll)
    val scheme = when (theme) {
        AppTheme.NEO -> neoScheme
        AppTheme.FOREST -> forestScheme
        AppTheme.DESERT -> desertScheme
        AppTheme.ABYSS -> abyssScheme
        AppTheme.EMBER -> emberScheme
        AppTheme.PHOSPHOR -> phosphorScheme
        AppTheme.AURORA -> auroraScheme
        AppTheme.GLASS -> glassScheme
    }
    val statusColors = when (theme) {
        AppTheme.NEO -> neoStatusColors
        AppTheme.FOREST -> forestStatusColors
        AppTheme.DESERT -> desertStatusColors
        AppTheme.ABYSS -> abyssStatusColors
        AppTheme.EMBER -> emberStatusColors
        AppTheme.PHOSPHOR -> phosphorStatusColors
        AppTheme.AURORA -> auroraStatusColors
        AppTheme.GLASS -> glassStatusColors
    }
    val density = LocalDensity.current
    val widthDp = windowWidthDp() // lint run 90: bukan Configuration.screenWidthDp
    val fittedDensity = remember(density.density, density.fontScale, widthDp) {
        Density(density.density, fitFontScale(widthDp, density.fontScale))
    }
    CompositionLocalProvider(
        LocalDensity provides fittedDensity,
        LocalAppTheme provides theme,
        LocalAppThemeSetter provides setTheme,
        LocalRetroPreset provides presetState.value,
        LocalRetroPresetSetter provides setPreset,
        LocalStatusColors provides statusColors,
        LocalForestSprites provides rememberForestSprites(theme == AppTheme.FOREST),
        LocalDesertSprites provides rememberDesertSprites(theme == AppTheme.DESERT),
        LocalAbyssSprites provides rememberAbyssSprites(theme == AppTheme.ABYSS),
        LocalEmberSprites provides rememberEmberSprites(theme == AppTheme.EMBER),
        LocalReliefSprites provides rememberReliefSprites(theme),
        LocalAuroraPhase provides rememberAuroraPhase(theme == AppTheme.AURORA),
        LocalNeoSkin provides when (theme) {
            AppTheme.FOREST -> ForestSkin
            AppTheme.DESERT -> DesertSkin
            AppTheme.ABYSS -> AbyssSkin
            AppTheme.EMBER -> EmberSkin
            AppTheme.PHOSPHOR -> PhosphorSkin
            AppTheme.AURORA -> AuroraSkin
            AppTheme.NEO, AppTheme.GLASS -> WineSkin
        }
    ) {
        MaterialTheme(
            colorScheme = scheme,
            shapes = when (theme) {
                AppTheme.NEO -> neoShapes
                AppTheme.FOREST -> forestShapes
                AppTheme.DESERT -> desertShapes
                AppTheme.ABYSS -> abyssShapes
                AppTheme.EMBER -> emberShapes
                AppTheme.PHOSPHOR -> phosphorShapes
                AppTheme.AURORA -> auroraShapes
                AppTheme.GLASS -> glassShapes
            },
            typography = when (theme) {
                AppTheme.NEO -> neoTypography
                AppTheme.FOREST -> forestTypography
                AppTheme.DESERT -> desertTypography
                AppTheme.ABYSS -> abyssTypography
                AppTheme.EMBER -> emberTypography
                AppTheme.PHOSPHOR -> phosphorTypography
                AppTheme.AURORA -> auroraTypography
                AppTheme.GLASS -> lagTypography
            }
        ) {
            // Latar translusen -> tanpa Surface yang mengisi LocalContentColor; set eksplisit supaya Text
            // default tidak jatuh ke hitam (default LocalContentColor = Black).
            // Batch 1.4.27: tanpa riak sama sekali; harus di DALAM MaterialTheme (ia memasang ripple bawaan).
            CompositionLocalProvider(
                LocalContentColor provides scheme.onBackground,
                LocalIndication provides NoIndication,
                LocalRippleConfiguration provides null
            ) {
                val backdrop = when (theme) {
                    AppTheme.NEO -> Modifier.neoBackdrop()
                    AppTheme.FOREST -> Modifier.forestBackdrop()
                    AppTheme.DESERT -> Modifier.desertBackdrop()
                    AppTheme.ABYSS -> Modifier.abyssBackdrop()
                    AppTheme.EMBER -> Modifier.emberBackdrop()
                    AppTheme.PHOSPHOR -> Modifier.phosphorBackdrop()
                    AppTheme.AURORA -> Modifier.auroraBackdrop()
                    AppTheme.GLASS -> Modifier.glassBackdrop()
                }
                Box(Modifier.fillMaxSize().then(backdrop)) {
                    content()
                }
            }
        }
    }
}

// --- Komponen yang berganti rupa per tema (v142) -------------------------------------------------
// Tema Glass memanggil komponen Material3 dgn parameter identik v141 (0 perubahan visual/perilaku).
@Composable
internal fun lagNavContainer(): Color = when (LocalAppTheme.current) {
    AppTheme.NEO -> NeoPalette.NavBar
    AppTheme.FOREST -> ForestPalette.NavBar
    AppTheme.DESERT -> DesertPalette.NavBar
    AppTheme.ABYSS -> AbyssPalette.NavBar
    AppTheme.EMBER -> EmberPalette.NavBar
    AppTheme.PHOSPHOR -> PhosphorPalette.NavBar
    AppTheme.AURORA -> AuroraPalette.NavBar
    AppTheme.GLASS -> GlassNavContainer
}

internal fun Modifier.lagTopEdge(theme: AppTheme): Modifier = when (theme) {
    AppTheme.NEO -> this.neoTopEdge()
    AppTheme.FOREST -> this.forestTopEdge()
    AppTheme.DESERT -> this.desertTopEdge()
    AppTheme.ABYSS -> this.abyssTopEdge()
    AppTheme.EMBER -> this.emberTopEdge()
    AppTheme.PHOSPHOR -> this.phosphorTopEdge()
    AppTheme.AURORA -> this.auroraTopEdge()
    AppTheme.GLASS -> this.glassTopEdge()
}

// Lencana status hero: Glass = lingkaran tint 16%; Neo = sumur cekung.
internal fun Modifier.lagBadge(tint: Color, neo: Boolean): Modifier =
    if (neo) this.neoInset(36.dp) else this.background(tint.copy(alpha = 0.16f), CircleShape)

// --- Sekat & penanda baris (v175) ----------------------------------------------------------------
// Laporan user: "masih nyaru dan kurang sekat pemisah" (Pengaturan: baris Baterai, peringatan, tautan, sakelar, dan
// daftar tautan menyatu dalam satu kartu). Garis 1dp warna isi (onSurface) alpha 18%; jarak atas/bawah = spacedBy
// kolom kartu (8dp), jadi garis cukup jadi satu anak Column. Berlaku utk kedua tema (warna dari skema).
private const val DIVIDER_ALPHA = 0.18f
private const val FOLD_BAR_ALPHA = 0.08f

@Composable
internal fun SectionDivider() {
    if (LocalAppTheme.current == AppTheme.AURORA) {
        AuroraDivider() // Batch 1.4.60: sekat berornamen (garis memudar + berlian fase)
    } else {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = DIVIDER_ALPHA))
    }
}

/**
 * v175: latar pil tipis utk baris lipat (header) supaya terbaca sbg kepala bagian, bukan teks biasa.
 * v177 (laporan user: "ripple effect yang bertumpuk-tumpuk dengan desain pil"): v175 menggambar pil lewat
 * `Modifier.background` DI LUAR TextButton -> dua lapis pil bertumpuk (latar luar setinggi area sentuh 48dp, permukaan
 * tombol + ripple 40dp di dalamnya). Kini latar = `containerColor` tombol itu sendiri: SATU permukaan, ripple
 * tergambar tepat di atas latar yg sama (bentuk & tinggi identik).
 */
@Composable
internal fun foldBarColors(): ButtonColors = ButtonDefaults.textButtonColors(
    containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = FOLD_BAR_ALPHA)
)

@Composable
internal fun LagButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    if (LocalAppTheme.current.raisedControls) {
        NeoButton(onClick = onClick, modifier = modifier, enabled = enabled, tone = NeoTone.BURGUNDY, content = content)
    } else {
        Button(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
    }
}

@Composable
internal fun LagTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    if (LocalAppTheme.current.raisedControls) {
        NeoButton(onClick = onClick, modifier = modifier, enabled = enabled, tone = NeoTone.SAGE, content = content)
    } else {
        FilledTonalButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
    }
}

@Composable
internal fun LagChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    if (LocalAppTheme.current.raisedControls) {
        NeoChip(selected = selected, onClick = onClick, label = label, modifier = modifier)
    } else {
        FilterChip(selected = selected, onClick = onClick, label = label, modifier = modifier)
    }
}

@Composable
internal fun LagSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    if (LocalAppTheme.current.raisedControls) {
        NeoSwitch(checked = checked, modifier = modifier)
    } else {
        Switch(checked = checked, onCheckedChange = null, modifier = modifier)
    }
}

/**
 * Isi baris Pengaturan > Tampilan: pilih tema. Pilihan langsung berlaku & disimpan di prefs `lagfix_theme`.
 * Batch 1.4.17: dulu kartu sendiri (`ThemePickerCard`, judul "Tampilan" + 6 chip); kini hanya isi baris lipat di kartu
 * "Pengaturan lain" (judul = [CollapsibleSection]), jadi memancarkan chip + keterangan langsung ke kolom pemanggil.
 */
@Composable
internal fun ThemePickerContent() {
    val current = LocalAppTheme.current
    val setTheme = LocalAppThemeSetter.current
    AppTheme.entries.forEach { option ->
        LagChip(
            selected = option == current,
            onClick = { setTheme(option) },
            // v174: penanda pilihan = centang di label (dulu hanya warna isian; Pengaturan lain memakai ✓)
            label = { Text(if (option == current) "✓ ${option.label}" else option.label) },
            modifier = Modifier.fillMaxWidth()
        )
    }
    Text(
        current.caption,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (current == AppTheme.PHOSPHOR) RetroPresetPicker()
}

/**
 * Batch 1.4.96 (Phosphor fase 2): lima profil layar (2 per baris, label pendek agar muat tanpa terpotong); hanya tampil
 * saat tema PHOSPHOR. Pilihan langsung berlaku di hero Utama dan disimpan (prefs `lagfix_theme`, kunci `screenPreset`).
 */
@Composable
private fun RetroPresetPicker() {
    val current = LocalRetroPreset.current
    val setPreset = LocalRetroPresetSetter.current
    Text("Layar", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = LagSpacing.sm))
    RetroScreenPreset.entries.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LagSpacing.sm)) {
            pair.forEach { option ->
                LagChip(
                    selected = option == current,
                    onClick = { setPreset(option) },
                    label = { Text(if (option == current) "✓ ${option.label}" else option.label) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (pair.size == 1) Box(Modifier.weight(1f))
        }
    }
}

// --- Baris lipat (Batch 1.4.17) --------------------------------------------------------------------
// Permintaan user: "kartu yang bertumpuk-tumpuk dan bergulir kebawah itu terlalu ramai dan memusingkan" bagi user
// awam. Bagian yang jarang dipakai tidak lagi kartu sendiri: jadi baris polos (judul + ringkasan satu baris + penanda)
// di SATU kartu bersama, dan isinya baru tampil bila diketuk. Beda dari `FoldHeader` (pil) di MainActivity.kt: pil
// dipakai untuk lipatan DI DALAM isi, baris ini untuk tingkat teratas, jadi pil tak bersarang di pil.
private val SECTION_ROW_MIN_HEIGHT = 56.dp // >= 48 dp target sentuh; dua baris teks (judul + ringkasan) muat
private val SECTION_CHEVRON_BOX = 24.dp
private val SECTION_CHEVRON_HALF_WIDTH = 7.dp
private val SECTION_CHEVRON_RISE = 4.dp
private val SECTION_CHEVRON_STROKE = 2.5.dp

/**
 * Padding kolom kartu yang BERAKHIR dengan teks biasa (mis. Jadwal: "Mode sangat sering" + keterangan). Batch 1.4.20
 * (rekaman perangkat 1.4.19): bawah `lg` (16 dp) masih kurang; penggaris ornamen dasar kartu tema Desert (~19 dp dari
 * tepi bawah) menyentuh baris terakhir "(normalnya minimal 15 menit)". Bawah = `xl` (24 dp).
 */
internal val TextCardPadding = PaddingValues(
    start = LagSpacing.lg,
    top = LagSpacing.lg,
    end = LagSpacing.lg,
    bottom = LagSpacing.xl
)

/**
 * Padding kolom di dalam kartu yang berisi baris lipat (Riwayat, Pengaturan lain). Batch 1.4.18 (rekaman perangkat
 * 1.4.17): bawah = `lg` seperti kartu lain, bukan `xs`; dengan `xs` penggaris/ornamen dasar kartu tema (Desert dst.)
 * menimpa teks baris terakhir ("30 proses tercatat", "Info & diagnostik").
 */
internal val FoldCardPadding = PaddingValues(
    start = LagSpacing.lg,
    top = LagSpacing.xs,
    end = LagSpacing.lg,
    bottom = LagSpacing.lg
)

/**
 * Satu baris lipat: [title] + [summary] (opsional, SATU baris pendek; [needsAttention] = amber) + chevron. Ketuk =
 * [onToggle]; isi [content] hanya dikomposisi saat [expanded] (state di luar: pemanggil memegangnya, mis. tersimpan
 * lintas rotasi). TalkBack: tombol dgn status "Terbuka"/"Tertutup"; glif dekoratif (maknanya sudah di status).
 * Pasang beberapa baris dalam SATU kolom kartu dgn [SectionDivider] di antaranya.
 */
@Composable
internal fun CollapsibleSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    needsAttention: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val summaryColor = if (needsAttention) {
        LocalStatusColors.current.warning
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = SECTION_ROW_MIN_HEIGHT)
                .semantics { stateDescription = if (expanded) "Terbuka" else "Tertutup" }
                .clickable(role = Role.Button, onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LagSpacing.md)
        ) {
            Column(Modifier.weight(1f).padding(vertical = LagSpacing.sm)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (summary != null) {
                    Text(summary, style = MaterialTheme.typography.bodySmall, color = summaryColor)
                }
            }
            SectionChevron(expanded, MaterialTheme.colorScheme.primary)
        }
        if (expanded) {
            Column(
                Modifier.fillMaxWidth().padding(bottom = LagSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(LagSpacing.sm),
                content = content
            )
        }
    }
}

// Penanda buka/tutup digambar sendiri, bukan glif ▾/▴: pada rekaman perangkat 1.4.17 glif font hanya ~6 dp dan di baris
// pertama tertutup ornamen kontur kartu, jadi tak terbaca sebagai "bisa diketuk". Tertutup = V, terbuka = ^; warna
// aksen (sama dgn teks lipatan pil) supaya terbaca sebagai kontrol. Dekoratif: maknanya sudah ada di status baris.
@Composable
internal fun SectionChevron(expanded: Boolean, color: Color) {
    // `drawBehind` pada Box, bukan `Canvas(...)`: berkas ini sudah mengimpor `ui.graphics.Canvas` (nama sama).
    Box(
        Modifier
            .size(SECTION_CHEVRON_BOX)
            .clearAndSetSemantics { }
            .drawBehind {
                val half = SECTION_CHEVRON_HALF_WIDTH.toPx()
                val rise = if (expanded) -SECTION_CHEVRON_RISE.toPx() else SECTION_CHEVRON_RISE.toPx()
                val stroke = SECTION_CHEVRON_STROKE.toPx()
                val cx = size.width / 2f
                val cy = size.height / 2f
                val tip = Offset(cx, cy + rise)
                drawLine(color, Offset(cx - half, cy - rise), tip, strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(color, Offset(cx + half, cy - rise), tip, strokeWidth = stroke, cap = StrokeCap.Round)
            }
    )
}
