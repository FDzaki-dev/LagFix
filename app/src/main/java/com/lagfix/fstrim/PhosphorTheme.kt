@file:Suppress("MagicNumber") // file token: angka literal (warna/dp/alpha) memang tempatnya di sini

package com.lagfix.fstrim

import android.content.Context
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
import androidx.compose.ui.graphics.StrokeCap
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
import androidx.core.content.edit
import kotlin.math.roundToInt

// Batch 1.4.95: UPGRADE tema Phosphor CRT ke "Agnostic Retro Hardware Skin System" (`agnostic-retro-hardware-skin.md`),
// dipecah 5 fase (1 fase per giliran): [1] TOKEN + SKEMA: sasis logam hangat 70/20/10 menggantikan tangga hijau
// (berkas ini + NeoThemeTest; SELESAI di batch ini); [2] 5 profil layar (`RetroScreenPreset`): simpan pilihan + bilah
// pemilih di Tampilan + dipakai `.crt-display`/hero; [3] dekorasi padat "bake-once" (`drawWithCache`): 8 sekrup, kisi
// ventilasi, garis sikat, grid kalibrasi, scanline, vinyet; [4] primitif (jarum analog, dua gelombang, rotor, kenop,
// sakelar, tombol taktil, port) di Utama/Pengaturan; [5] widget ikut palet sasis + tes + penyetelan jank.
// Aturan 70/20/10: 70% sasis netral (`AgnosticChassisPalette` canvas/chassis/panel/slot + tinta), 20% layar (preset),
// 10% aksen LED. Token di bawah = nilai PERSIS spesifikasi bagian 1 (dijaga `chassisTokens_matchSpecExactly`).

/** Token sasis & aksen spesifikasi (bagian 1.A). Tinta/LED di sini; JANGAN ubah nilainya tanpa spesifikasi baru. */
internal object AgnosticChassisPalette {
    val canvasBg = Color(0xFF101111)
    val chassisBody = Color(0xFF191B1A)
    val panelSurface = Color(0xFF202322)
    val recessedSlot = Color(0xFF111312)
    val bevelLight = Color(0x14FFFFFF)
    val bevelDark = Color(0xB8000000)
    val inkPrimary = Color(0xFFD8D5CD)
    val inkSecondary = Color(0xFF90948E)
    val inkEngraved = Color(0xFF626661)
    val ledAmber = Color(0xFFE09F5A)
    val ledTerracotta = Color(0xFFCC6B5A)
    val ledSage = Color(0xFF85B59B)
    val ledCyan = Color(0xFF76B5C5)
    val stickerOchre = Color(0xFFC98D55)
}

/**
 * 5 profil layar spesifikasi (bagian 1.B): 3 non-fosfor kalem + 2 fosfor redup. Fase 1 hanya data + tes kontras;
 * Fase 2 (Batch 1.4.96): pilihan tersimpan + pemilih di Tampilan + dipakai hero Utama. [phosphor] = kategori.
 */
internal enum class RetroScreenPreset(
    val phosphor: Boolean,
    val screenBg: Color,
    val primaryInk: Color,
    val secondaryInk: Color,
    val scanlineAlpha: Float,
    val label: String
) {
    WALNUT_HIFI(false, Color(0xFF1C1613), Color(0xFFE6D5C3), Color(0xFFD98A54), 0.04f, "Walnut Hi-Fi"),
    EINK_PAPER(false, Color(0xFF1D1D1B), Color(0xFFD2CEC2), Color(0xFFB8705C), 0.03f, "E-Ink Paper"),
    SMOKED_OLED(false, Color(0xFF0C0E10), Color(0xFFCFD8DC), Color(0xFF76B5C5), 0.03f, "Smoked OLED"),
    P31_SAGE(true, Color(0xFF0F1512), Color(0xFF8FB89E), Color(0xFFE09F5A), 0.20f, "P31 Sage"),
    P3_AMBER(true, Color(0xFF16110C), Color(0xFFDCA268), Color(0xFF85B59B), 0.20f, "P3 Amber");

    companion object {
        /** Bawaan = fosfor hijau (identitas tema "Phosphor CRT" tetap terjaga). */
        val DEFAULT = P31_SAGE

        // Batch 1.4.96 (fase 2): disimpan di berkas prefs yang SAMA dgn tema (`lagfix_theme`, pola `readAppTheme`).
        private const val PREFS = "lagfix_theme"
        private const val KEY = "screenPreset"

        /** Nama tersimpan -> profil; null/tak dikenal -> [DEFAULT]. Murni (diuji unit). */
        fun parse(name: String?): RetroScreenPreset = entries.firstOrNull { it.name == name } ?: DEFAULT

        fun read(ctx: Context): RetroScreenPreset =
            parse(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))

        fun write(ctx: Context, preset: RetroScreenPreset) {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString(KEY, preset.name) }
        }
    }
}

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
    // Batch 1.4.95: nama lama DIPERTAHANKAN (puluhan pemakai), isinya kini dipetakan dari `AgnosticChassisPalette`
    // (bodi) — Canvas/Surface/Elevated/Recessed = canvasBg/chassisBody/panelSurface/recessedSlot; InkBright = tinta
    // putih-tulang (teks utama), InkPrimary = ledSage (aksen & status aktif), Amber = ledAmber.
    val Canvas = AgnosticChassisPalette.canvasBg
    val Surface = AgnosticChassisPalette.chassisBody
    val Elevated = AgnosticChassisPalette.panelSurface
    val Recessed = AgnosticChassisPalette.recessedSlot
    val InkBright = AgnosticChassisPalette.inkPrimary
    val InkPrimary = AgnosticChassisPalette.ledSage
    val InkSecondary = AgnosticChassisPalette.inkEngraved // 2,71 di pelat: HANYA garis/tepi, bukan teks
    val Amber = AgnosticChassisPalette.ledAmber
    val GlowPhosphor = Color(0x3885B59B) // ledSage alpha 0,22 (halo LED = `LED_HALO_ALPHA`)
    val GlowAmber = Color(0x38E09F5A) // ledAmber alpha 0,22

    // --- Turunan (BUKAN token spesifikasi: spesifikasi tak punya tepi/kartu-gelap/teks-redup) ---
    val InkMuted = Color(0xFF3F423F) // abu hangat di antara InkEngraved dan pelat; hanya dekorasi
    val BorderSubtle = Color(0xFF252827) // tepi halus; onSurfaceVariant di atasnya 4,83
    val BorderStrong = Color(0xFF3A3E3C) // tepi tegas / rim bezel
    val InkSecondaryText = AgnosticChassisPalette.inkSecondary // teks kecil: 5,14 di pelat terterang
    val NavBar = Color(0xCC101111) // canvasBg 80%
}

internal val phosphorScheme = darkColorScheme(
    primary = PhosphorPalette.InkPrimary,
    onPrimary = Color(0xFF0B1410),
    primaryContainer = Color(0xFF2B4A3B),
    onPrimaryContainer = PhosphorPalette.InkBright,
    inversePrimary = Color(0xFF2A6247),
    secondary = PhosphorPalette.Amber,
    onSecondary = Color(0xFF2A1A07),
    secondaryContainer = Color(0xFF3F2E1A),
    onSecondaryContainer = Color(0xFFF2DDBF),
    tertiary = AgnosticChassisPalette.ledCyan, // telemetri sekunder (spesifikasi)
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
    surfaceContainerHighest = Color(0xFF292C2A)
)

// Spesifikasi: accent-phosphor = "status aktif", accent-amber = "peringatan".
internal val phosphorStatusColors = StatusColors(success = PhosphorPalette.InkPrimary, warning = PhosphorPalette.Amber)

/** Tinta relief sasis (Batch 1.4.95): bayangan hitam netral, cahaya bevel = tinta putih-tulang dari kiri-atas. */
internal val PhosphorInk = NeoInk(
    shadow = Color(0xFF030303),
    inset = Color(0xFF010101),
    light = PhosphorPalette.InkBright
)

/** Isi pelat kartu: Elevated (kiri-atas) -> Surface (kanan-bawah) = cembung halus, keduanya token spesifikasi. */
internal val PhosphorPlate = NeoFill(PhosphorPalette.Elevated, PhosphorPalette.Surface, PhosphorInk)

/**
 * Kulit komponen di atas mesin Neo (Batch 1.4.95: palet sasis hangat): tombol utama = ledSage (teks gelap),
 * tonal arang hangat, chip & switch senada (track aktif tetap hijau-tua agar knob terbaca >= 3:1). Kontras teks
 * dijaga NeoThemeTest (>= 4,5 di ujung terterang gradien isi).
 */
internal val PhosphorSkin = NeoSkin(
    primary = NeoVariant(
        raised = NeoFill(PhosphorPalette.InkPrimary, Color(0xFF6E9C84), PhosphorInk),
        sunk = NeoFill(Color(0xFF628F78), Color(0xFF6E9C84), PhosphorInk),
        text = Color(0xFF0B1410)
    ),
    tonal = NeoVariant(
        raised = NeoFill(Color(0xFF2A2D2B), Color(0xFF232625), PhosphorInk),
        sunk = NeoFill(Color(0xFF121413), Color(0xFF181B19), PhosphorInk),
        text = PhosphorPalette.InkBright
    ),
    chip = NeoVariant(
        raised = NeoFill(Color(0xFF282B29), Color(0xFF212423), PhosphorInk),
        sunk = NeoFill(PhosphorPalette.Recessed, Color(0xFF0E100F), PhosphorInk),
        text = PhosphorPalette.InkPrimary,
        accent = PhosphorPalette.InkPrimary
    ),
    disabled = NeoFill(Color(0xFF242726), Color(0xFF1E2120), PhosphorInk),
    switch = NeoSwitchSkin(
        trackOn = NeoFill(Color(0xFF1F3F30), Color(0xFF29503D), PhosphorInk),
        trackOff = NeoFill(PhosphorPalette.Recessed, Color(0xFF0F1110), PhosphorInk),
        knobOn = NeoFill(PhosphorPalette.InkBright, PhosphorPalette.InkPrimary, PhosphorInk),
        knobOff = NeoFill(Color(0xFF7A7E78), PhosphorPalette.InkSecondary, PhosphorInk)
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
        drawGraticule()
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

/** Kisi graticule layar osiloskop: SATU `drawPoints`; terlihat di sela kartu, bilah judul, dan bilah navigasi. */
private fun DrawScope.drawGraticule() {
    val step = size.width / PhosphorGeometry.GRATICULE_COLUMNS
    val lines = ArrayList<Offset>()
    var x = step
    while (x < size.width) {
        lines += Offset(x, 0f)
        lines += Offset(x, size.height)
        x += step
    }
    var y = step
    while (y < size.height) {
        lines += Offset(0f, y)
        lines += Offset(size.width, y)
        y += step
    }
    drawPoints(
        points = lines,
        pointMode = PointMode.Lines,
        color = PhosphorPalette.InkPrimary.copy(alpha = PhosphorGeometry.GRATICULE_ALPHA),
        strokeWidth = 1f
    )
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

    // Batch 1.4.41 (laporan user: "dekorasi masih kosong melompong"): ornamen 1.4.38-1.4.40 SEMUA gelap di atas pelat
    // yang sudah gelap = tak terlihat. Kini ada ornamen BERCAHAYA (fosfor/amber) yang HANYA di bingkai tepi kartu
    // (di dalam padding isi 16 dp, jadi tak pernah di bawah teks): siku sudut, penggaris tepi, lampu indikator, celah
    // ventilasi; plus garis scan bercahaya di antara garis gelap. Semua ukuran dalam dp (dikali kerapatan layar).
    const val SCAN_GLOW_ALPHA = 0.04f // 0,04 = batas aman: teks sekunder di pelat terterang tetap 4,68 (>= 4,5)
    const val BRACKET_INSET_DP = 5f
    const val BRACKET_ARM_DP = 12f
    const val BRACKET_STROKE_DP = 1.5f
    const val BRACKET_ALPHA = 0.65f
    const val TICK_SPACING_DP = 8f
    const val TICK_INSET_DP = 3f
    const val TICK_LEN_DP = 3f
    const val TICK_MAJOR_LEN_DP = 6f
    const val TICK_MAJOR_EVERY = 5
    const val TICK_ALPHA = 0.35f
    const val VENT_COUNT = 7
    const val VENT_SLOT_DP = 6f
    const val VENT_GAP_DP = 4f
    const val VENT_INSET_DP = 5f
    const val VENT_ALPHA = 0.45f
    const val INDICATOR_COUNT = 3
    const val INDICATOR_INSET_X_DP = 12f
    const val INDICATOR_GAP_DP = 9f
    const val INDICATOR_Y_DP = 6f
    const val INDICATOR_RADIUS_DP = 2f
    const val GRATICULE_COLUMNS = 10
    const val GRATICULE_ALPHA = 0.07f

    /** Siku sudut `.crt-bracket`: 4 sudut x 2 lengan (pasangan titik), [BRACKET_INSET_DP] dari tepi kartu w x h. */
    fun bracketLines(w: Float, h: Float, density: Float): List<Offset> {
        val inset = BRACKET_INSET_DP * density
        val arm = BRACKET_ARM_DP * density
        val r = w - inset
        val b = h - inset
        return listOf(
            Offset(inset, inset), Offset(inset + arm, inset), Offset(inset, inset), Offset(inset, inset + arm),
            Offset(r, inset), Offset(r - arm, inset), Offset(r, inset), Offset(r, inset + arm),
            Offset(inset, b), Offset(inset + arm, b), Offset(inset, b), Offset(inset, b - arm),
            Offset(r, b), Offset(r - arm, b), Offset(r, b), Offset(r, b - arm)
        )
    }

    /** Penggaris tepi kiri + kanan: garis pendek tiap [TICK_SPACING_DP], tiap ke-[TICK_MAJOR_EVERY] lebih panjang. */
    fun tickLines(w: Float, h: Float, density: Float): List<Offset> {
        val spacing = TICK_SPACING_DP * density
        if (spacing <= 0f || h <= 0f) return emptyList()
        val clear = (BRACKET_INSET_DP + BRACKET_ARM_DP + 2f) * density // jangan menabrak siku sudut
        val inset = TICK_INSET_DP * density
        val out = ArrayList<Offset>()
        for (i in 0 until (h / spacing).toInt()) {
            val y = (i + 0.5f) * spacing
            if (y < clear || y > h - clear) continue
            val len = (if (i % TICK_MAJOR_EVERY == 0) TICK_MAJOR_LEN_DP else TICK_LEN_DP) * density
            out += Offset(inset, y)
            out += Offset(inset + len, y)
            out += Offset(w - inset, y)
            out += Offset(w - inset - len, y)
        }
        return out
    }

    /** Celah ventilasi: [VENT_COUNT] garis pendek rata di tengah dasar kartu; kartu terlalu sempit = kosong. */
    fun ventLines(w: Float, h: Float, density: Float): List<Offset> {
        val slot = VENT_SLOT_DP * density
        val gap = VENT_GAP_DP * density
        val x0 = (w - (VENT_COUNT * slot + (VENT_COUNT - 1) * gap)) / 2f
        if (x0 < 0f) return emptyList()
        val y = h - VENT_INSET_DP * density
        return (0 until VENT_COUNT).flatMap { i ->
            val x = x0 + i * (slot + gap)
            listOf(Offset(x, y), Offset(x + slot, y))
        }
    }

    /** Pusat lampu indikator di pojok kanan-atas (indeks 0 = paling kanan), baris tunggal. */
    fun indicatorCenters(w: Float, density: Float): List<Offset> = (0 until INDICATOR_COUNT).map { i ->
        Offset(w - (INDICATOR_INSET_X_DP + i * INDICATOR_GAP_DP) * density, INDICATOR_Y_DP * density)
    }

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
internal fun Modifier.phosphorDisplay(
    edge: Color = PhosphorPalette.BorderStrong,
    screen: Color = PhosphorPalette.Recessed,
    scanlineAlpha: Float = 0f
): Modifier = this.drawWithCache {
    val radius = PhosphorRadius.toPx()
    val half = PhosphorFrameWidth.toPx() / 2f
    val stroke = Stroke(width = PhosphorFrameWidth.toPx())
    val well = PhosphorInk.inset.copy(alpha = PhosphorGeometry.WELL_ALPHA)
    // Batch 1.4.96: scanline profil layar (alpha dari preset; 0 = tanpa garis). Digambar DI BELAKANG teks, gelap saja.
    val scan = if (scanlineAlpha > 0f) {
        PhosphorGeometry.scanlineYs(size.height, PhosphorGeometry.SCAN_SPACING_DP.dp.toPx())
            .flatMap { y -> listOf(Offset(0f, y), Offset(size.width, y)) }
    } else {
        emptyList()
    }
    val scanStroke = 0.5.dp.toPx().coerceAtLeast(1f)
    val scanColor = PhosphorInk.shadow.copy(alpha = scanlineAlpha)
    onDrawBehind {
        drawRoundRect(color = screen, cornerRadius = CornerRadius(radius))
        if (scan.isNotEmpty()) {
            drawPoints(points = scan, pointMode = PointMode.Lines, color = scanColor, strokeWidth = scanStroke)
        }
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

/** Garis scan BERCAHAYA (fosfor, alpha 0,04) di sela garis gelap: terlihat sbg alur terang halus di pelat gelap. */
private fun DrawScope.drawGlowScanlines(lines: List<Offset>, strokePx: Float) {
    drawPoints(
        points = lines,
        pointMode = PointMode.Lines,
        color = PhosphorPalette.InkPrimary.copy(alpha = PhosphorGeometry.SCAN_GLOW_ALPHA),
        strokeWidth = strokePx
    )
}

/** Geometri ornamen bingkai hasil [PhosphorGeometry] (dihitung sekali per ukuran kartu, dipakai tiap frame). */
private class BezelOrnament(
    val brackets: List<Offset>,
    val ticks: List<Offset>,
    val vents: List<Offset>,
    val lamps: List<Offset>,
    val density: Float
)

/**
 * Ornamen BERCAHAYA di bingkai tepi kartu (selalu di dalam padding isi, tak pernah di bawah teks): siku sudut fosfor,
 * penggaris tepi, celah ventilasi amber, dan tiga lampu indikator (fosfor, amber, padam). Empat operasi `drawPoints`
 * + tiga lingkaran, tanpa blur/shader.
 */
private fun DrawScope.drawBezel(o: BezelOrnament) {
    drawPoints(
        points = o.brackets,
        pointMode = PointMode.Lines,
        color = PhosphorPalette.InkPrimary.copy(alpha = PhosphorGeometry.BRACKET_ALPHA),
        strokeWidth = PhosphorGeometry.BRACKET_STROKE_DP * o.density,
        cap = StrokeCap.Square
    )
    drawPoints(
        points = o.ticks,
        pointMode = PointMode.Lines,
        color = PhosphorPalette.InkPrimary.copy(alpha = PhosphorGeometry.TICK_ALPHA),
        strokeWidth = o.density.coerceAtLeast(1f)
    )
    drawPoints(
        points = o.vents,
        pointMode = PointMode.Lines,
        color = PhosphorPalette.Amber.copy(alpha = PhosphorGeometry.VENT_ALPHA),
        strokeWidth = PhosphorGeometry.BRACKET_STROKE_DP * o.density,
        cap = StrokeCap.Round
    )
    val lampColors = listOf(PhosphorPalette.InkPrimary, PhosphorPalette.Amber, PhosphorPalette.InkMuted)
    o.lamps.forEachIndexed { i, c ->
        drawCircle(lampColors[i % lampColors.size], PhosphorGeometry.INDICATOR_RADIUS_DP * o.density, c)
    }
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
    val scanSpacing = PhosphorGeometry.SCAN_SPACING_DP.dp.toPx()
    val scanlines = PhosphorGeometry.scanlineYs(h, scanSpacing)
        .flatMap { y -> listOf(Offset(0f, y), Offset(w, y)) }
    val scanStroke = 0.5.dp.toPx().coerceAtLeast(1f)
    val bezel = PhosphorGeometry.BEZEL_DP.dp.toPx()
    val density = 1.dp.toPx()
    val glowLines = PhosphorGeometry.scanlineYs(h - scanSpacing / 2f, scanSpacing)
        .flatMap { y -> listOf(Offset(0f, y + scanSpacing / 2f), Offset(w, y + scanSpacing / 2f)) }
    val ornament = BezelOrnament(
        brackets = PhosphorGeometry.bracketLines(w, h, density),
        ticks = PhosphorGeometry.tickLines(w, h, density),
        vents = PhosphorGeometry.ventLines(w, h, density),
        lamps = PhosphorGeometry.indicatorCenters(w, density),
        density = density
    )
    val wellColor = PhosphorInk.inset.copy(alpha = PhosphorGeometry.WELL_ALPHA)
    onDrawBehind {
        drawVignette(vignette)
        drawScanlines(scanlines, scanStroke)
        drawGlowScanlines(glowLines, scanStroke)
        inset(bezel) { drawWellInset((radius - bezel).coerceAtLeast(0f), PhosphorGeometry.WELL_DEPTH_DP, wellColor) }
        drawRoundRect(
            color = frameColor,
            topLeft = Offset(half, half),
            size = Size(w - 2f * half, h - 2f * half),
            cornerRadius = CornerRadius((radius - half).coerceAtLeast(0f)),
            style = stroke
        )
        drawLine(brush = sheen, start = Offset(radius, 0.5f), end = Offset(w - radius, 0.5f), strokeWidth = 1f)
        drawBezel(ornament)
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
                .retroScrews() // Batch 1.4.97 (fase 3a): sekrup sasis (RetroDecor.kt)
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
