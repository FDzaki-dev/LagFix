package com.lagfix.fstrim

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import kotlinx.coroutines.launch

/** Satu halaman isi sheet; dipecah per halaman supaya isi yang penuh digeser menyamping, bukan menjalar ke bawah. */
internal typealias MenuPage = @Composable ColumnScope.() -> Unit

private const val FIT_STEP = 0.92f

/** Batas bawah skala [FitText]; di bawah ini teks tetap utuh (tanpa elipsis/klip) dan skala dasar tema yang menjaga. */
internal const val FIT_TEXT_MIN = 0.6f

/** Skala berikutnya sesudah teks masih melebar: 8% lebih kecil, tak lebih kecil dari [FIT_TEXT_MIN]. Murni. */
internal fun nextFitScale(current: Float): Float = (current * FIT_STEP).coerceAtLeast(FIT_TEXT_MIN)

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
        onTextLayout = { if (it.didOverflowWidth && scale > FIT_TEXT_MIN) scale = nextFitScale(scale) }
    )
}

private val MENU_ROW_MIN_HEIGHT = 56.dp // >= 48 dp target sentuh; judul + ringkasan satu baris
private val MENU_CHEVRON_BOX = 24.dp
private val MENU_CHEVRON_HALF_HEIGHT = 7.dp
private val MENU_CHEVRON_RUN = 4.dp
private val MENU_CHEVRON_STROKE = 2.5.dp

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

// Panah kanan digambar sendiri (pola `SectionChevron`): dekoratif, maknanya ada di peran tombol baris.
@Composable
private fun MenuChevron(color: Color) {
    Box(
        Modifier
            .size(MENU_CHEVRON_BOX)
            .clearAndSetSemantics { }
            .drawBehind {
                val half = MENU_CHEVRON_HALF_HEIGHT.toPx()
                val run = MENU_CHEVRON_RUN.toPx()
                val stroke = MENU_CHEVRON_STROKE.toPx()
                val cx = size.width / 2f
                val cy = size.height / 2f
                val tip = Offset(cx + run, cy)
                drawLine(color, Offset(cx - run, cy - half), tip, strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(color, Offset(cx - run, cy + half), tip, strokeWidth = stroke, cap = StrokeCap.Round)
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
private val DOT_SIZE_ACTIVE = 10.dp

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

/**
 * Handle sheet = pil tarik (turun = tutup) + titik halaman. Geser handle ke kiri/kanan atau ketuk titik = ganti
 * halaman; geser isi halaman juga mengganti halaman (pager).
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
        if (count > 1) {
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                repeat(count) { index ->
                    PageDot(index, count, index == state.currentPage) {
                        scope.launch { state.animateScrollToPage(index) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PageDot(index: Int, count: Int, active: Boolean, onSelect: () -> Unit) {
    val color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Box(
        Modifier
            .size(DOT_TOUCH)
            .semantics { contentDescription = "Halaman ${index + 1} dari $count" }
            .clickable(role = Role.Tab, onClick = onSelect),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(if (active) DOT_SIZE_ACTIVE else DOT_SIZE).background(color, CircleShape))
    }
}

/**
 * Sheet bawah untuk SATU kelompok menu, dibagi per halaman ([pages]). Tinggi TETAP ([SHEET_HEIGHT_FRACTION]) jadi tak
 * melompat. Pindah halaman: geser isi, geser handle, atau ketuk titik. Halaman yang terlalu tinggi (font sangat besar)
 * bergulir di dalam halamannya sebagai pengaman, bukan memanjangkan sheet. [onDismiss] = geser turun / ketuk luar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MenuSheet(title: String, onDismiss: () -> Unit, pages: List<MenuPage>) {
    val pager = rememberPagerState(pageCount = { pages.size })
    val sheetHeight = windowHeightDp().dp * SHEET_HEIGHT_FRACTION
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { PagerHandle(pager, pages.size) }
    ) {
        Column(Modifier.fillMaxWidth().height(sheetHeight)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = LagSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LagSpacing.md)
            ) {
                FitText(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (pages.size > 1) {
                    Text(
                        "${pager.currentPage + 1}/${pages.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { index ->
                val page = pages[index]
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = LagSpacing.lg)
                        .padding(top = LagSpacing.sm, bottom = LagSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(LagSpacing.sm)
                ) { page() }
            }
        }
    }
}

/** Sheet satu halaman (isi pendek yang selalu muat). Tinggi tetap & handle sama dengan versi berhalaman. */
@Composable
internal fun MenuSheet(title: String, onDismiss: () -> Unit, content: MenuPage) {
    MenuSheet(title, onDismiss, listOf(content))
}
