package com.badran.downloader

import android.app.Application
import android.util.Log
import com.yausername.youtubedl_android.YoutubeDL

class BadranApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            YoutubeDL.getInstance().init(this)
        } catch (t: Throwable) {
            Log.e(TAG, "yt-dlp engine init failed", t)
        }
    }

    companion object {
        private const val TAG = "BadranApp"
        val engineReady: Boolean
            get() = try {
                YoutubeDL.getInstance().version(BadranAppHolder.ctx)
                true
            } catch (t: Throwable) {
                false
            }
    }
}

/** Set from BadranApp.onCreate so helpers can reach a context without leaking an Activity. */
object BadranAppHolder {
    lateinit var ctx: android.content.Context
}
