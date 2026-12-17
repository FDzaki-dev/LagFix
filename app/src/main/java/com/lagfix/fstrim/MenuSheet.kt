package com.lagfix.fstrim

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified

private const val FIT_STEP = 0.92f

/** Batas bawah skala [FitText]; di bawah ini teks tetap utuh (tanpa elipsis/klip) dan skala dasar tema yang menjaga. */
internal const val FIT_TEXT_MIN = 0.6f

/** Skala berikutnya sesudah teks masih melebar: 8% lebih kecil, tak lebih kecil dari [FIT_TEXT_MIN]. Murni. */
internal fun nextFitScale(current: Float): Float = (current * FIT_STEP).coerceAtLeast(FIT_TEXT_MIN)

/**
 * Batch 1.4.27 (perintah user: app bebas elipsis/klip/terbungkus, dinamis mengikuti dpi): teks SATU baris yang mengecil
 * sendiri sampai muat lebar yang tersedia, tanpa `Ellipsis`/`Clip` dan tanpa membungkus. Berlaku di lebar/dpi/skala
 * font APA PUN karena mengukur hasil tata letak nyata (`didOverflowWidth`), bukan menebak. Hanya mengecil; kunci
 * `text`/`fontSize`/lebar layar mengatur ulang skala (mis. rotasi).
 */
@Composable
internal fun FitText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null
) {
    val widthDp = LocalConfiguration.current.screenWidthDp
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

/**
 * Sheet bawah untuk SATU kelompok menu: [title] + [content]. Isi yang lebih tinggi dari layar bergulir DI DALAM sheet,
 * bukan memanjangkan halaman. [onDismiss] = geser turun / ketuk di luar / tombol kembali.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MenuSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = LagSpacing.lg, end = LagSpacing.lg, bottom = LagSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(LagSpacing.sm)
        ) {
            FitText(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}
