package com.lagfix.fstrim

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.widget.RemoteViews
import androidx.annotation.ColorRes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val WIDGET_TAG = "LagFixWidget"

/**
 * Widget home screen (fitur baru, prioritas user atas widget+QS tile). Status ditampilkan sbg
 * ringkasan ramah (v23: "Bersih ✓ · dd/MM HH:mm" dst — BUKAN lagi baris `Prefs.log` mentah "dd/MM
 * HH:mm OK/FAIL <ms>ms exit=0 <output shell>", yg dilaporkan user "kelihatan teknis banget").
 * Detail teknis (durasi ms, exit code, output shell mentah) TETAP ada, hanya di Riwayat dalam app
 * (MainActivity, tidak diubah) — widget cuma utk sekilas lihat, bukan debugging. + tombol
 * "Jalankan Sekarang". Tombol memicu `Scheduler.runOnce()` (TrimWorker via WorkManager) — jalur
 * yang sama persis dengan run manual di MainViewModel & jadwal otomatis, 0 logic Shizuku baru
 * ditulis. Widget tidak bisa menunggu hasil fstrim secara sinkron (broadcast onReceive tidak boleh
 * blocking lama), jadi setelah tombol ditekan status ditampilkan "Sedang memproses…" dulu; hasil
 * riil didorong balik segera stlh selesai lewat `Scheduler.notifyChanged()` (lihat TrimWorker.kt).
 */
open class LagFixWidgetProvider : AppWidgetProvider() {

    /** v190: true = widget ramping sebaris ([LagFixSlimWidgetProvider]); false = kartu widget biasa. */
    protected open val slim: Boolean get() = false

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, manager, it, running = false, slim = slim) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        // v127: penanda pemicu lahir proses; dibaca `ProcessCatcher` (bagian `ownLogcat`). 1 baris per broadcast.
        val procAgeMs = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()
        Log.i(WIDGET_TAG, widgetLifecycleLine(intent.action, Process.myPid(), procAgeMs))
        super.onReceive(context, intent)
        if (intent.action == ACTION_RUN_NOW) {
            // Batch 1.4.76 (audit statis #1): hanya tombol widget milik app ini (PendingIntent membawa nonce acak
            // tersimpan) yang menjalankan; intent eksplisit dari app lain tanpa nonce sah DIABAIKAN, dan widget
            // digambar ulang (tombol ikut nonce terkini) supaya ketukan berikutnya pasti jalan.
            val trusted = isRunNowAuthorized(intent.getStringExtra(EXTRA_NONCE), Prefs(context).widgetNonce)
            if (trusted) {
                Scheduler.runOnce(context)
            } else {
                Log.w(WIDGET_TAG, "RUN_NOW tanpa nonce sah diabaikan; widget disegarkan")
            }
            // v190: tombol kedua widget memakai penerima ini; keduanya ditampilkan "Sedang memproses…" bersama.
            val manager = AppWidgetManager.getInstance(context)
            WIDGET_PROVIDERS.forEach { (provider, isSlim) ->
                manager.getAppWidgetIds(ComponentName(context, provider))
                    .forEach { updateWidget(context, manager, it, running = trusted, slim = isSlim) }
            }
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int, running: Boolean, slim: Boolean) {
        val prefs = Prefs(context)
        val parsed = prefs.log.firstOrNull()?.let(::parseLogLine)
        val tone = widgetTone(running, prefs.lastRunMs, prefs.lastOk, parsed?.skipped == true)
        val status = if (running) {
            context.getString(R.string.widget_status_running)
        } else {
            friendlyStatus(context, prefs, parsed, slim)
        }
        val layout = if (slim) R.layout.widget_lagfix_slim else R.layout.widget_lagfix
        val buttonText = if (slim) R.string.widget_button_run_slim else R.string.widget_button_run
        val views = RemoteViews(context.packageName, layout).apply {
            if (!slim) {
                setTextViewText(R.id.widget_title, context.getString(R.string.app_name))
                setTextViewText(R.id.widget_schedule, scheduleLine(context, prefs))
            }
            setTextViewText(R.id.widget_status, status)
            // Batch 1.4.93: warna teks + LED mengikuti status (arti tetap ada di teks; LED hanya penguat).
            setTextColor(R.id.widget_status, context.getColor(tone.textColor))
            setInt(R.id.widget_led, "setColorFilter", context.getColor(tone.ledColor))
            setTextViewText(R.id.widget_button, context.getString(buttonText))
            setOnClickPendingIntent(R.id.widget_button, runNowPendingIntent(context))
            setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context))
        }
        manager.updateAppWidget(id, views)
    }

    // Batch 1.4.93: baris jadwal widget kartu mengikuti keadaan app SAAT INI. Dulu selalu "Tiap N menit" walau
    // toggle "Jadwal otomatis" MATI (info tak sinkron dgn app). Sumber tetap Prefs (enabled, intervalMinutes).
    private fun scheduleLine(context: Context, prefs: Prefs): String =
        if (prefs.enabled) {
            context.getString(R.string.widget_interval_line, formatInterval(prefs.intervalMinutes))
        } else {
            context.getString(R.string.widget_schedule_off)
        }

    // v23: sumber data TETAP Prefs.lastRunMs/lastOk/log yg sudah ada (0 perubahan skema
    // penyimpanan) — cuma cara TAMPILKANNYA di widget yg dibikin ramah. Deteksi "dilewati" pakai
    // teknik yg SAMA persis dgn yg sudah dipakai MainActivity.kt baris ~276 (cek prefix log),
    // konsisten dgn konvensi existing, bukan bikin cara baru.
    // v45: baris status menyisipkan `(Otomatis)`/`(Manual)` dari `ParsedLog.trigger` (dibuat `internal`) HANYA kalau
    // baris log itu punya token trigger (baris lama pra-v38 -> tanpa embel-embel).
    // Batch 1.4.93: baris interval (v45) pindah ke `scheduleLine` (TextView sendiri) -> status = SATU baris teks di
    // kartu maupun ramping. [slim]: tanpa `(Otomatis)/(Manual)` (v190).
    private fun friendlyStatus(context: Context, prefs: Prefs, parsed: ParsedLog?, slim: Boolean): String {
        if (prefs.lastRunMs == 0L) return context.getString(R.string.widget_status_never)
        // v77: 12 jam (AM/PM); hari/bulan/jam tanpa nol di depan agar baris status tak makin lebar
        val stamp = SimpleDateFormat("d/M h:mm a", Locale.US).format(Date(prefs.lastRunMs))
        val trigger = if (slim) null else parsed?.trigger?.takeIf { it.isNotEmpty() }
        return when {
            parsed?.skipped == true -> context.getString(R.string.widget_status_not_ready, stamp)
            prefs.lastOk -> if (trigger != null) {
                context.getString(R.string.widget_status_ok_trigger, stamp, trigger)
            } else {
                context.getString(R.string.widget_status_ok, stamp)
            }
            else -> if (trigger != null) {
                context.getString(R.string.widget_status_fail_trigger, stamp, trigger)
            } else {
                context.getString(R.string.widget_status_fail, stamp)
            }
        }
    }

    private fun runNowPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, LagFixWidgetProvider::class.java)
            .setAction(ACTION_RUN_NOW)
            .putExtra(EXTRA_NONCE, Prefs(context).widgetNonce)
        return PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_RUN_NOW = "com.lagfix.fstrim.action.WIDGET_RUN_NOW"

        /** Batch 1.4.76: kunci extra nonce pada PendingIntent tombol widget (lihat [isRunNowAuthorized]). */
        const val EXTRA_NONCE = "com.lagfix.fstrim.extra.WIDGET_NONCE"

        /**
         * v190: dorong refresh ke SEMUA widget terpasang (biasa + ramping) — dipanggil `Scheduler.notifyChanged`.
         * Penyedia tanpa instance terpasang dilewati (perilaku widget biasa tak berubah dari v20).
         */
        internal fun pushUpdate(app: Context) {
            val manager = AppWidgetManager.getInstance(app)
            WIDGET_PROVIDERS.forEach { (provider, _) ->
                val ids = manager.getAppWidgetIds(ComponentName(app, provider))
                if (ids.isNotEmpty()) {
                    app.sendBroadcast(
                        Intent(app, provider)
                            .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    )
                }
            }
        }
    }
}

/**
 * v190 (permintaan user: "buat widget versi ramping sebaris"): widget kedua, SATU baris — ikon, status terakhir
 * (`Bersih ✓ · d/M h:mm a`), tombol "Jalankan". Status & sumber data = widget biasa (`Prefs`), hanya tampilannya
 * yang diringkas. Tombol memicu [LagFixWidgetProvider.ACTION_RUN_NOW] pada penerima widget biasa (jalur sama).
 */
class LagFixSlimWidgetProvider : LagFixWidgetProvider() {
    override val slim: Boolean get() = true
}

/** Batch 1.4.76: sah hanya bila extra nonce ada dan sama persis dengan nonce tersimpan (null = tolak). */
internal fun isRunNowAuthorized(extra: String?, expected: String): Boolean = extra != null && extra == expected

/** Batch 1.4.93: nada status widget (warna teks status + LED), token PhosphorPalette lewat `colors.xml`. */
private enum class WidgetTone(@ColorRes val textColor: Int, @ColorRes val ledColor: Int) {
    IDLE(R.color.widget_crt_ink_secondary_text, R.color.widget_crt_ink_secondary),
    RUNNING(R.color.widget_crt_ink_primary, R.color.widget_crt_ink_bright),
    OK(R.color.widget_crt_ink_bright, R.color.widget_crt_ink_primary),
    WARN(R.color.widget_crt_amber, R.color.widget_crt_amber)
}

/** Berjalan -> RUNNING; belum pernah jalan -> IDLE; dilewati/gagal -> WARN; sukses -> OK. Murni. */
private fun widgetTone(running: Boolean, lastRunMs: Long, lastOk: Boolean, skipped: Boolean): WidgetTone = when {
    running -> WidgetTone.RUNNING
    lastRunMs == 0L -> WidgetTone.IDLE
    skipped || !lastOk -> WidgetTone.WARN
    else -> WidgetTone.OK
}

// Penyedia widget terpasang + penanda ramping (pasangan kelas -> slim).
private val WIDGET_PROVIDERS: List<Pair<Class<out LagFixWidgetProvider>, Boolean>> = listOf(
    LagFixWidgetProvider::class.java to false,
    LagFixSlimWidgetProvider::class.java to true
)
