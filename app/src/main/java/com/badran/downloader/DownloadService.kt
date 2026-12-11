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
        startForeground(NOTIF_ID, build(this, "Badran Downloader", "Starting download…", 0, true))
        return START_NOT_STICKY
    }

    companion object {
        const val CHANNEL_ID = "downloads"
        const val NOTIF_ID = 1001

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
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle(title)
                .setContentText(text)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .apply { if (indeterminate) setProgress(0, 0, true) else setProgress(100, progress, false) }
                .build()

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
