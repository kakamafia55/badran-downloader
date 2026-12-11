package com.badran.downloader

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Checks the GitHub release feed for a newer build, downloads the APK and hands it to
 * Android's package installer. The install itself always needs the user's tap on the
 * system confirmation dialog - there is no silent install path on Android.
 */
object Updater {

    private const val REPO = "kakamafia55/badran-downloader"
    private const val API = "https://api.github.com/repos/$REPO/releases/latest"

    data class Release(val version: String, val apkUrl: String?)

    fun installedVersion(ctx: Context): String = runCatching {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "0"
    }.getOrDefault("0")

    fun latest(): Release? {
        val conn = (URL(API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "BadranDownloader")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().readText()
            val json = JSONObject(body)
            val tag = json.optString("tag_name").removePrefix("v")
            val assets = json.optJSONArray("assets")
            var apk: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    val name = a.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apk = a.optString("browser_download_url")
                        break
                    }
                }
            }
            Release(tag, apk)
        } catch (t: Throwable) {
            null
        } finally {
            conn.disconnect()
        }
    }

    fun isNewer(remote: String, local: String): Boolean {
        fun parts(v: String) = v.split(".", "-").mapNotNull { it.toIntOrNull() }
        val r = parts(remote)
        val l = parts(local)
        for (i in 0 until maxOf(r.size, l.size)) {
            val rv = r.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (rv != lv) return rv > lv
        }
        return false
    }

    /** Returns a short status line for the UI. */
    fun checkAndInstall(ctx: Context, onStatus: (String) -> Unit): Boolean {
        val release = latest() ?: return false
        val local = installedVersion(ctx)
        if (!isNewer(release.version, local)) return false
        val apkUrl = release.apkUrl ?: return false
        onStatus("Update ${release.version} found, downloading…")
        val target = File(ctx.getExternalFilesDir(null), "update-${release.version}.apk")
        try {
            download(apkUrl, target)
        } catch (t: Throwable) {
            onStatus("Update download failed")
            return false
        }
        onStatus("Downloaded. Android will ask you to confirm the install.")
        install(ctx, target)
        return true
    }

    private fun download(url: String, target: File) {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 30000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "BadranDownloader")
        }
        conn.inputStream.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        conn.disconnect()
    }

    private fun install(ctx: Context, apk: File) {
        val uri: Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { ctx.startActivity(intent) }
    }
}
