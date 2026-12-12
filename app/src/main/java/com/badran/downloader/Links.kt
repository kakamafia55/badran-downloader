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
    data class Resolution(
        val url: String,
        val loginWall: Boolean = false,
        /** The link this resolution started from, so a target can never outlive its request. */
        val origin: String = ""
    )

    /** Diagnostics sink, set by the engine so every step lands in the log. */
    var log: ((String) -> Unit)? = null

    private val redirectHosts = listOf(
        "vm.tiktok.com", "vt.tiktok.com", "t.tiktok.com",
        "fb.watch", "fb.me", "t.co", "youtu.be", "bit.ly", "tinyurl.com",
        "instagram.com/share", "l.instagram.com", "instagr.am", "ig.me",
        "m.facebook.com", "web.facebook.com", "l.facebook.com", "lm.facebook.com",
        "tiktok.com/t/", "tiktok.com/share",
        "spotify.link", "link.medium.com", "pin.it", "redd.it"
    )

    private const val UA_MOBILE =
        "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Mobile Safari/537.36"

    const val UA_DESKTOP =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Safari/537.36"

    private val UA = UA_MOBILE

    /** A candidate is rejected once per session, not once per 64 KB chunk. */
    private val rejectedSeen = HashSet<String>()

    private val postPatterns = listOf(
        "https://www\\.instagram\\.com/(?:reel|reels|p|tv)/[A-Za-z0-9_-]+",
        "https://(?:www\\.)?tiktok\\.com/@[A-Za-z0-9_.]+/video/[0-9]+",
        "https://(?:www\\.|m\\.|web\\.)?facebook\\.com/[^\"' ]*?/videos?/[0-9]+",
        "https://(?:www\\.|m\\.|web\\.)?facebook\\.com/reel/[0-9]+",
        "https://fb\\.watch/[A-Za-z0-9_-]+",
        "https://(?:www\\.)?tiktok\\.com/t/[A-Za-z0-9]+",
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
        if (!url.startsWith("http")) return Resolution(url, origin = url)
        if (!looksRedirect(url)) return Resolution(url, origin = url)
        log?.invoke("start " + url + " cookie=" + (if (cookie.isNullOrBlank()) "none" else "yes"))
        val raw = follow(url, cookie, timeoutMs) ?: url
        // A redirect that lands on another platform is not this post: keep the shared link.
        val followed = if (raw == url || accept(raw, url) != null) raw else url
        if (!looksRedirect(followed)) {
            log?.invoke("resolved by redirect -> " + followed)
            return Resolution(followed, origin = url)
        }
        val scan = scanPage(followed, cookie, timeoutMs)
        val found = scan.first
        if (found != null) {
            log?.invoke("resolved by page scan -> " + found)
            return Resolution(found, origin = url)
        }
        log?.invoke("page scan found nothing (loginWall=" + scan.second + ")")
        return Resolution(followed, scan.second, origin = url)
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
    private val wallRe =
        Regex("(accounts/login|Log in to Instagram|loginForm|Sign up to see)", RegexOption.IGNORE_CASE)

    /** Pages embed links escaped ("https:\/\/..."), so normalise before looking. */
    private fun normalise(raw: String): String = raw
        .replace("\\/", "/")
        .replace("\\u002F", "/")
        .replace("\\u002f", "/")
        .replace("&amp;", "&")

    /** Every shape a post link hides in: meta tags, absolute urls, json fields, bare paths. */
    private fun hostOf(url: String): String =
        runCatching { java.net.URI(url).host?.lowercase() ?: "" }.getOrDefault("")

    /** Which platform a host belongs to. A link from another family must never be used. */
    private fun familyOf(host: String): String? = when {
        host == "instagram.com" || host.endsWith(".instagram.com") || host == "ig.me" || host.endsWith(".ig.me") -> "instagram"
        host == "facebook.com" || host.endsWith(".facebook.com") || host == "fb.watch" || host == "fb.me" -> "facebook"
        host == "tiktok.com" || host.endsWith(".tiktok.com") -> "tiktok"
        host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be" -> "youtube"
        host == "twitter.com" || host == "x.com" || host.endsWith(".twitter.com") ||
            host.endsWith(".x.com") || host == "t.co" -> "twitter"
        host == "pinterest.com" || host.endsWith(".pinterest.com") || host == "pin.it" -> "pinterest"
        else -> null
    }

    /** Only a link from the same platform as the shared one is allowed through. */
    private fun accept(candidate: String?, source: String): String? {
        if (candidate.isNullOrBlank()) return null
        val sourceFamily = familyOf(hostOf(source))
        val candidateFamily = familyOf(hostOf(candidate))
        if (sourceFamily == null || candidateFamily != sourceFamily) {
            if (rejectedSeen.add(candidate.take(200))) {
                log?.invoke(
                    "rejected " + candidate.take(90) + " (family " + candidateFamily +
                        " vs " + sourceFamily + ")"
                )
            }
            return null
        }
        return candidate
    }

    private fun findLink(text: String, url: String): String? {
        metaPatterns.firstNotNullOfOrNull { pattern ->
            pattern.find(text)?.groupValues?.get(1)?.takeIf { looksLikePost(it) }
        }?.let { accept(it, url) }?.let { return it }

        postPatterns.asSequence()
            .flatMap { pattern -> Regex(pattern).findAll(text).map { it.value } }
            .firstNotNullOfOrNull { accept(it, url) }?.let { return it }

        Regex("url=([^\"'>\\s]+)", RegexOption.IGNORE_CASE)
            .findAll(text)
            .map { it.groupValues[1] }
            .firstNotNullOfOrNull { if (it.startsWith("http")) accept(it, url) else null }
            ?.let { return it }

        Regex("\"shortcode\"\\s*:\\s*\"([A-Za-z0-9_-]{9,14})\"")
            .find(text)?.groupValues?.get(1)
            ?.let { accept("https://www.instagram.com/reel/" + it + "/", url) }?.let { return it }

        Regex("instagram\\.com/(?:reel|reels|p|tv)/([A-Za-z0-9_-]{9,14})")
            .find(text)?.groupValues?.get(1)
            ?.let { accept("https://www.instagram.com/reel/" + it + "/", url) }?.let { return it }

        if (url.contains("instagram")) {
            Regex("\"code\"\\s*:\\s*\"([A-Za-z0-9_-]{9,14})\"")
                .find(text)?.groupValues?.get(1)
                ?.let { accept("https://www.instagram.com/reel/" + it + "/", url) }?.let { return it }
        }

        if (url.contains("facebook")) {
            Regex("\"video_id\"\\s*:\\s*\"([0-9]{6,25})\"").find(text)?.groupValues?.get(1)
                ?.let { accept("https://www.facebook.com/watch/?v=" + it, url) }?.let { return it }
            Regex("facebook\\.com/reel/([0-9]{6,25})").find(text)?.groupValues?.get(1)
                ?.let { accept("https://www.facebook.com/reel/" + it, url) }?.let { return it }
        }

        val tiktokId = Regex("\"id\"\\s*:\\s*\"([0-9]{15,22})\"").find(text)?.groupValues?.get(1)
        if (url.contains("tiktok") && tiktokId != null) {
            return accept("https://www.tiktok.com/@i/video/" + tiktokId, url)
        }
        return null
    }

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
        // Instagram ships the post link deep in a big page: read in chunks and stop on a hit.
        val limit = 3 * 1024 * 1024
        val sb = StringBuilder()
        var found: String? = null
        var wall = false
        conn.inputStream.use { input ->
            val buffer = ByteArray(64 * 1024)
            while (sb.length < limit) {
                val n = input.read(buffer)
                if (n <= 0) break
                sb.append(String(buffer, 0, n, Charsets.UTF_8))
                val window = normalise(sb.substring(maxOf(0, sb.length - 300_000)))
                if (!wall) wall = wallRe.containsMatchIn(window)
                val hit = findLink(window, url)
                if (hit != null) {
                    found = hit
                    break
                }
            }
        }
        conn.disconnect()
        log?.invoke(
            "scan " + status + " ua=" + (if (userAgent == UA_DESKTOP) "desktop" else "mobile") +
                " " + url + " bytes=" + sb.length +
                (if (found != null) " hit " + found else " miss")
        )
        found to wall
    }.getOrElse { null to false }
}
