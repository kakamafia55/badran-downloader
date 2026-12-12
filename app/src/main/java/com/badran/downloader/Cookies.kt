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

    fun save(ctx: Context, host: String, url: String): Boolean =
        save(ctx, host, listOf(url))

    /** Collects the session from every url given, so subdomain cookies are not lost. */
    fun save(ctx: Context, host: String, urls: List<String>): Boolean {
        // Cookies the WebView still holds in memory only reach getCookie after a flush.
        runCatching { CookieManager.getInstance().flush() }
        val jar = LinkedHashMap<String, String>()
        val manager = CookieManager.getInstance()
        urls.distinct().forEach { url ->
            val raw = try {
                manager.getCookie(url)
            } catch (t: Throwable) {
                null
            }
            raw?.split(";")?.forEach { part ->
                val kv = part.trim().split("=", limit = 2)
                if (kv.size == 2 && kv[0].isNotBlank() && kv[1].isNotBlank()) {
                    jar[kv[0]] = kv[1]
                }
            }
        }
        if (jar.isEmpty()) return false

        val lines = mutableListOf("# Netscape HTTP Cookie File")
        jar.forEach { (name, value) ->
            lines += listOf(".$host", "TRUE", "/", "FALSE", "0", name, value).joinToString("\t")
        }
        return try {
            val target = file(ctx, host)
            target.writeText(lines.joinToString("\n"))
            // Owner-only: nothing else on the device can read the session file.
            target.setReadable(false, false)
            target.setReadable(true, true)
            target.setWritable(false, false)
            target.setWritable(true, true)
            true
        } catch (t: Throwable) {
            false
        }
    }

    fun path(ctx: Context, host: String): String? =
        file(ctx, host).takeIf { it.exists() && it.length() > 0 }?.absolutePath

    fun has(ctx: Context, host: String): Boolean = path(ctx, host) != null

    /** The saved session as a Cookie header, so plain HTTP calls see the same content yt-dlp does. */
    fun cookieHeader(ctx: Context, host: String): String? = runCatching {
        val f = file(ctx, host)
        if (!f.exists()) return@runCatching null
        val pairs = f.readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .mapNotNull { line ->
                val parts = line.split("\t")
                if (parts.size >= 7) parts[5] + "=" + parts[6] else null
            }
        if (pairs.isEmpty()) null else pairs.joinToString("; ")
    }.getOrNull()

    /** One diagnostics line: whether a session exists, how big, and whether it looks signed in. */
    fun summary(ctx: Context, host: String): String {
        val f = file(ctx, host)
        if (!f.exists() || f.length() == 0L) return host + ": none"
        val names = runCatching {
            f.readLines().filter { it.isNotBlank() && !it.startsWith("#") }
                .mapNotNull { it.split("\t").getOrNull(5) }
        }.getOrDefault(emptyList())
        val need = requiredKeys(host)
        val signedIn = names.any { it in need }
        val ageHours = ((System.currentTimeMillis() - f.lastModified()) / 3_600_000L)
        return host + ": " + names.size + " cookies, signed-in=" + signedIn + ", age=" + ageHours + "h"
    }

    /** Domain, name and expiry of every saved cookie - never the values. */
    fun dump(ctx: Context, host: String): String {
        val f = file(ctx, host)
        if (!f.exists()) return host + ": no file"
        val head = f.readLines().firstOrNull() ?: ""
        val rows = f.readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .take(24)
            .map { line ->
                val p = line.split("\t")
                if (p.size >= 7) p[0] + "|" + p[5] + "|exp=" + p[4] + "|secure=" + p[3] else "bad-line"
            }
        return host + " header=[" + head + "] " + rows.joinToString(" ; ")
    }

    fun clear(ctx: Context, host: String) {
        file(ctx, host).delete()
    }

    /**
     * Signing out has to leave nothing behind: the saved file goes, and so does the WebView's
     * own copy of the session, otherwise the next sign-in page opens already signed in.
     */
    fun clearSession(ctx: Context, host: String) {
        clear(ctx, host)
        runCatching {
            val manager = CookieManager.getInstance()
            val urls = listOf("https://www.$host/", "https://$host/", "https://m.$host/")
            val names = urls.flatMap { url ->
                (manager.getCookie(url) ?: "").split(";")
                    .map { it.trim().substringBefore("=").trim() }
                    .filter { it.isNotEmpty() }
            }.distinct()
            names.forEach { name ->
                urls.forEach { url ->
                    manager.setCookie(url, name + "=; Max-Age=0; Path=/")
                    manager.setCookie(url, name + "=; Max-Age=0; Path=/; Domain=." + host)
                }
            }
            manager.flush()
        }
    }

    /** Removes every saved platform session. */
    fun clearAll(ctx: Context) {
        listOf("instagram.com", "facebook.com", "tiktok.com").forEach { clearSession(ctx, it) }
    }

    /**
     * A saved file with no real session cookie in it is dead weight on the device.
     * Runs at launch, so an expired or half-written session never stays behind.
     */
    fun pruneInvalid(ctx: Context): List<String> {
        val removed = mutableListOf<String>()
        listOf("instagram.com", "facebook.com", "tiktok.com").forEach { host ->
            val f = file(ctx, host)
            if (f.exists() && !signedIn(ctx, host)) {
                f.delete()
                removed += host
            }
        }
        return removed
    }

    fun hostFor(platform: String): String? = when (platform) {
        "Instagram" -> "instagram.com"
        "Facebook" -> "facebook.com"
        "TikTok" -> "tiktok.com"
        else -> null
    }

    /** Cookie urls worth reading after a sign-in, best first. */
    fun cookieUrls(platform: String): List<String> {
        val host = hostFor(platform) ?: return emptyList()
        val extra = when (platform) {
            "Instagram" -> listOf("https://i.instagram.com/", "https://m.instagram.com/")
            "Facebook" -> listOf("https://m.facebook.com/", "https://web.facebook.com/")
            "TikTok" -> listOf("https://m.tiktok.com/")
            else -> emptyList()
        }
        return listOf("https://www.$host/", "https://www.$host", "https://$host/") + extra
    }

    /**
     * True only when the saved jar actually carries a session cookie. A file that exists but
     * has no sessionid is what makes the app claim "connected" while yt-dlp still hits a wall.
     */
    /** The cookie that actually proves a session, per platform. */
    fun requiredKeys(host: String): List<String> = when {
        host.contains("instagram") -> listOf("sessionid", "sessionid_ss")
        host.contains("facebook") -> listOf("c_user", "xs")
        host.contains("tiktok") -> listOf("sessionid", "sessionid_ss", "sid_tt")
        else -> listOf("sessionid")
    }

    fun cookieNames(ctx: Context, host: String): List<String> = runCatching {
        file(ctx, host).readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .mapNotNull { it.split("\t").getOrNull(5) }
    }.getOrDefault(emptyList())

    fun signedIn(ctx: Context, host: String): Boolean {
        val names = cookieNames(ctx, host)
        if (names.isEmpty()) return false
        return when {
            host.contains("instagram") -> names.contains("sessionid") || names.contains("sessionid_ss")
            // Facebook needs both halves of the session, not just one.
            host.contains("facebook") -> names.contains("c_user") && names.contains("xs")
            host.contains("tiktok") -> names.any { it == "sessionid" || it == "sessionid_ss" || it == "sid_tt" }
            else -> names.contains("sessionid")
        }
    }

    /** Plain words for what is missing, shown next to the account in Settings. */
    fun missingReason(ctx: Context, host: String): String {
        val f = file(ctx, host)
        if (!f.exists() || f.length() == 0L) return "nothing saved yet"
        val names = cookieNames(ctx, host)
        if (names.isEmpty()) return "the saved file is empty"
        val missing = requiredKeys(host).filter { it !in names }
        return names.size.toString() + " cookies saved, missing " +
            (if (missing.isEmpty()) requiredKeys(host).first() else missing.joinToString(" + "))
    }

    fun loginUrl(platform: String): String = when (platform) {
        "Instagram" -> "https://www.instagram.com/accounts/login/"
        "Facebook" -> "https://m.facebook.com/login.php"
        "TikTok" -> "https://www.tiktok.com/login"
        else -> "https://www.instagram.com/accounts/login/"
    }
}
