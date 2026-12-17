package com.lagfix.fstrim

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Process
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * v27 (fitur opsional, dipilih eksplisit user setelah paham trade-off-nya via dialog konfirmasi
 * di chat — bukan default aktif): foreground service `specialUse`. SENGAJA 0 logic fstrim di
 * sini (0 duplikasi/divergensi dari `Scheduler`/`TrimWorker` yang sudah ada & sudah diuji) —
 * satu-satunya tugas service ini cuma MENJAGA PROSES APP TETAP HIDUP, dengan harapan itu bikin
 * jadwal periodik WorkManager yang SUDAH ADA (`Scheduler.apply()`, 0 diubah) lebih diandalkan di
 * ROM yang agresif membunuh proses background (mis. Infinix XOS — lihat riwayat v22-v24).
 * Notifikasi permanen (importance HIGH sejak v116, tanpa suara/getar) adalah trade-off yang tak terhindarkan selama
 * Android mewajibkan setiap foreground service selalu punya notifikasi terlihat — sudah
 * dijelaskan ke & dikonfirmasi oleh user sebelum fitur ini dibuat.
 *
 * TIDAK ADA JAMINAN 100%: ROM yang SANGAT agresif tetap bisa membunuh foreground service juga
 * (P0 NO HALLUCINATION — tidak diklaim ini pasti menyelesaikan akar masalah, cuma menaikkan
 * peluang dibanding hanya WorkManager biasa, karena proses foreground biasanya diprioritaskan
 * OS drpd proses background murni).
 */
class PersistentTrimService : Service() {

    // v49: waktu onCreate (elapsedRealtime) utk menghitung umur servis di log onDestroy().
    private var createdAtMs = 0L

    // v185: true bila notifikasi id 42 diposting ulang lewat `notify()` oleh servis ini; `onDestroy()` membatalkannya.
    @Volatile
    private var reposted = false

    // v187: true sesudah `onDestroy()`; coroutine IO `repostAndRead` tak terikat lifecycle servis dan tak boleh
    // memosting notifikasi sesudahnya (yatim: `stop()`/`onDestroy()` sudah lewat).
    @Volatile
    private var destroyed = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createdAtMs = SystemClock.elapsedRealtime()
        // v49 (milestone "Log.i lifecycle servis", jawab pertanyaan terbuka v42: siapa yg
        // menghentikan FGS ~1,7 dtk SEBELUM SIGKILL XOS, & apa yg menghidupkan proses lagi).
        // Filter logcat: tag `PersistentTrimService`, kata kunci `LIFECYCLE`.
        Log.i(TAG, "LIFECYCLE onCreate pid=${Process.myPid()} procAge=${procAgeMs()}ms")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.persistent_service_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                // v104: nama & deskripsi saluran jelas di Setelan Notifikasi sistem.
                description = getString(R.string.persistent_service_channel_desc)
                setShowBadge(false)
                // v116 (perintah user: "ubah ke high importance"): HIGH (sebelumnya MIN v105). Importance channel yg
                // SUDAH ada tak bisa dinaikkan app -> `CHANNEL_ID` baru; channel lama dihapus di bawah. Suara/getar/
                // lampu dimatikan di level channel agar notifikasi tetap senyap (HIGH defaultnya berbunyi).
                // Tetap disembunyikan dari layar kunci (v105).
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
            }
            mgr?.createNotificationChannel(channel)
            // v116: hapus channel lama. OS menolak (SecurityException) bila channel itu masih dipakai notifikasi
            // FGS aktif -> ditangkap & dicatat apa adanya, bukan crash.
            runCatching { mgr?.deleteNotificationChannel(LEGACY_CHANNEL_ID) }
                .onFailure { Log.w(TAG, "Hapus channel lama ditolak ($LEGACY_CHANNEL_ID)", it) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // v35: startForeground() SEKARANG BENAR2 baris pertama yang dieksekusi (sebelumnya ada 2
        // pemanggilan Binder IPC ringan - areNotificationsEnabled()/getNotificationChannelCompat()
        // - yang jalan LEBIH DULU). Sesuai poin 4 panduan notifikasi yang diberikan user: jangan
        // ada operasi apa pun sebelum startForeground(), termasuk yang "ringan", karena window 5
        // detik OS ini ketat & device ini (OEM agresif, lihat riwayat v20-v25) sudah terbukti tak
        // selalu berperilaku standar. P0 NO HALLUCINATION: ini pengetatan defensif thd 1 deviasi
        // nyata yang ditemukan dari audit ulang, BUKAN kepastian ini akar masalah tunggal — 3 poin
        // panduan lainnya (channel ID match, smallIcon valid, foregroundServiceType+property
        // manifest) sudah dicek & SESUAI, 0 perubahan di situ.
        val result = runCatching { startAsForeground(buildNotification()) }
        // v113 (permintaan user: log = DATA MENTAH, tanpa penjelasan buatan): hanya exception apa adanya
        // (`null` = tak ada exception). Status tampil dicatat terpisah sbg dump mentah `activeNotifications`.
        // v49: log SETELAH startForeground() (aturan v35: tak ada operasi apa pun sebelumnya).
        // `intentNull=true` = servis dihidupkan ulang SISTEM (START_STICKY, intent null);
        // `false` = distart kode app (`start()`/`startIfEnabled()`/BootReceiver).
        Log.i(
            TAG,
            "LIFECYCLE onStartCommand pid=${Process.myPid()} procAge=${procAgeMs()}ms " +
                "startId=$startId flags=$flags intentNull=${intent == null} " +
                "startForeground.exception=${result.exceptionOrNull() ?: "null"}"
        )

        // Batch 1.4.26: pasang alarm jaga milik sistem SESUDAH startForeground() (aturan v35 utuh); bertahan walau
        // proses dibunuh & berbunyi di Doze -> `KeepAliveReceiver` menghidupkan servis lagi. Gagal = dicatat mentah.
        KeepAliveAlarm.arm(applicationContext, KEEPALIVE_HEARTBEAT_MS, "service-start")

        // v29 (0 berubah dari sisi DATA yang direkam, cuma dibaca SESUDAH startForeground() skrg):
        // kumpulkan BUKTI KONKRET langsung ke Download/LagFix/ — status areNotificationsEnabled(),
        // importance channel asli, & hasil startForeground() (sukses/exception apa). Channel itu
        // sendiri dibuat di onCreate() (sebelum onStartCommand() ini pernah jalan), jadi nilainya
        // identik dibaca sebelum atau sesudah startForeground() — aman dipindah ke sini.
        // v78: start "quiet" (re-assert dari TrimWorker tiap interval, lihat `ensureShowing`) HANYA log
        // logcat, TANPA file diagnostik — interval 15 mnt = 96 file/hari di Documents/LagFix (user sudah
        // pernah minta folder log tak penuh, v51). Start biasa (toggle/cold start/sticky) tak berubah.
        val failure = result.exceptionOrNull()
        val appCtx = applicationContext
        if (intent?.getBooleanExtra(EXTRA_QUIET, false) == true) {
            // v111: tetap tanpa file; hanya baris logcat dump mentah activeNotifications (di IO, bukan Main).
            // v185: + repost bila id 42 absen (lihat `repostAndRead`).
            CoroutineScope(Dispatchers.IO).launch { repostAndRead(appCtx, recheckShown(appCtx, failure)) }
            return START_STICKY
        }
        val intentNull = intent == null
        val notifMgrCompat = NotificationManagerCompat.from(this)
        val preCheck = "areNotificationsEnabled() = ${notifMgrCompat.areNotificationsEnabled()}\n" +
            "channel importance (getNotificationChannelCompat) = " +
            "${notifMgrCompat.getNotificationChannelCompat(CHANNEL_ID)?.importance ?: "null"}"
        // v40: tulis log ke MediaStore di Dispatchers.IO, BUKAN di Main thread — servis kini juga
        // bisa distart tiap cold start proses (`startIfEnabled()`), jadi IO ini tak boleh menahan
        // Main thread di jendela sempit sebelum OS sempat membunuh proses lagi.
        CoroutineScope(Dispatchers.IO).launch {
            // v113: isi file = DATA MENTAH (permintaan user), tanpa kalimat penjelasan/kesimpulan. Dua dump mentah
            // `activeNotifications`: segera & setelah jeda. File ditulis SETELAH jeda (trade-off v112: proses
            // dibunuh sebelum jeda = file tak tertulis; baris logcat `onStartCommand` tetap ada).
            val startInfo = startContext(appCtx, startId, flags, intentNull)
            val immediate = readActiveNotifications(appCtx)
            val delayed = recheckShown(appCtx, failure)
            val repostLines = repostAndRead(appCtx, delayed)
            val rawLines = listOf(
                preCheck,
                "startForeground exception = ${failure ?: "null"}",
                startInfo,
                formatActiveNotifications("immediate", immediate),
                formatActiveNotifications("+${SHOWN_RECHECK_DELAY_MS}ms", delayed)
            )
            val body = (rawLines + repostLines + lateState(appCtx)).joinToString("\n")
            CrashLogger.logDiagnostic(appCtx, "persistent_service", body)
        }
        return START_STICKY
    }

    // Batch 1.4.26: task digeser dari Recents -> alarm jaga 3 dtk lagi. Bila ROM mematikan proses (alarm milik sistem
    // tetap ada), `KeepAliveReceiver` menghidupkan servis & notifikasi lagi; bila proses selamat, ensureShowing no-op.
    // Catatan v49 lama ("callback ini tak dipanggil") BELUM terbukti di perangkat; baris log di bawah = buktinya.
    override fun onTaskRemoved(rootIntent: Intent?) {
        Log.i(TAG, "LIFECYCLE onTaskRemoved pid=${Process.myPid()} rootIntentNull=${rootIntent == null}")
        KeepAliveAlarm.arm(applicationContext, KEEPALIVE_SWIPE_MS, "task-removed")
        super.onTaskRemoved(rootIntent)
    }

    // v49: bukti stop dari sistem = onDestroy() di bawah TANPA baris "stop() dipanggil kode app" sebelumnya.
    override fun onDestroy() {
        destroyed = true
        Log.i(
            TAG,
            "LIFECYCLE onDestroy pid=${Process.myPid()} " +
                "serviceUptime=${SystemClock.elapsedRealtime() - createdAtMs}ms reposted=$reposted"
        )
        // v185: batalkan notifikasi hasil `notify()` agar tak yatim sesudah servis berhenti.
        if (reposted) {
            runCatching { getSystemService(NotificationManager::class.java)?.cancel(NOTIF_ID) }
                .onFailure { Log.w(TAG, "Batal notifikasi hasil repost gagal", it) }
        }
        super.onDestroy()
    }

    // v104 (konfigurasi_notifikasi_persistent.md, bagian 2): Android 14+ (API 34) memberi tipe FGS
    // eksplisit = tipe yang SUDAH dideklarasikan manifest (`specialUse`), jadi 0 perubahan perilaku.
    // API < 34 memakai bentuk 2-argumen seperti sebelumnya. Dipanggil dari dalam runCatching.
    private fun startAsForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    /**
     * v185 (BUG_TARGET v147; diag 12:14:34 X6855: start dari latar, `startForeground` tanpa exception, id 42 tetap
     * absen 1,5 dtk sesudahnya): bila pembacaan [read] sukses dan id 42 TIDAK ada, notifikasi yang sama diposting
     * lewat `NotificationManager.notify` (id sama = menggantikan, bukan menggandakan). Dipanggil SESUDAH
     * `startForeground()` dan jeda (aturan v35 utuh). Hasilnya dicatat MENTAH: exception `notify` apa adanya + dump
     * `activeNotifications` sesudah jeda; kosong bila id 42 sudah ada atau pembacaan gagal.
     */
    private suspend fun repostAndRead(ctx: Context, read: Result<List<NotifSnapshot>>): List<String> {
        if (destroyed || !needsRepost(read, NOTIF_ID)) return emptyList()
        val failure = runCatching {
            requireNotNull(ctx.getSystemService(NotificationManager::class.java)).notify(NOTIF_ID, buildNotification())
        }.exceptionOrNull()
        reposted = failure == null
        // v187: `onDestroy()` bisa jalan di antara cek `destroyed` dan `notify()`; kedua flag @Volatile -> paling
        // sedikit satu sisi (onDestroy atau baris ini) melihat flag sisi lain dan membatalkan notifikasi yatim.
        if (reposted && destroyed) {
            runCatching { ctx.getSystemService(NotificationManager::class.java)?.cancel(NOTIF_ID) }
                .onFailure { Log.w(TAG, "Batal notifikasi yatim sesudah destroy gagal", it) }
        }
        delay(SHOWN_RECHECK_DELAY_MS)
        val lines = listOf(
            "repost notify() exception = ${failure ?: "null"}",
            formatActiveNotifications("+${SHOWN_RECHECK_DELAY_MS}ms after repost", readActiveNotifications(ctx))
        )
        Log.i(TAG, "LIFECYCLE " + lines.joinToString(" | ").replace("\n", " | "))
        return lines
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE // wajib, targetSdk 35, konsisten dgn PendingIntent widget
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_fstrim)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.persistent_service_notif_text))
            .setOngoing(true)
            // v104 (konfigurasi_notifikasi_persistent.md, bagian 2 & 4): atribut standar notifikasi persisten.
            .setAutoCancel(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_HIGH) // v116: disamakan dgn channel HIGH (diabaikan di API 26+)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            // v40: Android 12+ MENUNDA tampilnya notifikasi foreground service ~10 detik kecuali
            // diminta langsung. Di ROM yang membunuh proses dalam hitungan detik (XOS, lihat v39),
            // jeda itu = notifikasi tak pernah sempat muncul sebelum proses dibunuh.
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openIntent)
            .build()
    }

    companion object {
        // v116: ID channel lama (v27-v115) hanya untuk dihapus; ID baru = HIGH (channel lama tak bisa dinaikkan).
        private const val LEGACY_CHANNEL_ID = "lagfix_keep_alive"
        private const val CHANNEL_ID = "lagfix_keep_alive_high"
        private const val NOTIF_ID = 42

        private const val TAG = "PersistentTrimService"
        private const val EXTRA_QUIET = "quiet"

        // v111: jeda pengecekan ulang tampil. ASUMSI (BELUM terbukti di device): sistem memposting notifikasi
        // FGS secara asinkron, jadi cek segera setelah startForeground() bisa false walau akhirnya tampil.
        private const val SHOWN_RECHECK_DELAY_MS = 1500L

        // v186: batas daftar `getRunningServices` (sejak API 26 hanya servis milik app sendiri).
        private const val SERVICES_SCAN_MAX = 100

        // v49: umur proses (ms) sejak dibuat. Kecil (< beberapa detik) saat onCreate servis =
        // servis lahir bersamaan proses baru (cold start / revive), bukan servis lama yg hidup terus.
        // `getStartElapsedRealtime()` API 24+, minSdk 26.
        private fun procAgeMs(): Long = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()

        /**
         * v184 (BUG_TARGET v147: diag run 20261121_120020 tak memuat pemicu/keadaan proses): konteks start non-quiet =
         * DATA MENTAH utk membedakan start dari latar vs depan: pid, umur proses, `startId`/`flags`/`intentNull`,
         * `importance` proses (`ActivityManager.getMyMemoryState`), `isBackgroundRestricted` (API 28+; bawahnya null).
         * Gagal baca = `null`. Dipanggil dari coroutine IO SESUDAH `startForeground()` (aturan v35 utuh).
         */
        private fun startContext(ctx: Context, startId: Int, flags: Int, intentNull: Boolean): String {
            val origin = "start pid=${Process.myPid()} procAge=${procAgeMs()}ms " +
                "startId=$startId flags=$flags intentNull=$intentNull"
            val importance = runCatching {
                ActivityManager.RunningAppProcessInfo().also { ActivityManager.getMyMemoryState(it) }.importance
            }.getOrNull()
            val restricted = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ctx.getSystemService(ActivityManager::class.java)?.isBackgroundRestricted
                } else {
                    null
                }
            }.getOrNull()
            return formatStartContext(origin, importance, restricted)
        }

        /**
         * v186 (BUG_TARGET v147; diag 12:14 importance=125, diag 12:24 importance=300, gejala sama):
         * keadaan proses SAAT berkas ditulis (sesudah jeda & repost) = DATA MENTAH: umur proses, `importance`
         * (`getMyMemoryState`) dan flag `foreground` servis ini menurut `getRunningServices`. `null` = gagal dibaca /
         * servis tak ditemukan. Dipanggil dari coroutine IO SESUDAH `startForeground()` (aturan v35 utuh).
         */
        @Suppress("DEPRECATION")
        private fun lateState(ctx: Context): String {
            val importance = runCatching {
                ActivityManager.RunningAppProcessInfo().also { ActivityManager.getMyMemoryState(it) }.importance
            }.getOrNull()
            val foreground = runCatching {
                ctx.getSystemService(ActivityManager::class.java)?.getRunningServices(SERVICES_SCAN_MAX)
                    ?.firstOrNull { it.service.className == PersistentTrimService::class.java.name }?.foreground
            }.getOrNull()
            return formatLateState(procAgeMs(), importance, foreground)
        }

        fun start(ctx: Context, quiet: Boolean = false) {
            val app = ctx.applicationContext
            ContextCompat.startForegroundService(
                app,
                Intent(app, PersistentTrimService::class.java).putExtra(EXTRA_QUIET, quiet)
            )
            Log.i(TAG, "LIFECYCLE start() -> startForegroundService() dipanggil quiet=$quiet pid=${Process.myPid()}")
        }

        /**
         * v78 (laporan user: notifikasi persisten mendadak hilang saat interval otomatis berjalan
         * sementara app terbuka/nangkring di Recents). Audit kode: TIDAK ada jalur app yang menghentikan
         * servis/notifikasi saat interval jalan (`stop()` cuma dari toggle OFF; 0 `stopForeground`/
         * `stopSelf`/`cancel`) -> penghentiannya datang dari SISTEM (atau user menggeser notifikasi).
         * Mitigasi: `TrimWorker` memanggil ini di awal & akhir tiap run. Bila toggle ON tapi notifikasi
         * TIDAK tampil sebagai FGS (hilang / diturunkan sistem), servis di-start ulang -> `startForeground()`
         * memostingnya lagi. Idempoten, tanpa timer/alarm/loop (guard Battery). Start dari background
         * bisa ditolak OS Android 12+ -> ditangkap, bukan crash. Tak ada jaminan 100% (ROM tetap bisa
         * mencabutnya lagi / membunuh proses).
         */
        fun ensureShowing(ctx: Context, from: String) {
            val app = ctx.applicationContext
            val enabled = Prefs(app).persistentServiceEnabled
            val read = readActiveNotifications(app)
            val shown = isForegroundNotificationShown(read)
            // v187: `present` = id 42 ada TANPA syarat flag FGS (`null` = pembacaan gagal); `shown` tak bisa melihat
            // notifikasi hasil repost v185 (tanpa flag FGS), jadi tak bisa membuktikan notifikasi bertahan di latar.
            Log.i(
                TAG,
                "LIFECYCLE ensureShowing from=$from pid=${Process.myPid()} procAge=${procAgeMs()}ms " +
                    "toggleOn=$enabled shown=$shown present=${notificationPresent(read, NOTIF_ID) ?: "null"}"
            )
            if (!enabled || shown) return
            runCatching { start(app, quiet = true) }
                .onFailure { Log.w(TAG, "Re-assert notifikasi persisten ditolak OS (from=$from)", it) }
        }

        // Notifikasi id 42 tampil DAN masih berflag FOREGROUND_SERVICE (kalau sistem menurunkan FGS,
        // notifikasi bisa tetap ada tanpa flag itu -> dianggap tidak tampil). Gagal baca -> false (aman:
        // start ulang itu idempoten). v187: menerima hasil baca [readActiveNotifications] (1 IPC per `ensureShowing`).
        private fun isForegroundNotificationShown(read: Result<List<NotifSnapshot>>): Boolean = read.getOrNull()?.any {
            it.id == NOTIF_ID && (it.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
        } ?: false

        /**
         * v113: baca MENTAH `activeNotifications` milik app (id, tag, channel, flags, postTime). Gagal baca ->
         * `Result.failure` (exception apa adanya), bukan `false`/ringkasan buatan.
         */
        private fun readActiveNotifications(ctx: Context): Result<List<NotifSnapshot>> = runCatching {
            ctx.getSystemService(NotificationManager::class.java)?.activeNotifications.orEmpty().map {
                NotifSnapshot(it.id, it.tag, it.notification.channelId, it.notification.flags, it.postTime)
            }
        }

        /**
         * v113 (v112 `recheckShown` Boolean -> dump mentah): pengamatan ke-2, SEKALI (tanpa loop/timer), setelah
         * [SHOWN_RECHECK_DELAY_MS]; dari coroutine Dispatchers.IO. Mencatat 1 baris logcat & mengembalikan dump
         * mentahnya. File hanya ditulis oleh start non-quiet (aturan v78).
         */
        private suspend fun recheckShown(ctx: Context, startFailure: Throwable?): Result<List<NotifSnapshot>> {
            delay(SHOWN_RECHECK_DELAY_MS)
            val read = readActiveNotifications(ctx)
            val dump = formatActiveNotifications("+${SHOWN_RECHECK_DELAY_MS}ms", read).replace("\n", " | ")
            Log.i(TAG, "LIFECYCLE $dump startForeground.exception=${startFailure ?: "null"}")
            return read
        }

        /**
         * v40: nyalakan lagi servis kalau toggle persisten aktif — dipanggil dari
         * `LagFixApp.onCreate()` (tiap cold start proses). Root cause: XOS membunuh proses saat
         * swipe-Recents & sengaja tak me-restart servis (v39), sedangkan servis sebelumnya cuma
         * distart dari toggle/BootReceiver, jadi setelah app dibuka lagi notifikasi tak pernah
         * kembali. Proses baru dari sumber background (worker/tile/widget) bisa ditolak OS
         * (Android 12+ `ForegroundServiceStartNotAllowedException`) — itu ditangkap, bukan crash.
         */
        fun startIfEnabled(ctx: Context) {
            val enabled = Prefs(ctx).persistentServiceEnabled
            Log.i(TAG, "LIFECYCLE startIfEnabled pid=${Process.myPid()} procAge=${procAgeMs()}ms toggleOn=$enabled")
            if (!enabled) return
            runCatching { start(ctx) }
                .onFailure { Log.w(TAG, "Start servis persisten ditolak OS (proses dari background)", it) }
        }

        fun stop(ctx: Context) {
            Log.i(TAG, "LIFECYCLE stop() dipanggil dari kode app pid=${Process.myPid()}")
            val app = ctx.applicationContext
            KeepAliveAlarm.cancel(app) // Batch 1.4.26: toggle OFF = rantai alarm jaga berhenti
            app.stopService(Intent(app, PersistentTrimService::class.java))
            // v186 (audit statis atas repost v185, BELUM teramati di perangkat): notifikasi hasil `notify()` milik
            // instans servis yg sudah mati tak dibatalkan `onDestroy()` (tak pernah jalan utk servis yg tak hidup);
            // batalkan eksplisit agar tak yatim sesudah toggle dimatikan. Id yg tak ada = tanpa efek.
            runCatching { app.getSystemService(NotificationManager::class.java)?.cancel(NOTIF_ID) }
                .onFailure { Log.w(TAG, "Batal notifikasi saat stop() gagal", it) }
        }
    }
}

// v114 (detekt MagicNumber): radix heksadesimal utk `flags`; nilai identik dgn literal 16 sebelumnya.
private const val HEX_RADIX = 16

/** v113: 1 notifikasi aktif milik app, field apa adanya dari `StatusBarNotification` (tanpa tafsiran). */
internal data class NotifSnapshot(
    val id: Int,
    val tag: String?,
    val channelId: String?,
    val flags: Int,
    val postTime: Long
)

/**
 * v113 (permintaan user: log = DATA MENTAH): format dump `activeNotifications` apa adanya — jumlah + 1 baris per
 * notifikasi (flags heksadesimal), atau exception pembacaan apa adanya. Tanpa kalimat penjelasan/kesimpulan.
 */
internal fun formatActiveNotifications(label: String, read: Result<List<NotifSnapshot>>): String {
    val items = read.getOrNull()
        ?: return "activeNotifications[$label]: read exception = ${read.exceptionOrNull() ?: "null"}"
    val lines = items.map {
        "  id=${it.id} tag=${it.tag ?: "null"} channel=${it.channelId ?: "null"} " +
            "flags=0x${it.flags.toString(HEX_RADIX)} postTime=${it.postTime}"
    }
    return (listOf("activeNotifications[$label]: count=${items.size}") + lines).joinToString("\n")
}

/**
 * v185: true HANYA bila pembacaan [read] berhasil dan tak ada notifikasi ber-[id]; pembacaan gagal = false
 * (tak menebak). Murni.
 */
internal fun needsRepost(read: Result<List<NotifSnapshot>>, id: Int): Boolean =
    read.getOrNull()?.none { it.id == id } ?: false

/**
 * v187: `true`/`false` = ada/tidak ada notifikasi ber-[id] di [read] TANPA syarat flag FGS; pembacaan gagal = `null`
 * (dicetak literal, tak menebak). Murni.
 */
internal fun notificationPresent(read: Result<List<NotifSnapshot>>, id: Int): Boolean? =
    read.getOrNull()?.any { it.id == id }

/**
 * v184: baris konteks start di log persistent_service = data mentah ([origin], `importance`,
 * `isBackgroundRestricted`); `null` = gagal/tak tersedia dibaca. Tanpa kalimat penjelasan/kesimpulan. Murni.
 */
internal fun formatStartContext(origin: String, importance: Int?, restricted: Boolean?): String =
    "$origin\nmyMemoryState importance=${importance ?: "null"}\nisBackgroundRestricted = ${restricted ?: "null"}"

/**
 * v186: baris keadaan proses saat berkas diag ditulis = data mentah; `null` = gagal dibaca / servis tak ditemukan.
 * Tanpa kalimat penjelasan/kesimpulan. Murni.
 */
internal fun formatLateState(procAgeMs: Long, importance: Int?, foreground: Boolean?): String =
    "lateState procAge=${procAgeMs}ms myMemoryState importance=${importance ?: "null"} " +
        "ownService foreground=${foreground ?: "null"}"
