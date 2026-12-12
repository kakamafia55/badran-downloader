package com.badran.downloader

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class DownloadService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_UPDATE) {
            val url = intent.getStringExtra(EXTRA_URL)
            val version = intent.getStringExtra(EXTRA_VERSION) ?: "update"
            if (url.isNullOrBlank()) {
                stopSelf()
                return START_NOT_STICKY
            }
            startForeground(NOTIF_ID, build(this, "Downloading update", "Starting…", 0, true))
            Updater.state.phase.value = "downloading"
            Thread {
                val target = Updater.targetFile(this, version)
                var failure: String? = null
                val ok = runCatching {
                    Updater.download(this, url, target) { percent, read, total ->
                        Updater.state.percent.value = percent
                        Updater.state.readBytes.value = read
                        Updater.state.totalBytes.value = total
                        runCatching {
                            NotificationManagerCompat.from(this).notify(
                                NOTIF_ID,
                                build(
                                    this,
                                    "Downloading update",
                                    percent.toString() + "% · " + (read / (1024 * 1024)) + " of " +
                                        (total / (1024 * 1024)) + " MB",
                                    percent,
                                    false
                                )
                            )
                        }
                    }
                }.onFailure { t ->
                    failure = (t as? Updater.UpdateError)?.reason ?: "network"
                    Diag.write(this, "UPDATE", "failed: " + failure + " " + t.message)
                }.isSuccess
                Updater.state.reason.value = failure
                Updater.state.phase.value = if (ok) "ready" else "error"
                if (ok) notifyReady(this, target)
                runCatching { stopForeground(STOP_FOREGROUND_DETACH) }
                stopSelf()
            }.start()
            return START_NOT_STICKY
        }
        startForeground(NOTIF_ID, build(this, "Badran Downloader", "Starting download…", 0, true))
        return START_NOT_STICKY
    }

    companion object {
        const val CHANNEL_ID = "downloads"
        const val NOTIF_ID = 1001
        const val NOTIF_READY_ID = 1002
        const val ACTION_UPDATE = "com.badran.downloader.action.UPDATE"
        const val EXTRA_URL = "update_url"
        const val EXTRA_VERSION = "update_version"

        fun ensureChannel(ctx: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = ctx.getSystemService(NotificationManager::class.java)
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    nm.createNotificationChannel(
                        NotificationChannel(CHANNEL_ID, "Downloads", NotificationManager.IMPORTANCE_LOW)
                    )
                }
            }
        }

        private fun build(ctx: Context, title: String, text: String, progress: Int, indeterminate: Boolean) =
            NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_badran)
                .setContentTitle(title)
                .setContentText(text)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .apply { if (indeterminate) setProgress(0, 0, true) else setProgress(100, progress, false) }
                .build()

        /** Tapping this opens the Android installer, even if the app was closed meanwhile. */
        fun notifyReady(ctx: Context, apk: java.io.File) {
            ensureChannel(ctx)
            runCatching {
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    ctx,
                    ctx.packageName + ".fileprovider",
                    apk
                )
                val install = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val pending = android.app.PendingIntent.getActivity(
                    ctx,
                    7,
                    install,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                )
                val done = NotificationCompat.Builder(ctx, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_badran)
                    .setContentTitle("Update ready to install")
                    .setContentText("Tap to install the new version")
                    .setContentIntent(pending)
                    .setAutoCancel(true)
                    .build()
                NotificationManagerCompat.from(ctx).notify(NOTIF_READY_ID, done)
            }
        }

        /** A plain notification when the last queued download finishes. */
        fun notifyFinished(ctx: Context, title: String) {
            ensureChannel(ctx)
            runCatching {
                val open = Intent(ctx, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val pending = android.app.PendingIntent.getActivity(
                    ctx,
                    9,
                    open,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                )
                val done = NotificationCompat.Builder(ctx, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_badran)
                    .setContentTitle("Download finished")
                    .setContentText(title)
                    .setContentIntent(pending)
                    .setAutoCancel(true)
                    .build()
                NotificationManagerCompat.from(ctx).notify(NOTIF_READY_ID + 1, done)
            }
        }

        fun notifyProgress(items: List<DownloadItem>, active: Int) {
            val ctx = BadranAppHolder.ctx
            ensureChannel(ctx)
            val running = items.firstOrNull { it.status == DStatus.RUNNING }
            val title = if (running != null) running.title else "Badran Downloader"
            val text = when {
                running != null -> "${running.progress.toInt()}% · ${running.platform}"
                active > 0 -> "Waiting to start…"
                else -> "Downloads finished"
            }
            val notification = build(ctx, title, text, running?.progress?.toInt() ?: 0, running == null)
            runCatching {
                NotificationManagerCompat.from(ctx).notify(NOTIF_ID, notification)
            }
        }
    }
}
