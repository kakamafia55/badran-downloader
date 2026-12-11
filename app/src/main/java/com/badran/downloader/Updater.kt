package com.badran.downloader

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Checks the GitHub release feed for a newer build, downloads the APK when the user taps
 * Update, and hands it to Android's package installer. The install itself always needs the
 * user's tap on the system confirmation dialog - there is no silent install path on Android.
 */
object Updater {

    private const val REPO = "kakamafia55/badran-downloader"
    private const val API = "https://api.github.com/repos/$REPO/releases/latest"

    data class Release(val version: String, val apkUrl: String, val sizeBytes: Long)

    /** Live state of the update download, so the screen and the service agree. */
    object state {
        val phase = MutableStateFlow("idle")
        val percent = MutableStateFlow(0)
        val readBytes = MutableStateFlow(0L)
        val totalBytes = MutableStateFlow(0L)

        fun reset() {
            phase.value = "idle"
            percent.value = 0
            readBytes.value = 0L
            totalBytes.value = 0L
        }
    }

    /** Picks the asset that matches this phone's CPU, so the download is half the size. */
    private fun pickAsset(assets: JSONArray): JSONObject? {
        val abis = android.os.Build.SUPPORTED_ABIS.joinToString(" ")
        val wants64 = abis.contains("arm64")
        var fallback: JSONObject? = null
        for (i in 0 until assets.length()) {
            val a = assets.optJSONObject(i) ?: continue
            val name = a.optString("name").lowercase()
            if (!name.endsWith(".apk")) continue
            val is64 = name.contains("arm64")
            val is32 = name.contains("arm32") || name.contains("armeabi")
            if (wants64 && is64) return a
            if (!wants64 && is32) return a
            if (fallback == null) fallback = a
        }
        return fallback
    }

    fun installedVersion(ctx: Context): String = runCatching {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "0"
    }.getOrDefault("0")

    private fun latest(): Release? {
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
            val assets = json.optJSONArray("assets") ?: return null
            val apk = pickAsset(assets) ?: return null
            Release(tag, apk.optString("browser_download_url"), apk.optLong("size"))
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

    /** Returns the newer release, or null when the installed build is current. */
    fun availableUpdate(ctx: Context): Release? {
        val release = latest() ?: return null
        if (release.apkUrl.isBlank()) return null
        return if (isNewer(release.version, installedVersion(ctx))) release else null
    }

    fun download(apkUrl: String, target: File, onProgress: (Int, Long, Long) -> Unit) {
        var existing = if (target.exists()) target.length() else 0L

        fun open(rangeFrom: Long): HttpURLConnection =
            (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20000
                readTimeout = 30000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "BadranDownloader")
                if (rangeFrom > 0) setRequestProperty("Range", "bytes=" + rangeFrom + "-")
            }

        var conn = open(existing)
        if (existing > 0 && conn.responseCode == HttpURLConnection.HTTP_OK) {
            // The server ignored the range, so start the file over.
            conn.disconnect()
            target.delete()
            existing = 0L
            conn = open(0L)
        }
        val resumed = conn.responseCode == HttpURLConnection.HTTP_PARTIAL
        val total = if (resumed) existing + conn.contentLength else conn.contentLength.toLong()
        var read = existing
        conn.inputStream.use { input ->
            java.io.FileOutputStream(target, resumed).use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n <= 0) break
                    output.write(buffer, 0, n)
                    read += n
                    onProgress(if (total > 0) ((read * 100) / total).toInt() else 0, read, total)
                }
            }
        }
        conn.disconnect()
        onProgress(100, read, total)
    }

    fun installApk(ctx: Context, apk: File) {
        val uri: Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { ctx.startActivity(intent) }
    }

    fun targetFile(ctx: Context, version: String): File {
        val dir = File(ctx.getExternalFilesDir(null), "updates")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "update-$version.apk")
    }
}
