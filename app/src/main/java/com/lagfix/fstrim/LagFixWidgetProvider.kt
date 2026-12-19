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
import android.util.SizeF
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

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, manager, it, running = false) }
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
            WIDGET_PROVIDERS.forEach { provider ->
                manager.getAppWidgetIds(ComponentName(context, provider))
                    .forEach { updateWidget(context, manager, it, running = trusted) }
            }
        }
    }

    // Batch 1.4.94: kedua penyedia (kartu & ramping) kini memakai RemoteViews PETA-UKURAN (API 31): launcher memilih
    // tampilan menurut ukuran widget yg sedang dipajang (ramping / sedang / lengkap), jadi widget yg lebih besar
    // SELALU menampilkan info lebih banyak (dulu kartu hanya menambah 1 baris dari widget ramping).
    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int, running: Boolean) {
        val views = WidgetRender.build(context, running, runNowPendingIntent(context), openAppPendingIntent(context))
        manager.updateAppWidget(id, views)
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
            WIDGET_PROVIDERS.forEach { provider ->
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
class LagFixSlimWidgetProvider : LagFixWidgetProvider()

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

// Penyedia widget terpasang (kartu + ramping).
private val WIDGET_PROVIDERS: List<Class<out LagFixWidgetProvider>> = listOf(
    LagFixWidgetProvider::class.java,
    LagFixSlimWidgetProvider::class.java
)

// Batch 1.4.94: ambang ukuran (dp) peta-ukuran RemoteViews. Launcher memilih tampilan terbesar yg MUAT; kunci =
// ukuran minimum tampilan itu (tinggi: ramping 40, sedang 110, lengkap 200 supaya isi lengkap tak terpotong).
private const val SLIM_W = 110f
private const val SLIM_H = 40f
private const val CARD_W = 180f
private const val CARD_H = 110f
private const val FULL_H = 200f
private val widgetDurationRegex = Regex("""^(\d+)ms""")

/** Batch 1.4.94: perakit tampilan widget (data murni dari `Prefs`; tanpa logika Shizuku/IO baru). */
private object WidgetRender {
    fun build(context: Context, running: Boolean, runPi: PendingIntent, openPi: PendingIntent): RemoteViews {
        val prefs = Prefs(context)
        val logs = prefs.log.mapNotNull(::parseLogLine)
        val latest = prefs.log.firstOrNull()?.let(::parseLogLine)
        val tone = widgetTone(running, prefs.lastRunMs, prefs.lastOk, latest?.skipped == true)
        fun make(layout: Int, slim: Boolean): RemoteViews = RemoteViews(context.packageName, layout).apply {
            val status = if (running) {
                context.getString(R.string.widget_status_running)
            } else {
                friendlyStatus(context, prefs, latest, slim)
            }
            setTextViewText(R.id.widget_status, status)
            setTextColor(R.id.widget_status, context.getColor(tone.textColor))
            setInt(R.id.widget_led, "setColorFilter", context.getColor(tone.ledColor))
            val label = if (slim) R.string.widget_button_run_slim else R.string.widget_button_run
            setTextViewText(R.id.widget_button, context.getString(label))
            setOnClickPendingIntent(R.id.widget_button, runPi)
            setOnClickPendingIntent(R.id.widget_root, openPi)
            if (!slim) {
                setTextViewText(R.id.widget_title, context.getString(R.string.app_name))
                setTextViewText(R.id.widget_schedule, scheduleLine(context, prefs))
                setTextViewText(R.id.widget_stats, statsLine(context, logs))
            }
        }
        val full = make(R.layout.widget_lagfix_full, slim = false).also { bindHistory(context, it, logs) }
        return RemoteViews(
            mapOf(
                SizeF(SLIM_W, SLIM_H) to make(R.layout.widget_lagfix_slim, slim = true),
                SizeF(CARD_W, CARD_H) to make(R.layout.widget_lagfix, slim = false),
                SizeF(CARD_W, FULL_H) to full
            )
        )
    }

    private fun bindHistory(context: Context, views: RemoteViews, logs: List<ParsedLog>) {
        val rows = intArrayOf(R.id.widget_hist1, R.id.widget_hist2, R.id.widget_hist3)
        rows.forEachIndexed { i, rowId ->
            val entry = logs.getOrNull(i)
            val text = when {
                entry != null -> historyLine(entry)
                i == 0 -> context.getString(R.string.widget_hist_empty)
                else -> ""
            }
            views.setTextViewText(rowId, text)
            val warn = entry != null && !entry.ok
            val color = if (warn) R.color.widget_crt_amber else R.color.widget_crt_ink_secondary_text
            views.setTextColor(rowId, context.getColor(color))
        }
    }

    // Batch 1.4.93: baris jadwal mengikuti keadaan app SAAT INI (toggle Jadwal otomatis MATI -> "Otomatis mati").
    private fun scheduleLine(context: Context, prefs: Prefs): String {
        val value = if (prefs.enabled) {
            context.getString(R.string.widget_interval_line, formatInterval(prefs.intervalMinutes))
        } else {
            context.getString(R.string.widget_schedule_off)
        }
        return context.getString(R.string.widget_crt_sched_label) + " · " + value
    }

    // Ringkasan dari log tersimpan (<= 30 baris): durasi run terakhir + hitung OK / gagal / dilewati.
    private fun statsLine(context: Context, logs: List<ParsedLog>): String {
        if (logs.isEmpty()) return context.getString(R.string.widget_hist_empty)
        val parts = mutableListOf<String>()
        logs.first().durationMs()?.let { parts += context.getString(R.string.widget_stat_last) + " $it ms" }
        parts += "${logs.count { it.ok }} " + context.getString(R.string.widget_stat_ok)
        val fail = logs.count { !it.ok && !it.skipped }
        val skip = logs.count { !it.ok && it.skipped }
        if (fail > 0) parts += "$fail " + context.getString(R.string.widget_stat_fail)
        if (skip > 0) parts += "$skip " + context.getString(R.string.widget_stat_skip)
        return parts.joinToString(" · ")
    }

    private fun historyLine(p: ParsedLog): String {
        val mark = when {
            p.ok -> "✓"
            p.skipped -> "↷"
            else -> "✗"
        }
        val dur = p.durationMs()?.let { "$it ms" }.orEmpty()
        return listOf("$mark ${p.stamp}", p.trigger, dur).filter { it.isNotEmpty() }.joinToString(" · ")
    }

    private fun ParsedLog.durationMs(): String? = widgetDurationRegex.find(rest)?.groupValues?.get(1)

    // v23/v45: sumber TETAP Prefs.lastRunMs/lastOk/log; "dilewati" lewat `ParsedLog.skipped`; `(Otomatis)/(Manual)`
    // hanya bila baris log punya token trigger. [slim]: tanpa trigger (v190).
    private fun friendlyStatus(context: Context, prefs: Prefs, parsed: ParsedLog?, slim: Boolean): String {
        if (prefs.lastRunMs == 0L) return context.getString(R.string.widget_status_never)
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
}
