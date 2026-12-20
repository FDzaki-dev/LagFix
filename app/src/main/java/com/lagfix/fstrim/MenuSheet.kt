package com.lagfix.fstrim

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Satu halaman isi sheet; dipecah per halaman supaya isi yang penuh digeser menyamping, bukan menjalar ke bawah. */
internal typealias MenuPage = @Composable ColumnScope.() -> Unit

private const val FIT_STEP = 0.92f

/** Batas bawah skala [FitText]; di bawah ini teks tetap utuh (tanpa elipsis/klip) dan skala dasar tema yang menjaga. */
internal const val FIT_TEXT_MIN = 0.6f

/** Skala berikutnya sesudah teks masih melebar: 8% lebih kecil, tak lebih kecil dari [FIT_TEXT_MIN]. Murni. */
internal fun nextFitScale(current: Float): Float = (current * FIT_STEP).coerceAtLeast(FIT_TEXT_MIN)

/** Sisa ruang 2% di tepi saat [fitTextScale] mencocokkan lebar, supaya tata letak berikutnya pasti muat. */
private const val FIT_TEXT_MARGIN = 0.98f

/**
 * Batch 1.4.48 (anti-jank): skala berikutnya untuk teks yang melebar, dihitung SEKALI dari lebar nyata ([needed] px
 * pada skala [current]) terhadap lebar tersedia ([available] px), bukan merayap 8% per rekomposisi. Selalu mengecil
 * (paling tidak [FIT_TEXT_MARGIN] x [current]) dan tak lebih kecil dari [FIT_TEXT_MIN]; ukuran tak valid ->
 * [nextFitScale]. Murni.
 */
internal fun fitTextScale(current: Float, available: Float, needed: Float): Float =
    if (available <= 0f || needed <= 0f) {
        nextFitScale(current)
    } else {
        (minOf(current * available / needed, current) * FIT_TEXT_MARGIN).coerceAtLeast(FIT_TEXT_MIN)
    }

/** Lebar jendela app (dp) dari `WindowInfo.containerSize` (bukan `Configuration.screenWidthDp`, lint run 90). */
@Composable
internal fun windowWidthDp(): Int =
    (LocalWindowInfo.current.containerSize.width / LocalDensity.current.density).toInt()

/** Tinggi jendela app (dp), sumber sama dengan [windowWidthDp]. */
@Composable
internal fun windowHeightDp(): Float = LocalWindowInfo.current.containerSize.height / LocalDensity.current.density

/**
 * Batch 1.4.27 (perintah user: app bebas elipsis/klip/terbungkus, dinamis mengikuti dpi): teks SATU baris yang mengecil
 * sendiri sampai muat lebar yang tersedia, tanpa `Ellipsis`/`Clip` dan tanpa membungkus. Berlaku di lebar/dpi/skala
 * font APA PUN karena mengukur hasil tata letak nyata (`didOverflowWidth`), bukan menebak. Hanya mengecil; kunci
 * `text`/`fontSize`/lebar jendela mengatur ulang skala (mis. rotasi).
 */
@Composable
internal fun FitText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null
) {
    val widthDp = windowWidthDp()
    var scale by remember(text, style.fontSize, widthDp) { mutableFloatStateOf(1f) }
    val fitted = if (style.fontSize.isSpecified) style.copy(fontSize = style.fontSize * scale) else style
    Text(
        text = text,
        modifier = modifier,
        color = color,
        textAlign = textAlign,
        style = fitted,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Visible,
        onTextLayout = {
            if (it.didOverflowWidth && scale > FIT_TEXT_MIN) {
                scale = fitTextScale(
                    scale,
                    it.layoutInput.constraints.maxWidth.toFloat(),
                    it.multiParagraph.maxIntrinsicWidth
                )
            }
        }
    )
}

private val MENU_ROW_MIN_HEIGHT = 56.dp // >= 48 dp target sentuh; judul + ringkasan satu baris
private val MENU_CHEVRON_BOX = 28.dp
private val MENU_CHEVRON_HALF_HEIGHT = 4.5.dp
private val MENU_CHEVRON_RUN = 2.5.dp
private val MENU_CHEVRON_STROKE = 1.75.dp
private val MENU_CHEVRON_RIM = 1.dp
private const val MENU_CHEVRON_WELL = 0.32f // sumur cakram: hitam transparan (gelap saja)
private const val MENU_CHEVRON_RIM_DARK = 0.45f // bingkai: gelap kiri-atas ...
private const val MENU_CHEVRON_RIM_LIGHT = 0.20f // ... terang kanan-bawah (cekung)
private const val MENU_CHEVRON_NUDGE_DP = 0.5f // geser kanan: koreksi optik agar ujung panah tampak di tengah

/**
 * Batch 1.4.27 (perintah user: menu dikelompokkan per sheet, bukan menjalar ke bawah): satu baris menu = [title] +
 * [summary] (satu baris; [needsAttention] = amber) + panah kanan. Ketuk = [onClick] membuka [MenuSheet]; isi tak
 * pernah mengembang di tempat. Tanpa ripple (indikasi dimatikan di `LagFixTheme`). TalkBack: tombol.
 */
@Composable
internal fun SheetMenuRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    needsAttention: Boolean = false
) {
    val summaryColor = if (needsAttention) {
        LocalStatusColors.current.warning
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = MENU_ROW_MIN_HEIGHT)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LagSpacing.md)
    ) {
        Column(Modifier.weight(1f).padding(vertical = LagSpacing.sm)) {
            FitText(title, style = MaterialTheme.typography.titleMedium)
            if (summary != null) {
                FitText(summary, style = MaterialTheme.typography.bodySmall, color = summaryColor)
            }
        }
        MenuChevron(MaterialTheme.colorScheme.primary)
    }
}

/** Nada status tile segmen: [OK] = LED hijau, [ATTENTION] = amber + pil aksi, [NEUTRAL] = LED redup (info). */
internal enum class SegmentTone { NEUTRAL, OK, ATTENTION }

private val SEGMENT_RADIUS = 14.dp
private val SEGMENT_MIN_HEIGHT = 60.dp // >= 48 dp target sentuh
private val SEGMENT_NAV_MIN_HEIGHT = 112.dp // ubin navigasi bertumpuk (grid 2 kolom): lega, mudah diketuk
private val SEGMENT_LED = 12.dp
private val SEGMENT_BORDER = 1.dp
private val SEGMENT_PILL_H = 12.dp
private val SEGMENT_PILL_V = 4.dp
private const val SEGMENT_WELL_TOP = 0.10f // sumur GELAP (tinta bayangan): hanya menaikkan kontras teks terang
private const val SEGMENT_WELL_BOTTOM = 0.22f
private const val SEGMENT_RIM_DARK = 0.35f
private const val SEGMENT_RIM_LIGHT = 0.16f
private const val SEGMENT_ATTENTION_RIM = 0.60f
private const val SEGMENT_ATTENTION_RIM_SOFT = 0.28f
private const val SEGMENT_LED_WELL = 0.45f
private const val SEGMENT_LED_CORE = 0.62f
private const val SEGMENT_LED_DIM = 0.50f
private const val SEGMENT_PILL_RIM = 0.70f
private const val SEGMENT_PRESS_SCALE = 0.98f
private const val SEGMENT_PRESS_ALPHA = 0.85f

/**
 * Batch 1.4.68 (perintah user: menu segmentasi tab Pengaturan lebih premium & actionable): satu segmen menu = sumur
 * cekung gelap berbingkai tipis (rim gelap kiri-atas -> terang kanan-bawah, 1 dp) + LED status + [title] + [summary]
 * (satu baris; amber bila [tone] = ATTENTION) + penutup kanan: pil [actionLabel] bila perlu tindakan, selain itu panah.
 * Hanya gradien + garis tipis (tanpa blur/shadow/shader), tanpa ripple: umpan tekan = skala/alpha lewat `graphicsLayer`
 * (dibaca di fase gambar, tanpa rekomposisi). Latar GELAP saja agar teks tak turun kontrasnya di tema mana pun.
 * TalkBack: tombol + status "Perlu tindakan" bila ATTENTION; LED dekoratif. [SheetMenuRow] tetap utk tempat lain.
 * Batch 1.4.99: [stacked] = ubin navigasi bertumpuk utk grid 2 kolom (tinggi min 112 dp; judul/ringkasan membungkus).
 */
@Composable
internal fun SettingsSegmentTile(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    tone: SegmentTone = SegmentTone.NEUTRAL,
    actionLabel: String? = null,
    stacked: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val status = LocalStatusColors.current
    val attention = tone == SegmentTone.ATTENTION
    val accent = when (tone) {
        SegmentTone.ATTENTION -> status.warning
        SegmentTone.OK -> status.success
        SegmentTone.NEUTRAL -> scheme.onSurfaceVariant.copy(alpha = SEGMENT_LED_DIM)
    }
    val rimStart = if (attention) {
        status.warning.copy(alpha = SEGMENT_ATTENTION_RIM)
    } else {
        Color.Black.copy(alpha = SEGMENT_RIM_DARK)
    }
    val rimEnd = if (attention) {
        status.warning.copy(alpha = SEGMENT_ATTENTION_RIM_SOFT)
    } else {
        scheme.onSurface.copy(alpha = SEGMENT_RIM_LIGHT)
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val tileModifier = modifier
        .fillMaxWidth()
        .graphicsLayer {
            val scale = if (pressed) SEGMENT_PRESS_SCALE else 1f
            scaleX = scale
            scaleY = scale
            alpha = if (pressed) SEGMENT_PRESS_ALPHA else 1f
        }
        .drawWithCache {
            val radius = CornerRadius(SEGMENT_RADIUS.toPx())
            val half = SEGMENT_BORDER.toPx() / 2f
            val well = Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = SEGMENT_WELL_TOP), Color.Black.copy(alpha = SEGMENT_WELL_BOTTOM))
            )
            val rim = Brush.linearGradient(listOf(rimStart, rimEnd), Offset.Zero, Offset(size.width, size.height))
            val rimStroke = Stroke(width = SEGMENT_BORDER.toPx())
            val rimSize = Size(size.width - half * 2f, size.height - half * 2f)
            onDrawBehind {
                drawRoundRect(well, cornerRadius = radius)
                drawRoundRect(rim, Offset(half, half), rimSize, radius, style = rimStroke)
            }
        }
        .heightIn(min = if (stacked) SEGMENT_NAV_MIN_HEIGHT else SEGMENT_MIN_HEIGHT)
        .semantics { if (attention) stateDescription = "Perlu tindakan" }
        .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
    val led: @Composable () -> Unit = {
        Box(
            Modifier
                .size(SEGMENT_LED)
                .clearAndSetSemantics { }
                .drawBehind {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension / 2f
                    drawCircle(Color.Black.copy(alpha = SEGMENT_LED_WELL), radius = r, center = center)
                    drawCircle(accent, radius = r * SEGMENT_LED_CORE, center = center)
                }
        )
    }
    val pillModifier = Modifier
        .border(SEGMENT_BORDER, status.warning.copy(alpha = SEGMENT_PILL_RIM), CircleShape)
        .padding(horizontal = SEGMENT_PILL_H, vertical = SEGMENT_PILL_V)
    if (stacked) {
        // Ubin navigasi (grid 2 kolom): LED + penutup di baris atas, judul + ringkasan MEMBUNGKUS (tanpa ellipsis,
        // tanpa mengecil) di bawahnya. Teks biasa (bukan FitText) supaya aman utk pengukuran intrinsik grid.
        Column(
            tileModifier.padding(LagSpacing.md),
            verticalArrangement = Arrangement.spacedBy(LagSpacing.xs)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                led()
                if (attention && actionLabel != null) {
                    Text(
                        actionLabel,
                        modifier = pillModifier,
                        style = MaterialTheme.typography.labelLarge,
                        color = status.warning
                    )
                } else {
                    MenuChevron(scheme.primary)
                }
            }
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (summary != null) {
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (attention) status.warning else scheme.onSurfaceVariant
                )
            }
        }
    } else {
        Row(
            tileModifier.padding(horizontal = LagSpacing.md, vertical = LagSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LagSpacing.md)
        ) {
            led()
            Column(Modifier.weight(1f)) {
                FitText(title, style = MaterialTheme.typography.titleMedium)
                if (summary != null) {
                    FitText(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (attention) status.warning else scheme.onSurfaceVariant
                    )
                }
            }
            if (attention && actionLabel != null) {
                FitText(
                    actionLabel,
                    modifier = pillModifier,
                    style = MaterialTheme.typography.labelLarge,
                    color = status.warning
                )
            } else {
                MenuChevron(scheme.primary)
            }
        }
    }
}

// Batch 1.4.101 (perintah user: simbol navigasi lebih estetik/premium): "tombol navigasi" = cakram cekung gelap 28 dp
// berbingkai tipis (gelap kiri-atas -> terang kanan-bawah) berisi chevron ramping 1,75 dp berujung bulat, warna aksen
// [color]. Digambar sendiri (pola `SectionChevron`), SEKALI per ukuran (`drawWithCache`), tanpa blur/shadow/shader;
// dekoratif, maknanya ada di peran tombol baris/ubin.
@Composable
internal fun MenuChevron(color: Color, pointLeft: Boolean = false) {
    Box(
        Modifier
            .size(MENU_CHEVRON_BOX)
            .clearAndSetSemantics { }
            .drawWithCache {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f
                val rimWidth = MENU_CHEVRON_RIM.toPx()
                val rim = Brush.linearGradient(
                    listOf(
                        Color.Black.copy(alpha = MENU_CHEVRON_RIM_DARK),
                        Color.White.copy(alpha = MENU_CHEVRON_RIM_LIGHT)
                    ),
                    Offset.Zero,
                    Offset(size.width, size.height)
                )
                val half = MENU_CHEVRON_HALF_HEIGHT.toPx()
                val run = MENU_CHEVRON_RUN.toPx()
                val stroke = MENU_CHEVRON_STROKE.toPx()
                val nudge = MENU_CHEVRON_NUDGE_DP.dp.toPx()
                val dir = if (pointLeft) -1f else 1f // Batch 1.4.102: panah kiri = tombol kembali halaman penuh
                val tip = Offset(center.x + dir * (run + nudge), center.y)
                val upper = Offset(center.x + dir * (nudge - run), center.y - half)
                val lower = Offset(center.x + dir * (nudge - run), center.y + half)
                onDrawBehind {
                    drawCircle(Color.Black.copy(alpha = MENU_CHEVRON_WELL), radius = radius, center = center)
                    drawCircle(rim, radius = radius - rimWidth / 2f, center = center, style = Stroke(width = rimWidth))
                    drawLine(color, upper, tip, strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(color, lower, tip, strokeWidth = stroke, cap = StrokeCap.Round)
                }
            }
    )
}

/** Tinggi sheet = pecahan TETAP dari tinggi jendela, apa pun isinya: tak melompat saat dibuka/isi berubah. */
internal const val SHEET_HEIGHT_FRACTION = 0.82f
private const val SHEET_CHROME_DP = 150f // handle + titik halaman + judul + jarak
private const val LOG_ROW_DP = 46f
private const val MIN_ROWS_PER_PAGE = 3
private const val MAX_ROWS_PER_PAGE = 12
private val SWIPE_THRESHOLD = 48.dp
private val DOT_TOUCH = 24.dp
private val DOT_SIZE = 7.dp
private val DOT_WIDTH_ACTIVE = 20.dp

/**
 * Banyak baris daftar (+ [LOG_ROW_DP] x skala font) yang muat dalam SATU halaman sheet pada jendela setinggi
 * [windowHeightDp]; dibatasi 3..12. Dinamis terhadap dpi/ukuran tampilan/skala font. Murni.
 */
internal fun rowsPerPage(windowHeightDp: Float, fontScale: Float): Int {
    val available = windowHeightDp * SHEET_HEIGHT_FRACTION - SHEET_CHROME_DP
    return (available / (LOG_ROW_DP * fontScale.coerceAtLeast(1f))).toInt()
        .coerceIn(MIN_ROWS_PER_PAGE, MAX_ROWS_PER_PAGE)
}

/**
 * Pecah [total] baris jadi halaman: halaman pertama memuat paling banyak [firstCap] baris (sisa ruangnya dipakai
 * kepala halaman), halaman berikutnya [cap]. Selalu >= 1 halaman (total 0 = satu halaman kosong). Murni.
 */
internal fun pageSlices(total: Int, firstCap: Int, cap: Int): List<IntRange> {
    val first = firstCap.coerceIn(0, total.coerceAtLeast(0))
    val slices = mutableListOf(0 until first)
    var start = first
    val step = cap.coerceAtLeast(1)
    while (start < total) {
        val end = minOf(start + step, total)
        slices += start until end
        start = end
    }
    return slices
}

/** Halaman tujuan sesudah geseran horizontal [dragPx] (negatif = ke kiri = halaman berikutnya). Murni. */
internal fun swipeTarget(current: Int, count: Int, dragPx: Float, thresholdPx: Float): Int = when {
    dragPx <= -thresholdPx -> (current + 1).coerceAtMost(count - 1)
    dragPx >= thresholdPx -> (current - 1).coerceAtLeast(0)
    else -> current
}

/** Batas bawah skala [FitPage]: di bawah ini isi dipotong (hanya font/tampilan ekstrem); di atasnya SELALU utuh. */
internal const val FIT_PAGE_MIN = 0.45f

/**
 * Skala (<= 1) agar isi setinggi [natural] px muat tinggi [available] px tanpa menggulir. Tak pernah memperbesar;
 * dibatasi [FIT_PAGE_MIN]. Murni.
 */
internal fun fitScale(natural: Int, available: Int): Float =
    if (natural <= 0 || available <= 0 || natural <= available) {
        1f
    } else {
        (available.toFloat() / natural).coerceIn(FIT_PAGE_MIN, 1f)
    }

private enum class FitSlot { Probe, Body }

@Composable
private fun PageColumn(content: MenuPage) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LagSpacing.md)) { content() }
}

/**
 * Batch 1.4.55 (anti-jank, pengganti "matikan animasi tinggi kartu"): slot `Probe` yang TAK TERLIHAT ([hidden] = isi
 * sedang diperkecil, yang digambar slot `Body`) memakai kartu tanpa animasi tinggi ([LocalCardSizeAnimation] false):
 * tinggi alaminya langsung final, jadi skala tak berubah tiap frame dan `Probe` tak ikut diukur ulang per frame.
 * Animasi tinggi kartu di `Body` (yang terlihat) dan di `Probe` saat isi muat (skala 1) tetap hidup.
 */
@Composable
private fun ProbeColumn(content: MenuPage, hidden: State<Boolean>) {
    CompositionLocalProvider(LocalCardSizeAnimation provides !hidden.value) { PageColumn(content) }
}

/**
 * Batch 1.4.34 (perintah user: bebas dari scrolling; 1.4.35: juga halaman tab, `LagTabPager`): isi satu halaman
 * SELALU muat tinggi halaman tanpa `verticalScroll`.
 * Isi diukur dulu (slot `Probe`, tinggi bebas); bila lebih tinggi dari ruang yang ada, isi digambar lagi pada lebar
 * `lebar / skala` lalu diperkecil seragam ([fitScale]) sehingga memenuhi lebar dan muat tinggi. Isi yang pas tak
 * diubah (skala 1). Teks, sakelar, dan area sentuh ikut mengecil bersama; sentuhan tetap tepat (graphicsLayer).
 */
@Composable
internal fun FitPage(modifier: Modifier = Modifier, content: MenuPage) {
    val probeHidden = remember { mutableStateOf(false) }
    SubcomposeLayout(modifier.clipToBounds()) { constraints ->
        val maxW = constraints.maxWidth
        val maxH = constraints.maxHeight
        val probe = subcompose(FitSlot.Probe) { ProbeColumn(content, probeHidden) }
            .map { it.measure(Constraints(maxWidth = maxW)) }
        val scale = fitScale(probe.maxOfOrNull { it.height } ?: 0, maxH)
        val scaled = scale < 1f
        if (probeHidden.value != scaled) probeHidden.value = scaled // hanya saat berubah; komposisi `Probe` menyusul
        val placeables = if (scale >= 1f) {
            probe
        } else {
            val innerW = (maxW / scale).roundToInt()
            subcompose(FitSlot.Body) { PageColumn(content) }.map { it.measure(Constraints(maxWidth = innerW)) }
        }
        layout(maxW, maxH) {
            placeables.forEach {
                it.placeRelativeWithLayer(0, 0) {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0f)
                }
            }
        }
    }
}

/**
 * Handle sheet = pil tarik (turun = tutup). Geser handle ke kiri/kanan = ganti halaman; geser isi halaman juga
 * mengganti halaman (pager); titik halaman ada di kaki sheet ([PageDots]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PagerHandle(state: PagerState, count: Int) {
    val scope = rememberCoroutineScope()
    val thresholdPx = with(LocalDensity.current) { SWIPE_THRESHOLD.toPx() }
    var drag by remember { mutableFloatStateOf(0f) }
    Column(
        Modifier
            .fillMaxWidth()
            .pointerInput(count) {
                detectHorizontalDragGestures(
                    onDragStart = { drag = 0f },
                    onHorizontalDrag = { _, dx -> drag += dx },
                    onDragEnd = {
                        val target = swipeTarget(state.currentPage, count, drag, thresholdPx)
                        if (target != state.currentPage) scope.launch { state.animateScrollToPage(target) }
                    }
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BottomSheetDefaults.DragHandle()
    }
}

/** Titik halaman di kaki sheet: titik aktif memanjang jadi pil; ketuk titik = pindah halaman. */
@Composable
private fun PageDots(state: PagerState, count: Int) {
    val scope = rememberCoroutineScope()
    Row(
        Modifier.fillMaxWidth().padding(bottom = LagSpacing.xs),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { index ->
            PageDot(index, count, state) {
                scope.launch { state.animateScrollToPage(index) }
            }
        }
    }
}

/**
 * Satu titik halaman. Batch 1.4.46 (anti-jank): status aktif dibaca lewat `derivedStateOf` (hanya dua titik yang
 * berekomposisi saat halaman berganti, bukan seluruh baris) dan lebar animasi dibaca di fase tata letak (`layout`),
 * bukan di komposisi -> tak ada rekomposisi per frame selama titik memanjang/memendek.
 */
@Composable
private fun PageDot(index: Int, count: Int, state: PagerState, onSelect: () -> Unit) {
    val active by remember(state, index) { derivedStateOf { state.currentPage == index } }
    val color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val dotWidth = animateDpAsState(if (active) DOT_WIDTH_ACTIVE else DOT_SIZE, label = "pageDot")
    Box(
        Modifier
            .layout { measurable, constraints ->
                val w = constraints.constrainWidth((DOT_TOUCH + (dotWidth.value - DOT_SIZE)).roundToPx())
                val h = constraints.constrainHeight(DOT_TOUCH.roundToPx())
                val placeable = measurable.measure(Constraints.fixed(w, h))
                layout(w, h) { placeable.placeRelative(0, 0) }
            }
            .semantics { contentDescription = "Halaman ${index + 1} dari $count" }
            .clickable(role = Role.Tab, onClick = onSelect),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .layout { measurable, _ ->
                    val w = dotWidth.value.roundToPx()
                    val h = DOT_SIZE.roundToPx()
                    val placeable = measurable.measure(Constraints.fixed(w, h))
                    layout(w, h) { placeable.placeRelative(0, 0) }
                }
                .background(color, CircleShape)
        )
    }
}

/** Penanda "n / N" berbentuk pil tonal di kanan judul; halaman dibaca DI SINI (rekomposisi hanya pil ini). */
@Composable
private fun PageCounter(state: PagerState, count: Int) {
    Text(
        "${state.currentPage + 1} / $count",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
            .padding(horizontal = LagSpacing.md, vertical = LagSpacing.xs)
    )
}

// Batch 1.4.66: pengganti `rememberModalBottomSheetState(skipPartiallyExpanded = true)` (ReplaceWith resmi Material3).
@OptIn(ExperimentalMaterial3Api::class)
private val SHEET_ENABLED_VALUES = setOf(SheetValue.Hidden, SheetValue.Expanded)

/**
 * Sheet bawah untuk SATU kelompok menu, dibagi per halaman ([pages]). Tinggi TETAP ([SHEET_HEIGHT_FRACTION]) jadi tak
 * melompat. Susunan: handle, judul + penanda halaman, garis tipis, isi halaman ([FitPage], tanpa menggulir), titik
 * halaman. Pindah halaman: geser isi, geser handle, atau ketuk titik. [onDismiss] = geser turun / ketuk luar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MenuSheet(title: String, onDismiss: () -> Unit, pages: List<MenuPage>) {
    val pager = rememberPagerState(pageCount = { pages.size })
    val sheetHeight = windowHeightDp().dp * SHEET_HEIGHT_FRACTION
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = SHEET_ENABLED_VALUES),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { PagerHandle(pager, pages.size) }
    ) {
        Column(Modifier.fillMaxWidth().height(sheetHeight)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = LagSpacing.lg).padding(bottom = LagSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LagSpacing.md)
            ) {
                FitText(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (pages.size > 1) PageCounter(pager, pages.size)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LagSpacing.lg)
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            // Batch 1.4.100: `overscrollEffect = null` = tanpa efek tarik-regang (stretch) di halaman pertama/terakhir.
            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                overscrollEffect = null
            ) { index ->
                FitPage(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = LagSpacing.lg)
                        .padding(top = LagSpacing.md, bottom = LagSpacing.sm)
                ) { pages[index]() }
            }
            if (pages.size > 1) PageDots(pager, pages.size)
        }
    }
}

/** Sheet satu halaman (isi pendek yang selalu muat). Tinggi tetap & handle sama dengan versi berhalaman. */
@Composable
internal fun MenuSheet(title: String, onDismiss: () -> Unit, content: MenuPage) {
    MenuSheet(title, onDismiss, listOf(content))
}
