package com.badran.downloader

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
    val audioFormats: List<MediaFormat>
)

object Engine {

    /** Reads what the link actually offers. Throws on unsupported or blocked links. */
    fun probe(url: String): MediaInfo {
        val request = YoutubeDLRequest(url)
        request.addOption("--no-playlist")
        request.addOption("-J")
        val response = YoutubeDL.getInstance().execute(request)
        val json = JSONObject(response.out)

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

        return MediaInfo(url, title, uploader, thumb, duration, videoList, audioList)
    }

    /**
     * Downloads one item. Returns the finished file.
     * progress is 0..100, eta in seconds.
     */
    fun download(
        url: String,
        formatId: String?,
        audioOnly: Boolean,
        outDir: File,
        processId: String,
        onProgress: (Float, Long) -> Unit
    ): File {
        if (!outDir.exists()) outDir.mkdirs()
        val before = outDir.listFiles()?.map { it.name }?.toSet() ?: emptySet()

        val request = YoutubeDLRequest(url)
        request.addOption("--no-playlist")
        request.addOption("--no-mtime")
        request.addOption("-o", File(outDir, "%(title).80s.%(ext)s").absolutePath)
        if (audioOnly) {
            request.addOption("-f", "bestaudio/best")
            request.addOption("-x")
            request.addOption("--audio-format", "mp3")
            request.addOption("--audio-quality", "0")
        } else if (!formatId.isNullOrBlank()) {
            request.addOption("-f", "$formatId+bestaudio/$formatId")
            request.addOption("--merge-output-format", "mp4")
        } else {
            request.addOption("-f", "bv*+ba/b")
            request.addOption("--merge-output-format", "mp4")
        }

        YoutubeDL.getInstance().execute(request, processId) { progress, eta, _ ->
            onProgress(progress, eta)
        }

        val fresh = outDir.listFiles()?.filter { it.isFile && !before.contains(it.name) } ?: emptyList()
        return fresh.maxByOrNull { it.lastModified() }
            ?: outDir.listFiles()?.filter { it.isFile }?.maxByOrNull { it.lastModified() }
            ?: throw IllegalStateException("Download finished but no file was written")
    }

    fun updateEngine(): String {
        YoutubeDL.getInstance().updateYoutubeDL(BadranAppHolder.ctx, YoutubeDL.UpdateChannel.STABLE)
        return YoutubeDL.getInstance().version(BadranAppHolder.ctx) ?: "updated"
    }

    fun engineVersion(): String = try {
        YoutubeDL.getInstance().version(BadranAppHolder.ctx) ?: "unknown"
    } catch (t: Throwable) {
        "unavailable"
    }
}
