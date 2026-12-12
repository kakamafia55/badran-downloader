package com.badran.downloader

import java.net.HttpURLConnection
import java.net.URL

/**
 * A post that is a photo has no video formats at all, so the engine reports nothing to
 * download. This reads the same page over plain HTTP (with the saved session when there is
 * one) and keeps the largest still image it offers. No page is opened for the user.
 */
object Images {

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

    /** The best image address the page carries, or null when there is none. */
    fun find(url: String, cookie: String?, timeoutMs: Int = 12000): String? {
        val html = fetch(url, cookie, timeoutMs) ?: return null
        return best(html)
    }

    private fun fetch(url: String, cookie: String?, timeoutMs: Int): String? = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", Links.UA_DESKTOP)
            setRequestProperty("Accept", "text/html,application/xhtml+xml")
            setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
        }
        val status = conn.responseCode
        val text = if (status in 200..299) {
            conn.inputStream.use { input ->
                val buffer = ByteArray(64 * 1024)
                val sb = StringBuilder()
                val limit = 4 * 1024 * 1024
                while (sb.length < limit) {
                    val n = input.read(buffer)
                    if (n <= 0) break
                    sb.append(String(buffer, 0, n, Charsets.UTF_8))
                }
                sb.toString()
            }
        } else {
            ""
        }
        conn.disconnect()
        Diag.write(BadranAppHolder.ctx, "IMAGE", "page " + status + " bytes=" + text.length)
        text.ifBlank { null }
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
