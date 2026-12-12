package com.badran.downloader

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * A post that is a photo has no video formats at all, so the engine reports nothing to
 * download. Instagram's own media endpoint answers with the saved session and the post's
 * media id, and that response carries the image addresses (and the video ones).
 */
object Images {

    private const val APP_ID = "936619743392459"
    private const val ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    private val ogImage = Regex(
        "<meta[^>]+(?:property|name)=[\"']og:image[\"'][^>]*content=[\"']([^\"']+)[\"']",
        RegexOption.IGNORE_CASE
    )
    private val displayUrl = Regex("\"display_url\"\\s*:\\s*\"([^\"]+)\"")
    private val candidateBlock = Regex(
        "\"image_versions2\"\\s*:\\s*\\{.*?\"candidates\"\\s*:\\s*\\[(.*?)\\]",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val anyUrl = Regex("\"url\"\\s*:\\s*\"(https:[^\"]+?)\"")

    /** The shortcode yt-dlp already worked out for this link, taken from its own message. */
    fun shortcodeFrom(detail: String): String? =
        Regex("\\[Instagram\\]\\s+([A-Za-z0-9_-]{5,20})").find(detail)?.groupValues?.get(1)

    /** Every image the post offers, best first. Empty when the post has none. */
    fun findAll(url: String, cookie: String?, timeoutMs: Int = 12000, code: String? = null): List<String> {
        if (code != null) {
            for (api in apiUrls(code)) {
                val body = fetch(api, cookie, timeoutMs, appId = true)
                if (body == null) {
                    runCatching { Diag.write(BadranAppHolder.ctx, "IMAGE", "api empty " + api) }
                    continue
                }
                val fromJson = fromJson(body)
                runCatching {
                    Diag.write(
                        BadranAppHolder.ctx,
                        "IMAGE",
                        "api " + (if (fromJson.isNotEmpty()) "hit " + fromJson.size else "no media") +
                            " bytes=" + body.length + " " + body.take(80).replace("\n", " ")
                    )
                }
                if (fromJson.isNotEmpty()) return fromJson
            }
        }
        val html = fetch(url, cookie, timeoutMs)
        val single = html?.let { best(it) }
        runCatching {
            Diag.write(
                BadranAppHolder.ctx,
                "IMAGE",
                "page " + (if (single != null) "hit" else "no candidate") +
                    " len=" + (html?.length ?: 0) + " code=" + (code ?: "none")
            )
        }
        return listOfNotNull(single)
    }

    fun find(url: String, cookie: String?, timeoutMs: Int = 12000, code: String? = null): String? =
        findAll(url, cookie, timeoutMs, code).firstOrNull()

    private fun apiUrls(code: String): List<String> {
        val id = mediaId(code)
        val base = listOf("https://www.instagram.com/p/" + code + "/?__a=1&__d=dis")
        if (id.isBlank()) return base
        return listOf(
            "https://www.instagram.com/api/v1/media/$id/info/",
            "https://i.instagram.com/api/v1/media/$id/info/"
        ) + base
    }

    /** A shortcode is the media id written in base 64 with Instagram's own alphabet. */
    private fun mediaId(code: String): String {
        var id = java.math.BigInteger.ZERO
        val base = java.math.BigInteger.valueOf(64)
        for (c in code) {
            val v = ALPHABET.indexOf(c)
            if (v < 0) return ""
            id = id.multiply(base).add(java.math.BigInteger.valueOf(v.toLong()))
        }
        return id.toString()
    }

    /**
     * Reads the endpoint's JSON: one item, or several when the post is a carousel.
     * A video item answers with video_versions, a photo with image_versions2.
     */
    private fun fromJson(body: String): List<String> {
        val out = mutableListOf<String>()
        runCatching {
            val root = JSONObject(body)
            val items = root.optJSONArray("items") ?: return@runCatching
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val carousel = item.optJSONArray("carousel_media")
                if (carousel != null) {
                    for (c in 0 until carousel.length()) {
                        carousel.optJSONObject(c)?.let { addOne(it, out) }
                    }
                } else {
                    addOne(item, out)
                }
            }
        }
        if (out.isNotEmpty()) return out
        // Older shape: the candidates sit deeper but the same regex still finds them.
        return best(body)?.let { listOf(it) } ?: emptyList()
    }

    private fun addOne(item: JSONObject, out: MutableList<String>) {
        val versions = item.optJSONObject("image_versions2")?.optJSONArray("candidates")
        if (versions != null && versions.length() > 0) {
            // Ordered small to large: the last one is the largest.
            val best = versions.optJSONObject(versions.length() - 1)?.optString("url").orEmpty()
            if (best.isNotBlank()) {
                out.add(best)
                return
            }
        }
        val videos = item.optJSONArray("video_versions")
        if (videos != null && videos.length() > 0) {
            val url = videos.optJSONObject(0)?.optString("url").orEmpty()
            if (url.isNotBlank()) out.add(url)
        }
    }

    private fun fetch(
        url: String,
        cookie: String?,
        timeoutMs: Int,
        appId: Boolean = false
    ): String? = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", Links.UA_DESKTOP)
            setRequestProperty("Accept", "text/html,application/xhtml+xml,application/json")
            setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            setRequestProperty("Referer", "https://www.instagram.com/")
            if (appId) setRequestProperty("X-IG-App-ID", APP_ID)
            if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
        }
        val status = conn.responseCode
        val text = runCatching {
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            stream?.use { input ->
                val buffer = ByteArray(64 * 1024)
                val sb = StringBuilder()
                val limit = 4 * 1024 * 1024
                while (sb.length < limit) {
                    val n = input.read(buffer)
                    if (n <= 0) break
                    sb.append(String(buffer, 0, n, Charsets.UTF_8))
                }
                sb.toString()
            } ?: ""
        }.getOrDefault("")
        conn.disconnect()
        runCatching {
            Diag.write(
                BadranAppHolder.ctx,
                "IMAGE",
                "http " + status + " bytes=" + text.length + " " + url.take(90)
            )
        }
        if (status in 200..299 && text.isNotBlank()) text else null
    }.getOrNull()

    /** Largest first: the version list is ordered small to large, so its last entry wins. */
    private fun best(html: String): String? {
        val fromVersions = runCatching {
            val block = candidateBlock.find(html)?.groupValues?.get(1) ?: return@runCatching null
            anyUrl.findAll(block).map { clean(it.groupValues[1]) }.lastOrNull()
        }.getOrNull()
        if (fromVersions != null) return fromVersions

        val display = displayUrl.find(html)?.groupValues?.get(1)?.let { clean(it) }
        if (display != null) return display

        return ogImage.find(html)?.groupValues?.get(1)?.let { clean(it) }
    }

    /** Pages embed the address escaped, and keep the & escaped as well. */
    private fun clean(raw: String): String = raw
        .replace("\\/", "/")
        .replace("\\u0026", "&")
        .replace("&amp;", "&")

    /** Saves one image address to a file, streaming so nothing is held in memory. */
    fun download(imageUrl: String, target: java.io.File, timeoutMs: Int = 30000): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", Links.UA_DESKTOP)
                setRequestProperty("Referer", "https://www.instagram.com/")
            }
            if (conn.responseCode !in 200..299) return false
            conn.inputStream.use { input ->
                target.outputStream().use { out -> input.copyTo(out, 64 * 1024) }
            }
            target.length() > 0
        } catch (t: Throwable) {
            false
        } finally {
            runCatching { conn?.disconnect() }
        }
    }
}
