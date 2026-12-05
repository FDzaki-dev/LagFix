package com.lagfix.fstrim

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/*
 * Batch 1.1.0 (perintah user: adaptasi maksimal `Depth.kt` Vidsize "BAKE"). Data perangkat (frame metrics): tema NEO
 * GPU 12,7 ms/frame vs Kaca 8,6 ms; sebabnya relief NEO (14-26 goresan bayangan + gradien + bevel per pelat) dijalankan
 * ULANG oleh GPU tiap frame. Kini pelat statis dirender SEKALI ke bitmap di utas latar (CPU), lalu tiap frame cukup
 * 1 `drawImage` (quad bertekstur). Kode yang dibake = kode gambar langsung yang sama (`drawNeoSurface`), jadi tampilan
 * identik; sebelum bake siap, saat peralihan tekan belum dibake, atau untuk pelat raksasa, gambar langsung dipakai.
 */

/** Batas ukuran satu bitmap bake (byte); lebih besar -> gambar langsung. */
private const val NEO_BAKE_MAX_BYTES = 6_000_000L

/** Anggaran total slot bake di peta (byte); yang tertua dilepas dari peta (bitmap tetap hidup di pemiliknya). */
private const val NEO_BAKE_BUDGET_BYTES = 32L * 1024L * 1024L

/** Jumlah utas bake: layar Beranda/Pengaturan meminta belasan slot berbeda sekaligus. */
private const val NEO_BAKE_THREADS = 2

/** Ambang pemilihan bingkai: d <= REST -> timbul penuh, d >= WELL -> cekung penuh, di antaranya -> lebur dua bitmap. */
private const val NEO_REST_EDGE = 0.01f
private const val NEO_WELL_EDGE = 0.99f

/** Ruang tambahan (px) di tepi bitmap agar anti-alias pita terluar tak terpotong. */
private const val NEO_BAKE_PAD_PX = 2

private const val BYTES_PER_PIXEL = 4L
private const val SLOT_CAPACITY = 64
private const val SLOT_LOAD_FACTOR = 0.75f

/** Jangkauan bayangan satu lapis (dp) ke LUAR tepi elemen: pita terluar (blur + spread) + geseran terjauh (dx/dy). */
internal fun neoShadowReachDp(spec: ShadowSpec): Float =
    maxOf(0f, spec.blur.value + spec.spread.value) + maxOf(abs(spec.dx.value), abs(spec.dy.value))

/** Margin bitmap bake (px) untuk satu tingkat: jangkauan terluas ambient/kontak pada kepadatan layar [density]. */
internal fun neoBakeMarginPx(level: NeoLevel, density: Float): Int =
    ceil(maxOf(neoShadowReachDp(level.ambient), neoShadowReachDp(level.contact)) * density).toInt() + NEO_BAKE_PAD_PX

/*
 * Batch 1.4.6 (laporan user setelah 1.4.5: \"not enough\"): punggungan ornamen kartu dibuat benar-benar TIMBUL, bukan
 * garis datar berbingkai. Pratinjau PIL (Ember + Abyss) menunjukkan 1.4.5 = goresan pensil karena halo gelap simetris.
 * Sinyal timbul yang dipakai kini, dari bawah ke atas, semuanya dibake di bitmap sprite yang sama (nol draw call baru):
 * (1) halo gelap lebar tipis (lembah di sekeliling), (2) bayangan jatuh tegas ke kanan-bawah (cahaya kiri-atas, sama
 * dgn bevel pelat), (3) bayangan lembah rapat tepat di bawah badan, (4) tepi terang tipis di sisi kiri-atas, (5) badan
 * punggungan = `top` tema sedikit diangkat. Angkatan terang DIBATASI: kontras teks redup di atas tepi terang >= 4,5
 * di enam tema (dijaga `EngravingTest`), sebab teks bisa berada tepat di atas punggungan. Lebar punggungan x1,35.
 */

/** Halo gelap di sekeliling punggungan: alpha tinta bayangan, dan lebar tambahan (dp). */
private const val RIDGE_HALO_ALPHA = 0.22f
private const val RIDGE_HALO_EXTRA_DP = 3.0f

/** Pengali lebar badan punggungan (tema menentukan lebar dasar). */
private const val RIDGE_WIDTH_BOOST = 1.35f

/** Bayangan jatuh punggungan: geseran (dp) ke kanan-bawah, lebar tambahan (dp), dan penguat alpha (maks 1). */
private const val RIDGE_SHIFT_X_DP = 2.0f
private const val RIDGE_SHIFT_Y_DP = 2.4f
private const val RIDGE_DROP_EXTRA_DP = 1.4f
private const val RIDGE_DROP_GAIN = 1.2f

/** Bayangan lembah rapat tepat di bawah badan: geseran (dp), lebar tambahan (dp), dan porsi alpha bayangan tema. */
private const val RIDGE_VALLEY_SHIFT_X_DP = 0.9f
private const val RIDGE_VALLEY_SHIFT_Y_DP = 1.1f
private const val RIDGE_VALLEY_EXTRA_DP = 1.0f
private const val RIDGE_VALLEY_SHARE = 0.8f

/** Tepi terang sisi kiri-atas: geseran (dp, negatif = ke kiri/atas). */
private const val RIDGE_RIM_SHIFT_X_DP = -0.6f
private const val RIDGE_RIM_SHIFT_Y_DP = -0.7f

/** Angkatan terang (porsi menuju putih) badan dan tepi; batas AA teks redup dijaga `EngravingTest` (enam tema). */
internal const val RIDGE_BODY_LIFT = 0.04f
internal const val RIDGE_RIM_LIFT = 0.07f

/** Satu punggungan ornamen: lintasan [path] (px sprite) selebar [width] px. */
internal class Ridge(val path: Path, val width: Float)

/** Punggungan lurus dari [from] ke [to] (px sprite) selebar [width] px. */
internal fun ridgeLine(from: Offset, to: Offset, width: Float): Ridge {
    val path = Path()
    path.moveTo(from.x, from.y)
    path.lineTo(to.x, to.y)
    return Ridge(path, width)
}

/** Warna badan punggungan: [top] (isi `PlateTop` tema) diangkat [RIDGE_BODY_LIFT] menuju putih. Murni (diuji unit). */
internal fun ridgeBodyColor(top: Color): Color = lerp(top, Color.White, RIDGE_BODY_LIFT)

/** Warna tepi terang kiri-atas: [top] diangkat [RIDGE_RIM_LIFT] menuju putih. Murni (diuji unit). */
internal fun ridgeRimColor(top: Color): Color = lerp(top, Color.White, RIDGE_RIM_LIFT)

/** Menggoreskan semua [ridges] dgn [color]: lebar x[RIDGE_WIDTH_BOOST] + [extra] px, digeser ([dx], [dy]) px. */
private fun DrawScope.strokeRidges(ridges: List<Ridge>, color: Color, extra: Float, dx: Float, dy: Float) {
    translate(left = dx, top = dy) {
        for (r in ridges) {
            val width = r.width * RIDGE_WIDTH_BOOST + extra
            drawPath(r.path, color, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/**
 * Menggambar [ridges] sebagai relief timbul dalam lintasan terpisah (semua halo, lalu semua bayangan, lalu semua tepi
 * dan badan) supaya punggungan berdekatan tak saling tertimpa. [shadow] = tinta bayangan tema, [shadowAlpha] = kekuatan
 * bayangan (alpha bayangan jatuh = x[RIDGE_DROP_GAIN]), [top] = warna dasar punggungan (isi `PlateTop` tema; Glass =
 * warna etsa), [u] = kepadatan layar.
 */
internal fun DrawScope.drawRidges(ridges: List<Ridge>, shadow: Color, shadowAlpha: Float, top: Color, u: Float) {
    val dropAlpha = (shadowAlpha * RIDGE_DROP_GAIN).coerceAtMost(1f)
    strokeRidges(ridges, shadow.copy(alpha = RIDGE_HALO_ALPHA), RIDGE_HALO_EXTRA_DP * u, 0f, 0f)
    strokeRidges(
        ridges, shadow.copy(alpha = dropAlpha), RIDGE_DROP_EXTRA_DP * u, RIDGE_SHIFT_X_DP * u, RIDGE_SHIFT_Y_DP * u
    )
    strokeRidges(
        ridges, shadow.copy(alpha = shadowAlpha * RIDGE_VALLEY_SHARE), RIDGE_VALLEY_EXTRA_DP * u,
        RIDGE_VALLEY_SHIFT_X_DP * u, RIDGE_VALLEY_SHIFT_Y_DP * u
    )
    strokeRidges(ridges, ridgeRimColor(top), 0f, RIDGE_RIM_SHIFT_X_DP * u, RIDGE_RIM_SHIFT_Y_DP * u)
    strokeRidges(ridges, ridgeBodyColor(top), 0f, 0f, 0f)
}

/** Bingkai yang digambar tiap frame: langsung (GPU), satu bitmap, atau lebur timbul+cekung. */
internal enum class NeoFrame { DIRECT, REST, WELL, BLEND }

/** Murni (diuji unit): memilih bingkai dari kedalaman [d] (0 timbul .. 1 cekung) dan kesiapan bitmap. */
internal fun neoFrameFor(bakeable: Boolean, d: Float, restReady: Boolean, wellReady: Boolean): NeoFrame = when {
    !bakeable -> NeoFrame.DIRECT
    d <= NEO_REST_EDGE && restReady -> NeoFrame.REST
    d >= NEO_WELL_EDGE && wellReady -> NeoFrame.WELL
    d > NEO_REST_EDGE && d < NEO_WELL_EDGE && restReady && wellReady -> NeoFrame.BLEND
    else -> NeoFrame.DIRECT
}

/** Wadah hasil bake; `image` adalah state Compose sehingga gambar elemen otomatis beralih begitu bitmap siap. */
internal class NeoBakeSlot(val bytes: Long) {
    var image: ImageBitmap? by mutableStateOf(null)
}

/**
 * Pembukuan slot bake: peta urutan-akses (LRU) + anggaran byte. Murni (tanpa Compose/utas), diuji unit. Hanya dipanggil
 * dari utas utama (tak berkunci). Batch 1.2.0 (laporan CI run 49, SpotBugs `ST_WRITE_TO_STATIC_FROM_INSTANCE_METHOD`
 * NeoBake.kt:98): keadaan dulu `private var` di `object NeoBakery` (= field static); kini field INSTANCE kelas ini.
 */
internal class NeoBakeLedger<T : Any>(private val budgetBytes: Long) {
    private class Entry<T : Any>(val value: T, val bytes: Long)

    private val map = LinkedHashMap<String, Entry<T>>(SLOT_CAPACITY, SLOT_LOAD_FACTOR, true)

    /** Total byte slot yang masih terdaftar di peta. */
    var usedBytes = 0L
        private set

    /** Jumlah slot yang masih terdaftar di peta. */
    val size: Int get() = map.size

    /** Nilai untuk [key] (dan menandainya baru dipakai), atau null bila belum/sudah dilepas. */
    fun find(key: String): T? = map[key]?.value

    /**
     * Mendaftarkan [value] untuk [key]. Slot tertua dilepas dari peta sampai muat anggaran; hanya dilepas dari peta,
     * pemilik yang masih hidup tetap memegang bitmap-nya.
     */
    fun add(key: String, bytes: Long, value: T) {
        map.remove(key)?.let { usedBytes -= it.bytes }
        val oldest = map.entries.iterator()
        while (usedBytes + bytes > budgetBytes && oldest.hasNext()) {
            usedBytes -= oldest.next().value.bytes
            oldest.remove()
        }
        map[key] = Entry(value, bytes)
        usedBytes += bytes
    }
}

internal object NeoBakery {
    private val ledger = NeoBakeLedger<NeoBakeSlot>(NEO_BAKE_BUDGET_BYTES)
    private val scope = CoroutineScope(
        SupervisorJob() + Executors.newFixedThreadPool(NEO_BAKE_THREADS) { runnable ->
            Thread(runnable, "neo-bake").apply {
                priority = Thread.NORM_PRIORITY - 1
                isDaemon = true
            }
        }.asCoroutineDispatcher()
    )

    /**
     * Hanya dari utas utama (peta tak berkunci). [key]: elemen berukuran/tingkat/warna sama BERBAGI satu bitmap (mis.
     * semua knob switch). `render` jalan di utas latar; gagal/OOM -> `image` tetap null (gambar langsung).
     */
    fun request(key: String, bytes: Long, render: () -> ImageBitmap): NeoBakeSlot {
        ledger.find(key)?.let { return it }
        val slot = NeoBakeSlot(bytes)
        ledger.add(key, bytes, slot)
        scope.launch { slot.image = runCatching(render).getOrNull() }
        return slot
    }
}

/** Menggambar [block] (lokal 0..w, 0..h) ke bitmap (w + 2*margin) x (h + 2*margin); `size` di dalam = ukuran elemen. */
internal fun bakeNeoBitmap(
    width: Int,
    height: Int,
    margin: Int,
    density: Density,
    block: DrawScope.() -> Unit
): ImageBitmap {
    val image = ImageBitmap(width + 2 * margin, height + 2 * margin)
    val bounds = Size(image.width.toFloat(), image.height.toFloat())
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), bounds) {
        inset(margin.toFloat()) { block() }
    }
    return image
}

/**
 * Penggambar permukaan NEO per ukuran (dibangun di `drawWithCache`): memilih bitmap bake timbul/cekung atau gambar
 * langsung ([drawNeoSurface]) tiap frame. Slot diminta LAZY: pelat timbul statis membake 1 bitmap, sumur 1 bitmap,
 * pelat yang bisa ditekan 2 (peralihan = lebur dua bitmap, murah).
 */
internal class NeoSurfaceBaker(
    density: Density,
    size: Size,
    radius: Dp,
    private val level: NeoLevel,
    private val raised: NeoFill,
    private val sunk: NeoFill
) {
    private val w = size.width
    private val h = size.height
    private val r = with(density) { radius.toPx() }
    private val wi = w.roundToInt()
    private val hi = h.roundToInt()
    private val margin = neoBakeMarginPx(level, density.density)
    private val bytes = (wi + 2L * margin) * (hi + 2L * margin) * BYTES_PER_PIXEL
    private val bakeable = wi > 0 && hi > 0 && bytes <= NEO_BAKE_MAX_BYTES
    private val snapshot = Density(density.density, density.fontScale)
    private val keyBase = "$wi:$hi:${r.roundToInt()}:${level.ordinal}:${snapshot.density}:" +
        listOf(raised.top, raised.bottom, sunk.top, sunk.bottom, raised.ink.shadow, raised.ink.inset, raised.ink.light)
            .joinToString(",") { it.value.toString() }
    private val restSlot by lazy(LazyThreadSafetyMode.NONE) { slotFor(well = false) }
    private val wellSlot by lazy(LazyThreadSafetyMode.NONE) { slotFor(well = true) }

    private fun slotFor(well: Boolean): NeoBakeSlot {
        return NeoBakery.request((if (well) "W:" else "R:") + keyBase, bytes) {
            bakeNeoBitmap(wi, hi, margin, snapshot) { drawNeoSurface(r, level, raised, sunk, if (well) 1f else 0f) }
        }
    }

    /** Dipanggil di fase gambar. [depth] 0 = timbul .. 1 = cekung (dibaca dari State animasi). */
    fun draw(scope: DrawScope, depth: Float) {
        val d = depth.coerceIn(0f, 1f)
        val restImage = if (bakeable && d < NEO_WELL_EDGE) restSlot.image else null
        val wellImage = if (bakeable && d > NEO_REST_EDGE) wellSlot.image else null
        val at = Offset(-margin.toFloat(), -margin.toFloat())
        when (neoFrameFor(bakeable, d, restImage != null, wellImage != null)) {
            NeoFrame.REST -> scope.drawImage(checkNotNull(restImage), at)
            NeoFrame.WELL -> scope.drawImage(checkNotNull(wellImage), at)
            NeoFrame.BLEND -> {
                scope.drawImage(checkNotNull(restImage), at, alpha = 1f - d)
                scope.drawImage(checkNotNull(wellImage), at, alpha = d)
            }
            NeoFrame.DIRECT -> scope.drawNeoSurface(r, level, raised, sunk, d)
        }
    }
}
