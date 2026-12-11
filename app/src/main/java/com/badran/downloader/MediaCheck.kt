package com.badran.downloader

import java.io.File
import java.io.RandomAccessFile

/**
 * Checks whether a finished file really carries a video track. A video download that ends up
 * holding only audio is what made WhatsApp refuse the file ("something is wrong with this
 * file"), so nothing is published or shared as video until this says yes.
 */
object MediaCheck {

    /**
     * The only hard rule: the file must exist and hold data. Everything else is advisory,
     * because a parser miss must never turn a working download into a failure.
     */
    fun looksSaved(file: File): Boolean = runCatching {
        file.exists() && file.length() > 0L
    }.getOrDefault(false)

    fun isMediaFile(file: File): Boolean =
        file.extension.lowercase() in setOf(
            "mp4", "m4v", "mov", "3gp", "webm", "mkv", "mp3", "m4a", "opus", "ogg", "wav"
        )

    fun hasVideo(file: File): Boolean = runCatching {
        if (!file.exists() || file.length() < 128) return false
        when (file.extension.lowercase()) {
            "mp4", "m4v", "mov", "3gp" -> hasMp4Video(file)
            "webm", "mkv" -> hasWebmVideo(file)
            else -> false
        }
    }.getOrDefault(false)

    /** An MP4 carries a handler box per track; "vide" means there is a real video track. */
    private fun hasMp4Video(file: File): Boolean {
        val tag = "hdlr".toByteArray(Charsets.US_ASCII)
        val want = "vide".toByteArray(Charsets.US_ASCII)
        val length = file.length()
        // ffmpeg usually writes the index at the end, some muxers put it first: look at both ends.
        val windows: List<Pair<Long, Long>> =
            if (length <= 12L * 1024 * 1024) listOf(0L to length)
            else listOf(0L to 2L * 1024 * 1024, length - 6L * 1024 * 1024 to 6L * 1024 * 1024)
        return windows.any { (start, size) -> scan(file, start, size, tag, want) }
    }

    private fun scan(file: File, start: Long, size: Long, tag: ByteArray, want: ByteArray): Boolean {
        val buffer = ByteArray(size.toInt().coerceAtLeast(32))
        val read: Int = try {
            RandomAccessFile(file, "r").use { raf ->
                raf.seek(start)
                var total = 0
                while (total < buffer.size) {
                    val n = raf.read(buffer, total, buffer.size - total)
                    if (n <= 0) break
                    total += n
                }
                total
            }
        } catch (t: Throwable) {
            return false
        }
        var i = 0
        val last = read - 16
        while (i <= last) {
            if (buffer[i] == tag[0] && buffer[i + 1] == tag[1] &&
                buffer[i + 2] == tag[2] && buffer[i + 3] == tag[3]
            ) {
                val h = i + 12
                if (buffer[h] == want[0] && buffer[h + 1] == want[1] &&
                    buffer[h + 2] == want[2] && buffer[h + 3] == want[3]
                ) return true
            }
            i++
        }
        return false
    }

    private fun hasWebmVideo(file: File): Boolean {
        val tags = listOf("V_VP8", "V_VP9", "V_AV1", "V_MPEG4", "V_MPEGH", "V_MPEG2")
        val size = minOf(file.length(), 6L * 1024 * 1024).toInt()
        val buffer = ByteArray(size)
        val read: Int = try {
            RandomAccessFile(file, "r").use { raf ->
                var total = 0
                while (total < size) {
                    val n = raf.read(buffer, total, size - total)
                    if (n <= 0) break
                    total += n
                }
                total
            }
        } catch (t: Throwable) {
            return false
        }
        val text = String(buffer, 0, read, Charsets.ISO_8859_1)
        return tags.any { text.contains(it) }
    }
}
