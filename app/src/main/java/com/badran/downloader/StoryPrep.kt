package com.badran.downloader

import android.content.Context
import android.media.MediaMetadataRetriever
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit

/**
 * Instagram and Facebook stories only take MP4 with H.264 video and AAC audio. A download can be
 * webm/vp9 or mkv, and those hand-offs hang on the other side with no feedback, so the file is
 * checked first and converted to a temporary MP4 when it does not fit.
 */
object StoryPrep {

    /** Instagram stories stop at 60 seconds; longer videos are refused instead of hanging. */
    const val MAX_STORY_MS = 60_000L

    class Prepared(
        val file: File?,
        val original: Boolean,
        val error: String?
    )

    fun prepare(ctx: Context, path: String?, title: String): Prepared {
        val src = path?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
            ?: return Prepared(null, false, "The file is missing.")

        val duration = durationMs(src)
        if (duration > MAX_STORY_MS) {
            Diag.write(ctx, "STORY", "too long " + duration + "ms")
            val secs = (duration / 1000).toInt()
            return Prepared(
                null,
                false,
                "This video is " + secs + " seconds long. Instagram stories take 60 seconds at most."
            )
        }

        val (video, audio) = codecs(src)
        Diag.write(ctx, "STORY", src.name + " v=" + video + " a=" + audio + " dur=" + duration + "ms")
        if ((video == "avc1" || video == "avc3") && (audio == null || audio == "mp4a")) {
            return Prepared(src, true, null)
        }

        val out = tempFile(ctx)
        return if (transcode(ctx, src, out) && out.exists() && out.length() > 0L) {
            Diag.write(ctx, "STORY", "converted " + src.name + " -> " + out.length() + " bytes")
            Prepared(out, false, null)
        } else {
            runCatching { out.delete() }
            Prepared(null, false, "Could not prepare this video for a story.")
        }
    }

    /** Removes leftovers from earlier shares. Cheap, called before every conversion. */
    fun sweep(ctx: Context) {
        runCatching {
            val dir = File(ctx.cacheDir, "story")
            val cutoff = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(2)
            dir.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
        }
    }

    private fun tempFile(ctx: Context): File {
        sweep(ctx)
        val dir = File(ctx.cacheDir, "story")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "story-" + System.currentTimeMillis() + ".mp4")
    }

    private fun durationMs(f: File): Long = runCatching {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(f.absolutePath)
            r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } finally {
            runCatching { r.release() }
        }
    }.getOrDefault(0L)

    /** Video and audio sample formats of an MP4 file, or nulls when it is not an MP4 at all. */
    private fun codecs(f: File): Pair<String?, String?> {
        val formats = mutableListOf<String>()
        runCatching {
            RandomAccessFile(f, "r").use { raf ->
                val head = ByteArray(8)
                if (raf.length() < 8) return@use
                raf.readFully(head)
                val brand = String(head, 4, 4, Charsets.ISO_8859_1)
                if (brand != "ftyp") return@use
                walk(raf, 0L, raf.length(), 0, formats)
            }
        }
        var video: String? = null
        var audio: String? = null
        for (code in formats) {
            when (code) {
                "avc1", "avc3", "hvc1", "hev1", "vp09", "av01" -> if (video == null) video = code
                "mp4a", "ac-3", "ec-3", "Opus", "opus" -> if (audio == null) audio = code
            }
        }
        return video to audio
    }

    private fun walk(raf: RandomAccessFile, start: Long, end: Long, depth: Int, out: MutableList<String>) {
        if (depth > 8 || end - start < 8) return
        var pos = start
        while (pos + 8 <= end) {
            raf.seek(pos)
            val size = readInt(raf)
            val type = readType(raf)
            var boxSize = size.toLong()
            if (boxSize == 1L) {
                boxSize = raf.readLong()
            } else if (boxSize == 0L) {
                boxSize = end - pos
            }
            if (boxSize < 8 || pos + boxSize > end) return
            when (type) {
                "moov", "trak", "mdia", "minf", "stbl" ->
                    walk(raf, pos + 8, pos + boxSize, depth + 1, out)
                "stsd" -> readStsd(raf, pos + 16, pos + boxSize, out)
            }
            pos += boxSize
        }
    }

    private fun readStsd(raf: RandomAccessFile, start: Long, end: Long, out: MutableList<String>) {
        var pos = start
        var guard = 0
        while (pos + 8 <= end && guard < 16) {
            raf.seek(pos)
            val size = readInt(raf)
            if (size < 8) return
            out.add(readType(raf))
            pos += size.toLong()
            guard++
        }
    }

    private fun readInt(raf: RandomAccessFile): Int =
        (raf.read() shl 24) or (raf.read() shl 16) or (raf.read() shl 8) or raf.read()

    private fun readType(raf: RandomAccessFile): String {
        val b = ByteArray(4)
        raf.readFully(b)
        return String(b, Charsets.ISO_8859_1)
    }

    /** The ffmpeg binary that ships inside the engine, unpacked on first use. */
    private fun ffmpeg(ctx: Context): File? = runCatching {
        Engine.ensureReady(ctx)
        val dir = File(ctx.noBackupFilesDir, "youtubedl-android/packages/ffmpeg")
        dir.walkTopDown().firstOrNull { it.isFile && it.name == "ffmpeg" }?.also {
            it.setExecutable(true, false)
        }
    }.getOrNull()

    private fun transcode(ctx: Context, src: File, out: File): Boolean {
        val bin = ffmpeg(ctx) ?: run {
            Diag.write(ctx, "STORY", "no ffmpeg binary")
            return false
        }
        val cmd = listOf(
            bin.absolutePath,
            "-y",
            "-i", src.absolutePath,
            "-c:v", "libx264",
            "-preset", "veryfast",
            "-crf", "23",
            "-pix_fmt", "yuv420p",
            "-vf", "scale=min(1080\\,iw):-2",
            "-c:a", "aac",
            "-b:a", "128k",
            "-ar", "44100",
            "-movflags", "+faststart",
            out.absolutePath
        )
        return runCatching {
            val p = ProcessBuilder(cmd).redirectErrorStream(true).start()
            val log = StringBuilder()
            val pump = Thread {
                runCatching {
                    p.inputStream.bufferedReader().forEachLine {
                        if (log.length < 12000) log.append(it).append('\n')
                    }
                }
            }
            pump.start()
            val done = p.waitFor(240, TimeUnit.SECONDS)
            if (!done) {
                runCatching { p.destroyForcibly() }
                pump.join(2000)
                Diag.write(ctx, "STORY", "ffmpeg timeout")
                return false
            }
            pump.join(2000)
            val code = p.exitValue()
            Diag.write(
                ctx, "STORY",
                "ffmpeg exit=" + code + " " + log.takeLast(400).toString().replace("\n", " | ")
            )
            code == 0
        }.getOrDefault(false)
    }
}
