package com.lagfix.fstrim

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.WorkerParameters
import okhttp3.Protocol
import okio.Buffer
import rikka.shizuku.Shizuku
import java.lang.reflect.Constructor
import java.lang.reflect.Modifier

// Batch 1.4.91 (permintaan user: "ubin segmen instrumentasi engine app" di tab Izin + apakah ada yg cacat pasca R8):
// uji mandiri di perangkat atas semua jalur yang bergantung pada refleksi / nama kelas / resource, yaitu yang paling
// rawan rusak oleh R8 + shrinkResources (CI debug TIDAK memuat R8; bukti hanya bisa datang dari APK rilis di HP).
// Tanpa timer/loop, tanpa jaringan, tanpa Shizuku: sekali jalan, murah (<~50 ms), dipanggil dari thread latar.
// Nama kelas yang diuji SENGAJA dirakit saat runtime (bukan literal tetap): R8 mengenali `Class.forName("literal")` dan
// otomatis menyelamatkan kelasnya, sehingga uji palsu-lolos; WorkManager/ViewModel membaca nama dari data saat runtime.

/** Segmen uji; urutan = urutan tampil di ubin. */
internal enum class ProbeKey(val label: String) {
    BUILD("Mode R8"),
    TRACE("Jejak log"),
    SHIZUKU("Jembatan Shizuku"),
    WORKER("Mesin kerja"),
    FACTORY("Pabrik tampilan"),
    COMPONENTS("Komponen app"),
    WIDGET("Widget"),
    NETWORK("Jaringan")
}

/** Hasil satu segmen: [ok] = sehat; [detail] = keterangan satu baris (alasan bila gagal). */
internal data class ProbeResult(val key: ProbeKey, val ok: Boolean, val detail: String)

private const val MAX_DETAIL = 90
private const val COMPOSE_PKG = "androidx.compose.material3."
private const val SHRINK_CONTROL = "TextKt"
private const val PROBE_STEM = "EngineProbe"
private const val ECHO_TEXT = "lagfix"
private const val NET_HOST = "api.github.com"

// Kelas Compose Material3 yang TIDAK dipakai app (grep v1.4.91: nol rujukan) -> R8 shrink membuangnya (debug: ada).
private val SHRINK_WITNESSES = listOf("DatePickerKt", "TimePickerKt", "SliderKt", "NavigationRailKt")

/**
 * Jalankan semua segmen untuk [ctx]; tak pernah melempar (kegagalan jadi hasil `ok=false` dgn alasannya).
 * Panggil dari thread latar (refleksi + PackageManager).
 */
internal fun runEngineProbe(ctx: Context): List<ProbeResult> = ProbeKey.entries.map { key ->
    runCatching {
        when (key) {
            ProbeKey.BUILD -> detailBuild(ctx)
            ProbeKey.TRACE -> detailTrace(ctx)
            ProbeKey.SHIZUKU -> detailShizuku()
            ProbeKey.WORKER -> detailCtor(ctx, "TrimWorker") {
                it.getDeclaredConstructor(Context::class.java, WorkerParameters::class.java)
            }
            ProbeKey.FACTORY -> detailCtor(ctx, "MainViewModel") {
                it.getDeclaredConstructor(Application::class.java)
            }
            ProbeKey.COMPONENTS -> detailComponents(ctx)
            ProbeKey.WIDGET -> detailWidget(ctx)
            ProbeKey.NETWORK -> detailNetwork()
        }
    }.fold(
        onSuccess = { ProbeResult(key, true, it) },
        onFailure = {
            val text = if (it is IllegalStateException) {
                it.message.orEmpty()
            } else {
                "${it.javaClass.simpleName}: ${it.message.orEmpty()}"
            }
            ProbeResult(key, false, text.take(MAX_DETAIL))
        }
    )
}

// Debug = tanpa R8 (segmen lain menguji kode debug). Rilis = R8 HARUS terbukti aktif: kelas kontrol (dipakai app) ada,
// minimal satu kelas saksi (tak dipakai app) hilang. Semua saksi masih ada di rilis = R8/shrink tak jalan.
private fun detailBuild(ctx: Context): String {
    if ((ctx.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
        return "debug: tanpa R8, segmen lain BUKAN bukti rilis"
    }
    val loader = ctx.classLoader
    fun present(name: String) = runCatching { Class.forName(name, false, loader) }.isSuccess
    check(present(COMPOSE_PKG + SHRINK_CONTROL)) { "rilis: kelas kontrol hilang (R8 terlalu agresif)" }
    val gone = SHRINK_WITNESSES.count { !present("$COMPOSE_PKG$it") }
    check(gone > 0) { "rilis tetapi R8 shrink tak terdeteksi (semua kelas saksi masih ada)" }
    return "rilis: R8 shrink terbukti ($gone/${SHRINK_WITNESSES.size} kelas tak terpakai terbuang)"
}

// Log/diagnostik app memuat nama kelas + berkas:baris mentah (aturan `-dontobfuscate` + `-keepattributes`).
private fun detailTrace(ctx: Context): String {
    val frame = Throwable(PROBE_STEM).stackTrace.first { it.className.startsWith(ctx.packageName) }
    check(frame.className.contains(PROBE_STEM)) { "nama kelas berubah: ${frame.className}" }
    check(frame.fileName != null && frame.lineNumber > 0) { "jejak tanpa nama berkas/nomor baris" }
    return "${frame.fileName}:${frame.lineNumber}"
}

// Persis tanda tangan yang dipanggil FstrimExecutor.sh / SilentInstaller / LogcatSnapshot (private, lewat refleksi).
private fun detailShizuku(): String {
    val method = Shizuku::class.java.getDeclaredMethod(
        "newProcess",
        Array<String>::class.java,
        Array<String>::class.java,
        String::class.java
    )
    return "newProcess(...) ditemukan, balikan ${method.returnType.simpleName}"
}

// Nama dibentuk saat runtime seperti WorkManager/ViewModel (dari data, bukan literal); konstruktor wajib publik.
private fun detailCtor(ctx: Context, simpleName: String, find: (Class<*>) -> Constructor<*>): String {
    val type = Class.forName(ctx.packageName + "." + simpleName, false, ctx.classLoader)
    val ctor = find(type)
    check(Modifier.isPublic(ctor.modifiers)) { "$simpleName: konstruktor tidak publik" }
    return "$simpleName dibuat lewat refleksi: konstruktor ada"
}

private fun detailComponents(ctx: Context): String {
    val names = componentNames(ctx)
    check(names.isNotEmpty()) { "manifest tak memuat komponen" }
    val missing = names.filter { runCatching { Class.forName(it, false, ctx.classLoader) }.isFailure }
    check(missing.isEmpty()) { "hilang: " + missing.joinToString { it.substringAfterLast('.') } }
    return "${names.size} komponen manifest termuat"
}

@Suppress("DEPRECATION")
private fun componentNames(ctx: Context): List<String> {
    val flags = PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
        PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS
    val pm = ctx.packageManager
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(ctx.packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
    } else {
        pm.getPackageInfo(ctx.packageName, flags)
    }
    val all = info.activities.orEmpty().map { it.name } + info.services.orEmpty().map { it.name } +
        info.receivers.orEmpty().map { it.name } + info.providers.orEmpty().map { it.name }
    return all.distinct()
}

// shrinkResources: tata letak widget dirujuk dari XML provider (manifest), bukan dari kode -> harus tetap terbaca.
private fun detailWidget(ctx: Context): String {
    val providers = AppWidgetManager.getInstance(ctx).getInstalledProvidersForPackage(ctx.packageName, null)
    check(providers.isNotEmpty()) { "tak ada widget terdaftar" }
    providers.forEach { ctx.resources.getResourceName(it.initialLayout) }
    return "${providers.size} widget terdaftar, tata letak terbaca"
}

// OkHttp 5 + Okio memakai consumer rules sendiri; klien produksi dipakai apa adanya, tanpa kirim paket.
private fun detailNetwork(): String {
    val client = UpdateHttp.api
    check(Protocol.HTTP_1_1 in client.protocols) { "klien tanpa HTTP/1.1" }
    check(UpdateHttp.request("https://$NET_HOST/").url.host == NET_HOST) { "permintaan tak terbentuk" }
    check(Buffer().writeUtf8(ECHO_TEXT).readUtf8() == ECHO_TEXT) { "Okio tak membaca ulang tulisannya" }
    return "OkHttp + Okio siap (${client.protocols.size} protokol, tanpa kirim paket)"
}
