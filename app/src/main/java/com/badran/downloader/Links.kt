package com.badran.downloader

import java.net.HttpURLConnection
import java.net.URL

/**
 * Share sheets hand out redirect links (instagram.com/share/..., vm.tiktok.com/...,
 * fb.watch/..., t.co/...). yt-dlp can't read those, so they are followed to the real
 * post URL first. Everything here is best effort: on any failure the original link is
 * returned and the caller tries that instead.
 */
object Links {

    private val redirectHosts = listOf(
        "vm.tiktok.com", "vt.tiktok.com", "t.tiktok.com",
        "fb.watch", "fb.me", "t.co", "youtu.be", "bit.ly", "tinyurl.com",
        "instagram.com/share", "l.instagram.com", "instagr.am",
        "spotify.link", "link.medium.com", "pin.it", "redd.it"
    )

    private const val UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Mobile Safari/537.36"

    private val postPatterns = listOf(
        "https://www\\.instagram\\.com/(?:reel|reels|p|tv)/[A-Za-z0-9_-]+",
        "https://(?:www\\.)?tiktok\\.com/@[A-Za-z0-9_.]+/video/[0-9]+",
        "https://(?:www\\.|m\\.)?facebook\\.com/[^\"' ]*?/videos?/[0-9]+",
        "https://(?:www\\.)?youtube\\.com/watch\\?v=[A-Za-z0-9_-]+",
        "https://(?:www\\.)?youtu\\.be/[A-Za-z0-9_-]+"
    )

    private val metaPatterns = listOf(
        Regex("og:url\"\\s+content=\"([^\"]+)\""),
        Regex("content=\"([^\"]+)\"\\s+property=\"og:url\""),
        Regex("rel=\"canonical\"\\s+href=\"([^\"]+)\""),
        Regex("href=\"([^\"]+)\"\\s+rel=\"canonical\"")
    )

    fun looksRedirect(url: String): Boolean {
        val lower = url.lowercase()
        return redirectHosts.any { lower.contains(it) }
    }

    /** True when the address points at a single post we can hand to the engine. */
    fun looksLikePost(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("/reel/") || lower.contains("/reels/") || lower.contains("/p/") ||
            lower.contains("/tv/") || lower.contains("/video/") || lower.contains("/status/") ||
            lower.contains("/watch") || lower.contains("v=") || lower.contains("/share/video/")
    }

    /** Follows the link to its final address. Returns the input unchanged when it can't. */
    fun resolve(url: String, cookie: String? = null, timeoutMs: Int = 8000): String {
        if (!url.startsWith("http")) return url
        if (!looksRedirect(url)) return url
        val followed = follow(url, cookie, timeoutMs) ?: url
        if (!looksRedirect(followed)) return followed
        // Instagram and TikTok often answer with a page that carries the real post address
        // instead of a redirect header, so read the page and look for it.
        return scanPage(followed, cookie, timeoutMs) ?: followed
    }

    private fun follow(url: String, cookie: String?, timeoutMs: Int): String? = runCatching {
        var current = url
        var hops = 0
        while (hops < 6) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("User-Agent", UA)
                setRequestProperty("Accept", "text/html,application/xhtml+xml")
                if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
            }
            val code = conn.responseCode
            val location = conn.getHeaderField("Location")
            conn.disconnect()
            if (code in 300..399 && !location.isNullOrBlank()) {
                current = if (location.startsWith("http")) location else URL(URL(current), location).toString()
                hops++
                continue
            }
            return current
        }
        current
    }.getOrNull()

    /** Pulls the real post address out of the page we landed on. */
    private fun scanPage(url: String, cookie: String?, timeoutMs: Int): String? = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "text/html,application/xhtml+xml")
            setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
        }
        val body = conn.inputStream.use { input ->
            val buffer = ByteArray(192 * 1024)
            var total = 0
            while (total < buffer.size) {
                val n = input.read(buffer, total, buffer.size - total)
                if (n <= 0) break
                total += n
            }
            String(buffer, 0, total, Charsets.UTF_8)
        }
        conn.disconnect()

        // Pages embed links escaped ("https:\/\/..."), so normalise before looking.
        val text = body
            .replace("\\/", "/")
            .replace("\\u002F", "/")
            .replace("\\u002f", "/")
            .replace("&amp;", "&")

        val meta = metaPatterns.firstNotNullOfOrNull { pattern ->
            pattern.find(text)?.groupValues?.get(1)?.takeIf { looksLikePost(it) }
        }
        if (meta != null) return@runCatching meta

        val direct = postPatterns.asSequence()
            .flatMap { pattern -> Regex(pattern).findAll(text).map { it.value } }
            .firstOrNull()
        if (direct != null) return@runCatching direct

        val refresh = Regex("url=([^\"'>\\s]+)", RegexOption.IGNORE_CASE)
            .findAll(text)
            .map { it.groupValues[1] }
            .firstOrNull { it.startsWith("http") && looksLikePost(it) }
        if (refresh != null) return@runCatching refresh

        // Instagram share pages often carry only the post shortcode.
        val code = Regex("\"shortcode\"\\s*:\\s*\"([A-Za-z0-9_-]{9,14})\"")
            .find(text)?.groupValues?.get(1)
        if (code != null) return@runCatching "https://www.instagram.com/reel/" + code + "/"

        val tiktokId = Regex("\"id\"\\s*:\\s*\"([0-9]{15,22})\"")
            .find(text)?.groupValues?.get(1)
        if (url.contains("tiktok") && tiktokId != null) {
            return@runCatching "https://www.tiktok.com/@i/video/" + tiktokId
        }
        null
    }.getOrNull()
}
