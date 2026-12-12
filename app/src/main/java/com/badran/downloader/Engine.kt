package com.badran.downloader

import android.content.Context
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import org.json.JSONObject
import java.io.File

data class MediaFormat(
    val id: String,
    val label: String,
    val ext: String,
    val sizeBytes: Long?,
    val note: String,
    val audioOnly: Boolean
)

data class MediaInfo(
    val url: String,
    val title: String,
    val uploader: String,
    val thumbnail: String?,
    val durationSec: Int,
    val videoFormats: List<MediaFormat>,
    val audioFormats: List<MediaFormat>,
    /** Set when the post is a photo: the largest still image the page offers. */
    val imageUrl: String? = null,
    /** A stream the app can play before downloading, when the site gives one. */
    val previewUrl: String? = null
)

/** A failure with a short human sentence for the screen and the raw log kept for "Details". */
class EngineError(val friendly: String, val detail: String) : Exception(friendly)

object Engine {

    /** The one format a photo post offers. The rest of the app treats it like any other. */
    const val PHOTO = "photo"

    @Volatile
    private var engineReady = false
    private val readyLock = Any()

    /**
     * Unpacks yt-dlp and ffmpeg. Both are slow the first time after an install, so this must
     * only ever run on a background thread; every entry point below calls it.
     */
    fun ensureReady(ctx: Context) {
        if (engineReady) return
        synchronized(readyLock) {
            if (engineReady) return
            val started = System.currentTimeMillis()
            YoutubeDL.getInstance().init(ctx)
            runCatching { FFmpeg.getInstance().init(ctx) }
            engineReady = true
            Diag.write(ctx, "ENGINE", "ready in " + (System.currentTimeMillis() - started) + "ms")
        }
    }

    private fun friendlyMessage(raw: String, platform: String): String {
        val lower = raw.lowercase()
        return when {
            platform == "YouTube" && (
                lower.contains("not a bot") || lower.contains("sign in to confirm") ||
                    lower.contains("too many requests") || lower.contains("http error 403") ||
                    lower.contains("unable to extract")
                ) ->
                "YouTube is asking for verification right now. Try again in a few minutes."

            platform == "TikTok" && (
                lower.contains("impersonate") || lower.contains("403") ||
                    lower.contains("unable to download webpage") || lower.contains("forbidden")
                ) ->
                "TikTok isn't supported right now. The app updates its engine by itself, so try again later."

            lower.contains("cookies") || lower.contains("login required") ||
                lower.contains("rate-limit") || lower.contains("rate limit") ||
                lower.contains("requested content is not available") ||
                lower.contains("empty media response") || lower.contains("unauthorized") ||
                lower.contains("http error 401") || lower.contains("http error 403") ||
                lower.contains("forbidden") || lower.contains("login") ||
                lower.contains("not available in your country") ->
                if (platform == "Instagram" || platform == "Facebook" || platform == "TikTok")
                    "This post needs you signed in. Tap Connect $platform, sign in on the platform's own page, then try again. " +
                        "If it keeps saying this, sign in again from Settings."
                else
                    "This post needs a signed-in session. Connect the platform, then try again."

            lower.contains("age-restricted") || lower.contains("age restricted") ||
                lower.contains("confirm your age") ->
                "This post is age-restricted, so it needs a signed-in account."
            lower.contains("private") -> "This account is private, so it can't be downloaded."
            lower.contains("unsupported url") -> "This link isn't supported yet."
            lower.contains("video unavailable") || lower.contains("has been removed") ->
                "This post is unavailable or was removed."
            lower.contains("http error 404") -> "This post was not found."
            lower.contains("timed out") || lower.contains("timeout") ->
                "The connection timed out. Check your internet and try again."
            lower.contains("unable to download") || lower.contains("network") ->
                "Couldn't reach the platform. Check your internet and try again."
            lower.contains("unsupported") || lower.contains("no video") ->
                "This link isn't a direct video link. Open the post, tap Share then Copy link, and paste that here."
            else ->
                "This link isn't a direct video link. Open the post, tap Share then Copy link, and paste that here."
        }
    }

    private fun AppHolder(): Context = BadranAppHolder.ctx

    private fun cookieOption(url: String, request: YoutubeDLRequest): String? {
        val platform = Repo.platformOf(url)
        val host = Cookies.hostFor(platform) ?: return null
        val path = Cookies.path(BadranAppHolder.ctx, host) ?: return null
        request.addOption("--cookies", path)
        // Instagram ties a session to the client that created it, so the engine sends the
        // same desktop UA the session was made with. Without it the session is refused.
        request.addOption("--add-header", "User-Agent:" + Links.UA_DESKTOP)
        return path
    }

    /** Reads what the link actually offers. Throws EngineError with a human message. */
    fun probe(url: String): MediaInfo {
        runCatching { ensureReady(BadranAppHolder.ctx) }
        val cookieHost = Cookies.hostFor(Repo.platformOf(url))
        val cookie = cookieHost?.let { Cookies.cookieHeader(BadranAppHolder.ctx, it) }
        runCatching {
            if (cookieHost != null) {
                Diag.write(BadranAppHolder.ctx, "COOKIES", Cookies.summary(BadranAppHolder.ctx, cookieHost))
            }
        }
        Links.log = { line -> runCatching { Diag.write(BadranAppHolder.ctx, "LINK", line) } }
        val resolution = Links.resolveDetailed(url, cookie)
        // A target that belongs to a different link is never used: every attempt starts here.
        val target = if (resolution.origin.isEmpty() || resolution.origin == url) resolution.url else url
        runCatching {
            Diag.write(
                AppHolder(),
                "LINK",
                "probe src=" + url.take(120) + " target=" + target.take(120) +
                    " same=" + (target == url)
            )
        }
        // Order: the resolved post link first, then the original share link as the engine sees it.
        val attempts = if (target != url) listOf(target, url) else listOf(url)
        var lastRaw = ""
        attempts.forEachIndexed { index, candidate ->
            try {
                val info = probeOnce(candidate).copy(url = url)
                Diag.write(
                    AppHolder(),
                    "LINK",
                    "probe ok on " + (if (candidate == url) "original" else "resolved") + ": " + candidate
                )
                return info
            } catch (t: Throwable) {
                lastRaw = (t as? EngineError)?.detail ?: t.message ?: "unknown error"
                Diag.write(
                    AppHolder(),
                    "LINK",
                    "probe failed (" + (index + 1) + "/" + attempts.size + ") " +
                        (if (candidate == url) "original" else "resolved") + ": " + lastRaw.take(160)
                )
            }
        }
        // A photo post has no video formats at all: that is not a failure, it is a still image.
        val photo = lastRaw.contains("no video formats", ignoreCase = true) ||
            lastRaw.contains("no formats", ignoreCase = true)
        if (photo) {
            // Instagram's media endpoint answers with a login page, so the app doesn't wait on
            // it: one plain read, then the in-app page, which is the path that works.
            val images = Images.findAll(target, cookie).ifEmpty { Images.findAll(url, cookie) }
            if (images.isNotEmpty()) {
                runCatching {
                    Diag.write(
                        AppHolder(),
                        "LINK",
                        "photo fallback -> " + images.size + " item(s), first=" + images.first().take(120)
                    )
                }
                val formats = images.mapIndexed { i, _ ->
                    MediaFormat(
                        if (images.size == 1) PHOTO else PHOTO + ":" + i,
                        if (images.size == 1) "Photo" else "Photo " + (i + 1),
                        "jpg",
                        null,
                        "image",
                        false
                    )
                }
                return MediaInfo(
                    url = url,
                    title = if (images.size == 1) "Photo" else "Photos (" + images.size + ")",
                    uploader = "",
                    thumbnail = images.first(),
                    durationSec = 0,
                    videoFormats = formats,
                    audioFormats = emptyList(),
                    imageUrl = images.first()
                )
            }
            throw EngineError(
                "This is a photo post. Tap \"Open it in the app\" - the post opens on the " +
                    "platform's own page and the photo is saved from there.",
                lastRaw
            )
        }

        val loginWall = resolution.loginWall
        throw EngineError(
            friendlyMessage(lastRaw, Repo.platformOf(url)) +
                if (loginWall) " Instagram wants a signed-in session for this link." else "",
            lastRaw
        )
    }

    private fun probeOnce(url: String): MediaInfo {
        val request = YoutubeDLRequest(url)
        request.addOption("--no-playlist")
        val probeCookies = cookieOption(url, request)
        runCatching {
            Diag.write(
                AppHolder(),
                "LINK",
                "probe cmd cookies=" + (probeCookies ?: "NONE") +
                    " ua=desktop url=" + url.take(120)
            )
        }
        if (Repo.platformOf(url) == "TikTok") {
            request.addOption("--extractor-args", "tiktok:api_hostname=api22-normal-c-useast2a.tiktokv.com")
        }
        request.addOption("-J")

        val response = try {
            YoutubeDL.getInstance().execute(request)
        } catch (t: Throwable) {
            val raw = t.message ?: "unknown error"
            throw EngineError(friendlyMessage(raw, Repo.platformOf(url)), raw)
        }

        val json = try {
            JSONObject(response.out)
        } catch (t: Throwable) {
            throw EngineError(
                "This link isn't a direct video link. Open the post, tap Share then Copy link, and paste that here.",
                response.err.ifBlank { response.out }
            )
        }

        val title = json.optString("title").ifBlank { "Untitled" }
        val uploader = json.optString("uploader").ifBlank { json.optString("channel") }
        val thumb = json.optString("thumbnail").ifBlank { null }
        val duration = json.optDouble("duration", 0.0).toInt()

        val videos = LinkedHashMap<String, MediaFormat>()
        val audios = LinkedHashMap<String, MediaFormat>()
        val formats = json.optJSONArray("formats")
        if (formats != null) {
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val id = f.optString("format_id")
                if (id.isBlank()) continue
                val ext = f.optString("ext")
                val vcodec = f.optString("vcodec", "none")
                val acodec = f.optString("acodec", "none")
                val height = f.optInt("height", 0)
                val abr = f.optDouble("abr", 0.0)
                val size = when {
                    f.has("filesize") && !f.isNull("filesize") -> f.optLong("filesize")
                    f.has("filesize_approx") && !f.isNull("filesize_approx") -> f.optLong("filesize_approx")
                    else -> null
                }
                val note = f.optString("format_note")
                if (vcodec != "none" && height > 0) {
                    val label = "${height}p"
                    if (!videos.containsKey(label)) {
                        videos[label] = MediaFormat(id, label, ext, size, note, false)
                    }
                } else if (vcodec == "none" && acodec != "none" && abr > 0) {
                    val label = "Audio ${abr.toInt()}k"
                    if (!audios.containsKey(label)) {
                        audios[label] = MediaFormat(id, label, ext, size, note, true)
                    }
                }
            }
        }

        val videoList = videos.values.sortedByDescending { it.label.dropLast(1).toIntOrNull() ?: 0 }
        val audioList = audios.values.sortedByDescending { it.label.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }

        return MediaInfo(
            url = url,
            title = title,
            uploader = uploader,
            thumbnail = thumb,
            durationSec = duration,
            videoFormats = videoList,
            audioFormats = audioList,
            previewUrl = directUrlOf(json)
        )
    }

    data class PlaylistEntry(val url: String, val title: String, val seconds: Int)

    /**
     * Flat listings hand back a bare video id in "url" on YouTube. Turning it into a real
     * address here is what makes the download step work for playlists and search results.
     */
    private fun entryLink(e: JSONObject): String {
        val id = e.optString("id")
        val raw = e.optString("url").ifBlank { id }
        if (raw.isBlank()) return ""
        return when {
            raw.startsWith("http") -> raw
            raw.startsWith("www.youtube.com") -> "https://" + raw
            else -> "https://www.youtube.com/watch?v=" + raw
        }
    }

    /**
     * Lists what a playlist holds without downloading anything: flat-playlist answers in
     * seconds even for hundreds of videos, because it never resolves a single format.
     */
    fun playlist(url: String): List<PlaylistEntry> {
        runCatching { ensureReady(BadranAppHolder.ctx) }
        val request = YoutubeDLRequest(url)
        cookieOption(url, request)
        request.addOption("--flat-playlist")
        request.addOption("--no-warnings")
        request.addOption("-J")
        val response = try {
            YoutubeDL.getInstance().execute(request)
        } catch (t: Throwable) {
            val raw = t.message ?: "unknown error"
            throw EngineError(friendlyMessage(raw, Repo.platformOf(url)), raw)
        }
        val root = try {
            JSONObject(response.out)
        } catch (t: Throwable) {
            throw EngineError("This playlist couldn't be read.", response.err.ifBlank { response.out })
        }
        val entries = root.optJSONArray("entries") ?: return emptyList()
        val out = mutableListOf<PlaylistEntry>()
        for (i in 0 until entries.length()) {
            val e = entries.optJSONObject(i) ?: continue
            val link = entryLink(e)
            if (link.isBlank()) continue
            out.add(
                PlaylistEntry(
                    url = link,
                    title = e.optString("title").ifBlank { "Video " + (i + 1) },
                    seconds = e.optInt("duration", 0)
                )
            )
        }
        runCatching {
            Diag.write(BadranAppHolder.ctx, "PLAYLIST", "entries=" + out.size + " for " + url.take(90))
        }
        return out
    }

    /**
     * Searches YouTube itself and returns what it lists, without resolving a single format:
     * the same flat-playlist answer the playlist screen uses.
     */
    fun search(query: String, limit: Int = 12): List<PlaylistEntry> {
        runCatching { ensureReady(BadranAppHolder.ctx) }
        // The engine's argument channel is ASCII, so an Arabic query typed here would reach
        // it as "?" and match nothing. The words travel inside a percent-encoded search URL.
        val encoded = runCatching {
            java.net.URLEncoder.encode(query, "UTF-8")
        }.getOrDefault(query)
        val target = "https://www.youtube.com/results?search_query=" + encoded
        runCatching { Diag.write(BadranAppHolder.ctx, "SEARCH", "q=" + query + " -> " + target) }
        val request = YoutubeDLRequest(target)
        request.addOption("--flat-playlist")
        request.addOption("--no-warnings")
        request.addOption("-J")
        val response = try {
            YoutubeDL.getInstance().execute(request)
        } catch (t: Throwable) {
            val raw = t.message ?: "unknown error"
            throw EngineError(friendlyMessage(raw, "YouTube"), raw)
        }
        val root = try {
            JSONObject(response.out)
        } catch (t: Throwable) {
            throw EngineError("YouTube didn't answer the search. Try again.", response.err.ifBlank { response.out })
        }
        val entries = root.optJSONArray("entries") ?: return emptyList()
        val out = mutableListOf<PlaylistEntry>()
        for (i in 0 until entries.length()) {
            val e = entries.optJSONObject(i) ?: continue
            val link = entryLink(e)
            if (link.isBlank()) continue
            out.add(
                PlaylistEntry(
                    url = link,
                    title = e.optString("title").ifBlank { "Video " + (i + 1) },
                    seconds = e.optInt("duration", 0)
                )
            )
        }
        return out
    }

    /** The best direct stream address the probe found, for preview and copy-link. */
    private fun directUrlOf(json: JSONObject): String? {
        val top = json.optString("url")
        if (top.isNotBlank()) return top
        val arr = json.optJSONArray("formats") ?: return null
        var best: String? = null
        var bestHeight = -1
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i) ?: continue
            val u = f.optString("url")
            if (u.isBlank()) continue
            if (f.optString("vcodec", "none") == "none") continue
            val h = f.optInt("height", 0)
            if (h >= bestHeight) {
                bestHeight = h
                best = u
            }
        }
        return best
    }

    /** Downloads one item. Returns the finished file. progress is 0..100, eta in seconds. */
    fun download(
        url: String,
        formatId: String?,
        audioOnly: Boolean,
        outDir: File,
        processId: String,
        audioQuality: String = "Best",
        onProgress: (Float, Long) -> Unit
    ): File {
        runCatching { ensureReady(BadranAppHolder.ctx) }
        if (!outDir.exists()) outDir.mkdirs()
        val before = outDir.listFiles()?.map { it.name }?.toSet() ?: emptySet()

        val downloadCookieHost = Cookies.hostFor(Repo.platformOf(url))
        val target = Links.resolve(
            url,
            downloadCookieHost?.let { Cookies.cookieHeader(BadranAppHolder.ctx, it) }
        )
        runCatching {
            if (target != url) Diag.write(BadranAppHolder.ctx, "LINK", "resolved " + url + " -> " + target)
        }

        if (formatId != null && formatId.startsWith(PHOTO)) {
            val index = formatId.substringAfter(':', "0").toIntOrNull() ?: 0
            val photoCookie = downloadCookieHost?.let { Cookies.cookieHeader(BadranAppHolder.ctx, it) }
            val images = Images.findAll(target, photoCookie).ifEmpty { Images.findAll(url, photoCookie) }
            val imageUrl = images.getOrNull(index) ?: images.firstOrNull()
                ?: throw EngineError(
                    "This post has no video, and the photo couldn't be read. Try the link again.",
                    "photo fallback found nothing for " + target
                )
            val out = File(outDir, "badran_photo_" + System.currentTimeMillis() + ".jpg")
            if (!Images.download(imageUrl, out)) {
                throw EngineError(
                    "The photo link expired before it could be saved. Try again.",
                    "photo download failed: " + imageUrl.take(160)
                )
            }
            runCatching { Diag.write(BadranAppHolder.ctx, "LINK", "photo saved " + out.name) }
            onProgress(100f, 0)
            return out
        }

        runCatching {
            if (downloadCookieHost != null) {
                val cookiePath = Cookies.path(BadranAppHolder.ctx, downloadCookieHost)
                Diag.write(
                    BadranAppHolder.ctx,
                    "COOKIES",
                    "download " + Cookies.summary(BadranAppHolder.ctx, downloadCookieHost) +
                        " file=" + (cookiePath ?: "none") +
                        " attached=" + (cookiePath != null) +
                        " :: " + Cookies.dump(BadranAppHolder.ctx, downloadCookieHost)
                )
            }
        }

        // 1080 / 720 / 480 are fixed heights, whatever formats the post happens to offer.
        val preset = formatId?.takeIf { it.startsWith("q:") }?.removePrefix("q:")?.toIntOrNull()

        fun buildRequest(
            id: String?,
            audio: Boolean,
            progressive: Boolean,
            base: String = target
        ): YoutubeDLRequest {
            val request = YoutubeDLRequest(base)
            request.addOption("--no-playlist")
            request.addOption("--no-mtime")
            if (!audio) {
                // Subtitles ride along when the site has them; nothing changes when it doesn't.
                request.addOption("--embed-subs")
                request.addOption("--sub-langs", "ar.*,en.*")
            }
            cookieOption(url, request)
            if (Repo.platformOf(url) == "TikTok") {
                request.addOption(
                    "--extractor-args",
                    "tiktok:api_hostname=api22-normal-c-useast2a.tiktokv.com"
                )
            }
            request.addOption("-o", File(outDir, "%(title).80s.%(ext)s").absolutePath)
            when {
                audio -> {
                    request.addOption("-f", "bestaudio/best")
                    request.addOption("-x")
                    request.addOption("--audio-format", "mp3")
                    val bitrate = when (audioQuality) {
                        "128" -> "128K"
                        "192" -> "192K"
                        "320" -> "320K"
                        else -> "0"
                    }
                    request.addOption("--audio-quality", bitrate)
                }
                preset != null && preset > 0 -> {
                    request.addOption(
                        "-f",
                        "bv*[height<=" + preset + "]+ba/b[height<=" + preset +
                            "][vcodec!=none]/b[vcodec!=none]/b"
                    )
                    request.addOption("--merge-output-format", "mp4")
                    request.addOption("--remux-video", "mp4")
                }
                progressive -> {
                    // One file that already carries both tracks: no merge needed.
                    // vcodec!=none keeps yt-dlp from handing back an audio-only file here.
                    request.addOption(
                        "-f",
                        "b[ext=mp4][vcodec!=none]/b[vcodec!=none][acodec!=none]/b[vcodec!=none]/b"
                    )
                    request.addOption("--merge-output-format", "mp4")
                }
                !id.isNullOrBlank() -> {
                    request.addOption(
                        "-f",
                        "$id+ba[ext=m4a]/$id+ba/$id+bestaudio/b[ext=mp4][vcodec!=none]/b[vcodec!=none]"
                    )
                    request.addOption("--merge-output-format", "mp4")
                    request.addOption("--remux-video", "mp4")
                }
                else -> {
                    request.addOption(
                        "-f",
                        "bv*[vcodec!=none]+ba/b[ext=mp4][vcodec!=none]/b[vcodec!=none]"
                    )
                    request.addOption("--merge-output-format", "mp4")
                    request.addOption("--remux-video", "mp4")
                }
            }
            return request
        }

        fun execute(request: YoutubeDLRequest) {
            YoutubeDL.getInstance().execute(request, processId) { progress, eta, _ ->
                onProgress(progress, eta)
            }
        }

        fun fresh(): List<File> =
            (outDir.listFiles()?.filter { it.isFile && !before.contains(it.name) } ?: emptyList())
                .filterNot {
                    it.name.endsWith(".part") || it.name.endsWith(".ytdl") || it.name.endsWith(".temp")
                }

        fun ofKind(files: List<File>, audio: Boolean): List<File> = files.filter {
            val mime = MediaSaver.mimeOf(it.name)
            if (audio) mime.startsWith("audio/") else mime.startsWith("video/")
        }

        fun runOrThrow(request: YoutubeDLRequest) {
            try {
                execute(request)
            } catch (t: Throwable) {
                val raw = t.message ?: "unknown error"
                throw EngineError(friendlyMessage(raw, Repo.platformOf(url)), raw)
            }
        }

        var usedFallback = false
        try {
            runOrThrow(buildRequest(formatId, audioOnly, false))
        } catch (first: EngineError) {
            if (target == url) throw first
            Diag.write(
                BadranAppHolder.ctx,
                "LINK",
                "download failed on resolved link, retrying the original: " + first.detail.take(160)
            )
            usedFallback = true
            runOrThrow(buildRequest(formatId, audioOnly, false, url))
            Diag.write(BadranAppHolder.ctx, "LINK", "download ok on the original link")
        }

        var files = fresh()
        var videoFiles = ofKind(files, false)
        var audioFiles = ofKind(files, true)

        // Instagram and other DASH sources hand out separate streams. If they are still lying
        // around as two files, the merge did not happen, so ask for a progressive file instead.
        if (!audioOnly && videoFiles.isNotEmpty() && audioFiles.isNotEmpty()) {
            runOrThrow(buildRequest(null, false, true))
            files = fresh()
            videoFiles = ofKind(files, false)
            audioFiles = ofKind(files, true)
        }

        var result: File = if (audioOnly) {
            audioFiles.maxByOrNull { it.length() }
        } else {
            videoFiles.maxByOrNull { it.length() }
        } ?: (files.maxByOrNull { it.length() } ?: throw EngineError(
            if (audioOnly) "The audio track couldn't be saved. Try again."
            else "Nothing came back from this link. Try again, or pick another quality.",
            "no output in " + outDir.absolutePath + ": " + files.joinToString { it.name }
        ))

        // The video-track check is advisory only: when it comes back negative we try one
        // progressive stream, and whatever we end up with is still saved. A download that
        // works is worth more than a strict rule that refuses it.
        if (!audioOnly) {
            val firstCheck = runCatching { MediaCheck.hasVideo(result) }.getOrDefault(true)
            if (!firstCheck) {
                runCatching {
                    Diag.write(
                        BadranAppHolder.ctx,
                        "ENGINE",
                        "no video track detected in " + result.name + " (" + result.length() + "B), trying progressive"
                    )
                }
                val retry = runCatching { runOrThrow(buildRequest(null, false, true)) }
                if (retry.isSuccess) {
                    files = fresh()
                    videoFiles = ofKind(files, false)
                    val better = videoFiles
                        .filter { runCatching { MediaCheck.hasVideo(it) }.getOrDefault(false) }
                        .maxByOrNull { it.length() }
                    if (better != null) result = better
                }
                runCatching {
                    Diag.write(
                        BadranAppHolder.ctx,
                        "ENGINE",
                        "keeping " + result.name + " (" + result.length() + "B) after advisory check"
                    )
                }
            }
            runCatching {
                Diag.write(
                    BadranAppHolder.ctx,
                    "ENGINE",
                    "saved " + result.name + " " + result.length() + "B video=" +
                        runCatching { MediaCheck.hasVideo(result) }.getOrDefault(false)
                )
            }
        }

        // Remove the single-stream leftovers so the folder only holds finished files.
        files.filter { it != result && it.length() <= result.length() }.forEach {
            runCatching { it.delete() }
        }
        return result
    }

    fun updateEngine(): String {
        ensureReady(BadranAppHolder.ctx)
        YoutubeDL.getInstance().updateYoutubeDL(BadranAppHolder.ctx, YoutubeDL.UpdateChannel.STABLE)
        return engineVersion()
    }

    fun engineVersion(): String = try {
        YoutubeDL.getInstance().version(BadranAppHolder.ctx) ?: "unknown"
    } catch (t: Throwable) {
        "unavailable"
    }

    /** True when the bundled engine has never been refreshed on this device. */
    fun needsEngineRefresh(ctx: android.content.Context, maxAgeDays: Long = 3): Boolean {
        val prefs = ctx.getSharedPreferences("badran", 0)
        val last = prefs.getLong("engine_checked_at", 0L)
        val age = System.currentTimeMillis() - last
        return last == 0L || age > maxAgeDays * 24L * 3600L * 1000L
    }

    fun markEngineChecked(ctx: android.content.Context) {
        ctx.getSharedPreferences("badran", 0).edit().putLong("engine_checked_at", System.currentTimeMillis()).apply()
    }
}
