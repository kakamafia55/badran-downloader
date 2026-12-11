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
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0 Mobile Safari/537.36"

    private val postPatterns = listOf(
        "https://www\\.instagram\\.com/(?:reel|reels|p|tv)/[A-Za-z0-9_-]+",
        "https://(?:www\\.)?tiktok\\.com/@[A-Za-z0-9_.]+/video/[0-9]+",
        "https://(?:www\\.|m\\.)?facebook\\.com/[^\"' ]*?/videos?/[0-9]+",
        "https://(?:www\\.)?youtube\\.com/watch\\?v=[A-Za-z0-9_-]+",
        "https://(?:www\\.)?youtu\\.be/[A-Za-z0-9_-]+"
    )

    fun looksRedirect(url: String): Boolean {
        val lower = url.lowercase()
        return redirectHosts.any { lower.contains(it) }
    }

    /** Follows the link to its final address. Returns the input unchanged when it can't. */
    fun resolve(url: String, timeoutMs: Int = 8000): String {
        if (!url.startsWith("http")) return url
        if (!looksRedirect(url)) return url
        val followed = follow(url, timeoutMs) ?: url
        if (!looksRedirect(followed)) return followed
        // Instagram and TikTok often answer with a page that carries the real post address
        // instead of a redirect header, so read the page and look for it.
        return scanPage(followed, timeoutMs) ?: followed
    }

    private fun follow(url: String, timeoutMs: Int): String? = runCatching {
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
    private fun scanPage(url: String, timeoutMs: Int): String? = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "text/html,application/xhtml+xml")
        }
        val body = conn.inputStream.use { input ->
            val buffer = ByteArray(96 * 1024)
            var total = 0
            while (total < buffer.size) {
                val n = input.read(buffer, total, buffer.size - total)
                if (n <= 0) break
                total += n
            }
            String(buffer, 0, total, Charsets.UTF_8)
        }
        conn.disconnect()
        val direct = postPatterns.asSequence()
            .flatMap { pattern -> Regex(pattern).findAll(body).map { it.value } }
            .firstOrNull()
        if (direct != null) return@runCatching direct.replace("\\/", "/")
        val refresh = Regex("url=([^\"'>\\s]+)", RegexOption.IGNORE_CASE)
            .findAll(body)
            .map { it.groupValues[1] }
            .firstOrNull { it.startsWith("http") }
        refresh?.replace("\\/", "/")?.replace("&amp;", "&")
    }.getOrNull()
}
