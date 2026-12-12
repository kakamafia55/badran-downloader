package com.badran.downloader

import android.app.Application
import android.util.Log

class BadranApp : Application() {
    override fun onCreate() {
        super.onCreate()
        BadranAppHolder.ctx = applicationContext
        Diag.install(this)
        Diag.watchMainThread(this)
        // Everything heavy (yt-dlp, ffmpeg, saved downloads) is prepared off the main thread.
        Thread({
            runCatching { warmLockAvailability(this) }
            runCatching {
                val pruned = Cookies.pruneInvalid(this)
                if (pruned.isNotEmpty()) {
                    Diag.write(this, "COOKIES", "pruned invalid session: " + pruned.joinToString(","))
                }
            }
            runCatching { Repo.load(this) }
            runCatching { Engine.ensureReady(this) }
        }, "badran-warmup").apply { isDaemon = true }.start()
    }

    companion object {
        private const val TAG = "BadranApp"
        val engineReady: Boolean
            get() = runCatching { Engine.engineVersion() }.getOrDefault("unavailable") != "unavailable"
    }
}

/** Set from BadranApp.onCreate so helpers can reach a context without leaking an Activity. */
object BadranAppHolder {
    lateinit var ctx: android.content.Context
    val ready: Boolean
        get() = ::ctx.isInitialized
}
