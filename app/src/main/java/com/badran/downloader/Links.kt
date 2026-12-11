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
        "spotify.link", "link.medium.com", "pin.it", "redd.it", "x.gd"
    )

    fun looksRedirect(url: String): Boolean {
        val lower = url.lowercase()
        return redirectHosts.any { lower.contains(it) }
    }

    /** Follows the link to its final address. Returns the input unchanged when it can't. */
    fun resolve(url: String, timeoutMs: Int = 8000): String {
        if (!url.startsWith("http")) return url
        if (!looksRedirect(url)) return url
        val followed = follow(url, "GET", timeoutMs)
        if (followed != null && followed != url && !looksRedirect(followed)) return followed
        return followed ?: url
    }

    private fun follow(url: String, method: String, timeoutMs: Int): String? = runCatching {
        var current = url
        var hops = 0
        while (hops < 6) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                instanceFollowRedirects = false
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) " +
                        "Chrome/124.0 Mobile Safari/537.36"
                )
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

    /** True when the address points at a single post we can hand to the engine. */
    fun looksLikePost(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("/reel/") || lower.contains("/reels/") || lower.contains("/p/") ||
            lower.contains("/tv/") || lower.contains("/video/") || lower.contains("/status/") ||
            lower.contains("/watch") || lower.contains("v=") || lower.contains("/share/video/")
    }
}
