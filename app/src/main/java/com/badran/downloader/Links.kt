package com.badran.downloader

import java.net.HttpURLConnection
import java.net.URL

/**
 * Share sheets hand out redirect links (instagram.com/share/..., vm.tiktok.com/...,
 * fb.watch/..., t.co/...). yt-dlp can't read those, so they are followed to the real
 * post URL first. Everything here is plain HTTP with the saved session cookies - no page
 * is ever opened for the user - and on any failure the original link is returned so the
 * caller can try it as it is.
 */
object Links {

    /** Where a link ended up, and whether the platform answered with a sign-in wall. */
    data class Resolution(val url: String, val loginWall: Boolean = false)

    /** Diagnostics sink, set by the engine so every step lands in the log. */
    var log: ((String) -> Unit)? = null

    private val redirectHosts = listOf(
        "vm.tiktok.com", "vt.tiktok.com", "t.tiktok.com",
        "fb.watch", "fb.me", "t.co", "youtu.be", "bit.ly", "tinyurl.com",
        "instagram.com/share", "l.instagram.com", "instagr.am",
        "spotify.link", "link.medium.com", "pin.it", "redd.it"
    )

    private const val UA_MOBILE =
        "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Mobile Safari/537.36"

    private const val UA_DESKTOP =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Safari/537.36"

    private val UA = UA_MOBILE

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

    fun resolve(url: String, cookie: String? = null, timeoutMs: Int = 8000): String =
        resolveDetailed(url, cookie, timeoutMs).url

    /** Follows the link to its final address. Returns the input unchanged when it can't. */
    fun resolveDetailed(url: String, cookie: String? = null, timeoutMs: Int = 8000): Resolution {
        if (!url.startsWith("http")) return Resolution(url)
        if (!looksRedirect(url)) return Resolution(url)
        log?.invoke("start " + url + " cookie=" + (if (cookie.isNullOrBlank()) "none" else "yes"))
        val followed = follow(url, cookie, timeoutMs) ?: url
        if (!looksRedirect(followed)) {
            log?.invoke("resolved by redirect -> " + followed)
            return Resolution(followed)
        }
        val scan = scanPage(followed, cookie, timeoutMs)
        val found = scan.first
        if (found != null) {
            log?.invoke("resolved by page scan -> " + found)
            return Resolution(found)
        }
        log?.invoke("page scan found nothing (loginWall=" + scan.second + ")")
        return Resolution(followed, scan.second)
    }

    private fun follow(
        url: String,
        cookie: String?,
        timeoutMs: Int,
        userAgent: String = UA_MOBILE
    ): String? = runCatching {
        var current = url
        var hops = 0
        while (hops < 6) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", "text/html,application/xhtml+xml")
                if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
            }
            val code = conn.responseCode
            val location = conn.getHeaderField("Location")
            conn.disconnect()
            log?.invoke("hop " + code + " " + current + (if (location != null) " -> " + location else ""))
            if (code in 300..399 && !location.isNullOrBlank()) {
                current = if (location.startsWith("http")) location else URL(URL(current), location).toString()
                hops++
                continue
            }
            return current
        }
        current
    }.getOrNull()

    /**
     * Reads the page we landed on, first as a phone then as a desktop browser: Instagram
     * answers the two differently. Returns the post address and whether it saw a sign-in wall.
     */
    private fun scanPage(url: String, cookie: String?, timeoutMs: Int): Pair<String?, Boolean> {
        var wall = false
        for (ua in listOf(UA_MOBILE, UA_DESKTOP)) {
            val result = scanOnce(url, cookie, ua, timeoutMs)
            val found = result.first
            if (found != null) return found to result.second
            wall = wall || result.second
        }
        return null to wall
    }

    private fun scanOnce(
        url: String,
        cookie: String?,
        userAgent: String,
        timeoutMs: Int
    ): Pair<String?, Boolean> = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", userAgent)
            setRequestProperty("Accept", "text/html,application/xhtml+xml")
            setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
        }
        val status = conn.responseCode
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
        log?.invoke(
            "scan " + status + " ua=" + (if (userAgent == UA_DESKTOP) "desktop" else "mobile") +
                " " + url + " bytes=" + body.length
        )

        // Pages embed links escaped ("https:\/\/..."), so normalise before looking.
        val text = body
            .replace("\\/", "/")
            .replace("\\u002F", "/")
            .replace("\\u002f", "/")
            .replace("&amp;", "&")

        val wall = Regex("(accounts/login|Log in to Instagram|loginForm|Sign up to see)", RegexOption.IGNORE_CASE)
            .containsMatchIn(text)

        val meta = metaPatterns.firstNotNullOfOrNull { pattern ->
            pattern.find(text)?.groupValues?.get(1)?.takeIf { looksLikePost(it) }
        }
        if (meta != null) return@runCatching meta to wall

        val direct = postPatterns.asSequence()
            .flatMap { pattern -> Regex(pattern).findAll(text).map { it.value } }
            .firstOrNull()
        if (direct != null) return@runCatching direct to wall

        val refresh = Regex("url=([^\"'>\\s]+)", RegexOption.IGNORE_CASE)
            .findAll(text)
            .map { it.groupValues[1] }
            .firstOrNull { it.startsWith("http") && looksLikePost(it) }
        if (refresh != null) return@runCatching refresh to wall

        val code = Regex("\"shortcode\"\\s*:\\s*\"([A-Za-z0-9_-]{9,14})\"")
            .find(text)?.groupValues?.get(1)
        if (code != null) return@runCatching "https://www.instagram.com/reel/" + code + "/" to wall

        val tiktokId = Regex("\"id\"\\s*:\\s*\"([0-9]{15,22})\"")
            .find(text)?.groupValues?.get(1)
        if (url.contains("tiktok") && tiktokId != null) {
            return@runCatching "https://www.tiktok.com/@i/video/" + tiktokId to wall
        }
        null to wall
    }.getOrElse { null to false }
}
