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
        val status = if (running) context.getString(R.string.widget_status_running) else friendlyStatus(context, slim)
        val layout = if (slim) R.layout.widget_lagfix_slim else R.layout.widget_lagfix
        val buttonText = if (slim) R.string.widget_button_run_slim else R.string.widget_button_run
        val views = RemoteViews(context.packageName, layout).apply {
            if (!slim) setTextViewText(R.id.widget_title, context.getString(R.string.app_name))
            setTextViewText(R.id.widget_status, status)
            setTextViewText(R.id.widget_button, context.getString(buttonText))
            setOnClickPendingIntent(R.id.widget_button, runNowPendingIntent(context))
            setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context))
        }
        manager.updateAppWidget(id, views)
    }

    // v23: sumber data TETAP Prefs.lastRunMs/lastOk/log yg sudah ada (0 perubahan skema
    // penyimpanan) — cuma cara TAMPILKANNYA di widget yg dibikin ramah. Deteksi "dilewati" pakai
    // teknik yg SAMA persis dgn yg sudah dipakai MainActivity.kt baris ~276 (cek prefix log),
    // konsisten dgn konvensi existing, bukan bikin cara baru.
    // v45 (permintaan user: info "kurang jelas" — taruh interval di widget + baris status tak
    // bilang pemicu Otomatis/Manual): baris ke-2 (`android:maxLines="2"` di layout SUDAH
    // mengantisipasi ini sejak awal, 0 perubahan XML) menampilkan interval aktif via
    // `formatInterval()` (dibuat `internal` di MainActivity.kt, v45, 0 logic diduplikasi). Baris
    // ke-1 menyisipkan `(Otomatis)`/`(Manual)` dari `ParsedLog.trigger` (juga dibuat `internal`)
    // HANYA kalau baris log itu punya token trigger (baris lama pra-v38 -> tanpa embel-embel,
    // sama seperti sebelumnya).
    // v190: [slim] = SATU baris saja (tanpa baris interval & tanpa `(Otomatis)/(Manual)`); teks & sumber data sama.
    private fun friendlyStatus(context: Context, slim: Boolean): String {
        val prefs = Prefs(context)
        val line2 = if (slim) {
            null
        } else {
            context.getString(R.string.widget_interval_line, formatInterval(prefs.intervalMinutes))
        }
        if (prefs.lastRunMs == 0L) {
            val never = context.getString(R.string.widget_status_never)
            return if (line2 == null) never else "$never\n$line2"
        }
        // v77: 12 jam (AM/PM); hari/bulan/jam tanpa nol di depan agar baris status tak makin lebar (maxLines=2)
        val stamp = SimpleDateFormat("d/M h:mm a", Locale.US).format(Date(prefs.lastRunMs))
        val parsed = prefs.log.firstOrNull()?.let(::parseLogLine)
        val trigger = if (slim) null else parsed?.trigger?.takeIf { it.isNotEmpty() }
        val line1 = when {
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
        return if (line2 == null) line1 else "$line1\n$line2"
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

// Penyedia widget terpasang + penanda ramping (pasangan kelas -> slim).
private val WIDGET_PROVIDERS: List<Pair<Class<out LagFixWidgetProvider>, Boolean>> = listOf(
    LagFixWidgetProvider::class.java to false,
    LagFixSlimWidgetProvider::class.java to true
)
