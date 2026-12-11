package com.badran.downloader

import android.content.Context
import android.webkit.CookieManager
import java.io.File

/**
 * Keeps the session cookies the user creates by signing in on the platform's own page
 * inside a WebView. Nothing leaves the device; the file is only handed to yt-dlp.
 */
object Cookies {

    private fun file(ctx: Context, host: String) = File(ctx.filesDir, "cookies_$host.txt")

    fun save(ctx: Context, host: String, url: String): Boolean {
        val raw = try {
            CookieManager.getInstance().getCookie(url)
        } catch (t: Throwable) {
            null
        } ?: return false
        if (raw.isBlank()) return false

        val lines = mutableListOf("# Netscape HTTP Cookie File")
        raw.split(";").forEach { part ->
            val kv = part.trim().split("=", limit = 2)
            if (kv.size == 2 && kv[0].isNotBlank()) {
                lines += listOf(".$host", "TRUE", "/", "FALSE", "0", kv[0], kv[1]).joinToString("\t")
            }
        }
        return try {
            file(ctx, host).writeText(lines.joinToString("\n"))
            true
        } catch (t: Throwable) {
            false
        }
    }

    fun path(ctx: Context, host: String): String? =
        file(ctx, host).takeIf { it.exists() && it.length() > 0 }?.absolutePath

    fun has(ctx: Context, host: String): Boolean = path(ctx, host) != null

    fun clear(ctx: Context, host: String) {
        file(ctx, host).delete()
    }

    fun hostFor(platform: String): String? = when (platform) {
        "Instagram" -> "instagram.com"
        "Facebook" -> "facebook.com"
        else -> null
    }

    fun loginUrl(platform: String): String = when (platform) {
        "Instagram" -> "https://www.instagram.com/accounts/login/"
        "Facebook" -> "https://m.facebook.com/login.php"
        else -> "https://www.instagram.com/accounts/login/"
    }
}
