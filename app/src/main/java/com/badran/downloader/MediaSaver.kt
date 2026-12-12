package com.badran.downloader

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.net.Uri
import android.provider.MediaStore
import java.io.File

/**
 * Copies a finished download into the shared Download/Badran folder through MediaStore so
 * other apps can see it: the Files app shows it under Downloads and gallery apps index it
 * because the row is created in the matching Video/Images/Audio collection.
 */
object MediaSaver {

    /** Where a finished file ended up: the visible path, plus the MediaStore uri when we have one. */
    data class Published(val displayPath: String, val contentUri: String? = null)

    private const val FOLDER = "Download/Badran"

    /**
     * Android only accepts a few top-level folders per collection: an image may live under
     * Pictures, never under Download. Using the wrong one makes the insert fail silently.
     */
    fun folderFor(mime: String): String = when {
        mime.startsWith("image/") -> "Pictures/Badran"
        mime.startsWith("video/") -> "Download/Badran"
        mime.startsWith("audio/") -> "Music/Badran"
        else -> FOLDER
    }

    fun mimeOf(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "mp4" -> "video/mp4"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "3gp" -> "video/3gpp"
        "mov" -> "video/quicktime"
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        "opus", "ogg" -> "audio/ogg"
        "wav" -> "audio/wav"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        else -> "application/octet-stream"
    }

    private fun collectionFor(mime: String) = when {
        mime.startsWith("video/") -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        mime.startsWith("audio/") -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        mime.startsWith("image/") -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        else -> MediaStore.Downloads.EXTERNAL_CONTENT_URI
    }

    fun publish(ctx: Context, src: File): Published {
        val name = src.name
        val mime = mimeOf(name)
        val result = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                publishModern(ctx, src, name, mime)
            } else {
                Published(publishLegacy(ctx, src, name))
            }
        } catch (t: Throwable) {
            Diag.write(ctx, "SAVE", "insert failed for " + name + ": " + t)
            Published(src.absolutePath, null)
        }
        Diag.write(
            ctx,
            "SAVE",
            name + " mime=" + mime + " -> " + result.displayPath + " uri=" + (result.contentUri ?: "none")
        )
        return result
    }

    /** True when the uri really resolves to a readable row. */
    fun isReadable(ctx: Context, uri: Uri): Boolean = runCatching {
        ctx.contentResolver.openInputStream(uri)?.use { it.read() } != null
    }.getOrDefault(false)

    /** Publishes an already-open stream, for files we copy out of another app's folder. */
    fun publishStream(ctx: Context, name: String, mime: String, input: java.io.InputStream): Boolean =
        try {
            publishStreamInner(ctx, name, mime, input)
        } catch (t: Throwable) {
            // Never fail quietly: the screen says what happened and the log keeps the reason.
            Diag.write(
                ctx,
                "SAVE",
                "stream failed for " + name + " mime=" + mime + " folder=" + folderFor(mime) +
                    ": " + t.javaClass.simpleName + ": " + (t.message ?: "")
            )
            false
        }

    private fun publishStreamInner(
        ctx: Context,
        name: String,
        mime: String,
        input: java.io.InputStream
    ): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "Badran"
                )
                if (!dir.exists()) dir.mkdirs()
                val target = File(dir, name)
                target.outputStream().use { out -> input.copyTo(out) }
                MediaScannerConnection.scanFile(ctx, arrayOf(target.absolutePath), null, null)
                return@runCatching true
            }
            val resolver = ctx.contentResolver
            val folder = folderFor(mime)
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, folder)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val collection = collectionFor(mime)
            val uri = resolver.insert(collection, values) ?: run {
                Diag.write(ctx, "SAVE", "insert returned null for " + name + " in " + folder)
                return@runCatching false
            }
            val copied = runCatching {
                resolver.openOutputStream(uri)?.use { out -> input.copyTo(out) } != null
            }.getOrElse { t ->
                Diag.write(
                    ctx,
                    "SAVE",
                    "copy failed for " + name + ": " + t.javaClass.simpleName + ": " + (t.message ?: "")
                )
                false
            }
            resolver.update(
                uri,
                ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                null,
                null
            )
            if (!copied || !isReadable(ctx, uri)) {
                Diag.write(ctx, "SAVE", "stream row not readable: " + uri + " copied=" + copied)
                runCatching { resolver.delete(uri, null, null) }
                return@runCatching false
            }
            Diag.write(ctx, "SAVE", "stream ok " + folder + "/" + name)
            true
        }.getOrDefault(false)
    }

    fun renamePublic(ctx: Context, uriString: String?, newName: String) {
        if (uriString.isNullOrBlank()) return
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, newName)
            }
            ctx.contentResolver.update(Uri.parse(uriString), values, null, null)
        }
    }

    /** Finds the row we inserted earlier for this file name, so old downloads stay playable. */
    fun findContentUri(ctx: Context, name: String): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        val collections = listOf(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            MediaStore.Downloads.EXTERNAL_CONTENT_URI
        )
        // MediaStore keeps a trailing slash on RELATIVE_PATH, so match with LIKE, then by name alone.
        val selections = listOf(
            MediaStore.MediaColumns.DISPLAY_NAME + "=? AND " +
                MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?" to arrayOf(name, FOLDER + "%"),
            MediaStore.MediaColumns.DISPLAY_NAME + "=?" to arrayOf(name)
        )
        for ((selection, args) in selections) {
            for (collection in collections) {
                runCatching {
                    ctx.contentResolver.query(collection, projection, selection, args, null)?.use { c ->
                        if (c.moveToFirst()) {
                            return ContentUris.withAppendedId(collection, c.getLong(0))
                        }
                    }
                }
            }
        }
        return null
    }

    private fun publishModern(ctx: Context, src: File, name: String, mime: String): Published {
        val resolver = ctx.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, folderFor(mime))
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val collection = collectionFor(mime)
        val uri = resolver.insert(collection, values)
            ?: return Published(src.absolutePath, null)
        val copied = runCatching {
            resolver.openOutputStream(uri)?.use { out ->
                src.inputStream().use { input -> input.copyTo(out) }
            } != null
        }.getOrDefault(false)
        val done = ContentValues().apply {
            put(MediaStore.MediaColumns.IS_PENDING, 0)
        }
        resolver.update(uri, done, null, null)
        if (!copied || !isReadable(ctx, uri)) {
            Diag.write(ctx, "SAVE", "row not readable after copy: " + uri)
            runCatching { resolver.delete(uri, null, null) }
            return Published(src.absolutePath, null)
        }
        return Published(folderFor(mime) + "/" + name, uri.toString())
    }

    private fun publishLegacy(ctx: Context, src: File, name: String): String {
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "Badran"
        )
        if (!dir.exists()) dir.mkdirs()
        val target = File(dir, name)
        src.copyTo(target, overwrite = true)
        MediaScannerConnection.scanFile(ctx, arrayOf(target.absolutePath), null, null)
        return target.absolutePath
    }
}
