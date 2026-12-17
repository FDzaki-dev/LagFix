package com.lagfix.fstrim

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.util.Log

private const val KA_TAG = "KeepAliveAlarm"
private const val KA_ACTION = "com.lagfix.fstrim.action.KEEP_ALIVE"
private const val KA_REQUEST_CODE = 4201
private const val MS_PER_SECOND = 1_000L
private const val MS_PER_MINUTE = 60L * MS_PER_SECOND

/** Jarak detak jaga. Di atas batas ~9 menit alarm-saat-idle Doze untuk app yang belum dikecualikan baterai. */
internal const val KEEPALIVE_HEARTBEAT_MS = 15L * MS_PER_MINUTE

/** Jeda singkat sesudah task digeser dari Recents: waktu bagi sistem mematikan proses, lalu alarm menghidupkannya. */
internal const val KEEPALIVE_SWIPE_MS = 3L * MS_PER_SECOND

internal enum class KeepAliveMode { EXACT_IDLE, INEXACT_IDLE }

/** Alarm tepat-saat-idle hanya bila izin alarm tepat ada; selain itu alarm saat-idle biasa (tanpa izin). Murni. */
internal fun keepAliveMode(canScheduleExact: Boolean): KeepAliveMode =
    if (canScheduleExact) KeepAliveMode.EXACT_IDLE else KeepAliveMode.INEXACT_IDLE

/** Waktu picu (elapsedRealtime) = [nowElapsedMs] + [delayMs], jeda minimal 1 detik. Murni. */
internal fun keepAliveTriggerAt(nowElapsedMs: Long, delayMs: Long): Long =
    nowElapsedMs + delayMs.coerceAtLeast(MS_PER_SECOND)

/**
 * Batch 1.4.26 (perintah user: "bangun mekanisme anti kill, walaupun device dalam kondisi doze/sleep"): satu alarm
 * `ELAPSED_REALTIME_WAKEUP` + `AllowWhileIdle` yang dipegang SISTEM (bukan proses app), jadi tetap ada walau proses
 * dibunuh dan tetap berbunyi di Doze. Saat berbunyi, [KeepAliveReceiver] memanggil
 * `PersistentTrimService.ensureShowing` (hidupkan lagi bila notifikasi/servis hilang) lalu memasang alarm berikutnya.
 * Tanpa loop/timer/wake lock di proses app.
 * TIDAK ADA JAMINAN 100%: "Force stop" dari user/ROM menghapus semua alarm app; ROM agresif bisa membersihkan alarm.
 */
internal object KeepAliveAlarm {

    /** Pasang (atau ganti: PendingIntent sama) alarm jaga [delayMs] dari sekarang. Gagal = dicatat mentah. */
    fun arm(ctx: Context, delayMs: Long, from: String) {
        val app = ctx.applicationContext
        val am = app.getSystemService(AlarmManager::class.java)
        if (am == null) {
            Log.w(KA_TAG, "LIFECYCLE keepAlive arm from=$from AlarmManager=null")
            return
        }
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) am.canScheduleExactAlarms() else true
        val mode = keepAliveMode(canExact)
        val at = keepAliveTriggerAt(SystemClock.elapsedRealtime(), delayMs)
        val failure = runCatching {
            when (mode) {
                KeepAliveMode.EXACT_IDLE ->
                    am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pendingIntent(app))
                KeepAliveMode.INEXACT_IDLE ->
                    am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pendingIntent(app))
            }
        }.exceptionOrNull()
        Log.i(
            KA_TAG,
            "LIFECYCLE keepAlive arm from=$from mode=$mode canExact=$canExact delayMs=$delayMs " +
                "triggerAtElapsed=$at exception=${failure ?: "null"}"
        )
    }

    /** Batalkan alarm jaga (toggle layanan persisten dimatikan). Id yang tak ada = tanpa efek. */
    fun cancel(ctx: Context) {
        val app = ctx.applicationContext
        val failure = runCatching { app.getSystemService(AlarmManager::class.java)?.cancel(pendingIntent(app)) }
            .exceptionOrNull()
        Log.i(KA_TAG, "LIFECYCLE keepAlive cancel pid=${Process.myPid()} exception=${failure ?: "null"}")
    }

    private fun pendingIntent(app: Context): PendingIntent = PendingIntent.getBroadcast(
        app,
        KA_REQUEST_CODE,
        Intent(app, KeepAliveReceiver::class.java).setAction(KA_ACTION),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
}

/**
 * Penerima alarm jaga. Toggle layanan persisten OFF -> berhenti (rantai alarm tak dilanjutkan). Toggle ON -> re-assert
 * notifikasi/servis (start dari latar diizinkan OS Android 12+ untuk alarm tepat; bila ditolak, ditangkap di
 * `ensureShowing`) lalu pasang detak berikutnya. Log = data mentah (`isDeviceIdleMode`, pengecualian baterai).
 */
class KeepAliveReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != KA_ACTION) return
        val toggleOn = Prefs(context).persistentServiceEnabled
        val pm = context.getSystemService(PowerManager::class.java)
        val ignoring = pm?.isIgnoringBatteryOptimizations(context.packageName)
        val procAge = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()
        Log.i(
            KA_TAG,
            "LIFECYCLE keepAlive fired pid=${Process.myPid()} procAge=${procAge}ms toggleOn=$toggleOn " +
                "deviceIdle=${pm?.isDeviceIdleMode ?: "null"} ignoringBatteryOpt=${ignoring ?: "null"}"
        )
        if (!toggleOn) return
        runCatching { PersistentTrimService.ensureShowing(context, "keepalive-alarm") }
            .onFailure { Log.w(KA_TAG, "LIFECYCLE keepAlive ensureShowing exception=$it", it) }
        KeepAliveAlarm.arm(context, KEEPALIVE_HEARTBEAT_MS, "heartbeat")
    }
}
