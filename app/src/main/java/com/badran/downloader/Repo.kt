package com.badran.downloader

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors

enum class DStatus { QUEUED, RUNNING, DONE, FAILED }

data class DownloadItem(
    val id: String,
    val url: String,
    val title: String,
    val thumb: String?,
    val platform: String,
    val quality: String,
    val audioOnly: Boolean,
    val formatId: String?,
    val status: DStatus = DStatus.QUEUED,
    val progress: Float = 0f,
    val etaSec: Long = 0L,
    val path: String? = null,
    val sizeBytes: Long = 0L,
    val error: String? = null,
    val savedTo: String? = null,
    val contentUri: String? = null,
    val directUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

object Repo {

    private val _items = MutableStateFlow<List<DownloadItem>>(emptyList())
    val items: StateFlow<List<DownloadItem>> = _items

    /** Two downloads run side by side; the rest wait their turn. */
    private val worker = Executors.newFixedThreadPool(2)

    fun outputDir(ctx: Context): File =
        File(ctx.getExternalFilesDir(null), "Badran").apply { if (!exists()) mkdirs() }

    fun platformOf(url: String): String {
        val host = runCatching { java.net.URI(url).host ?: "" }.getOrDefault("").lowercase()
        return when {
            host.contains("tiktok") -> "TikTok"
            host.contains("instagram") -> "Instagram"
            host.contains("facebook") || host.contains("fb.watch") -> "Facebook"
            host.contains("youtube") || host.contains("youtu.be") -> "YouTube"
            host.contains("twitter") || host == "x.com" || host.endsWith(".x.com") ||
                host == "t.co" -> "X"
            host.contains("pinterest") || host.contains("pin.it") -> "Pinterest"
            host.isBlank() -> "Link"
            else -> host.removePrefix("www.")
        }
    }

    fun isYouTube(url: String) = platformOf(url) == "YouTube"

    /**
     * True for platforms whose media addresses are plain public URLs. Instagram, Facebook and
     * TikTok hand out a signed address that dies within hours, so keeping it is useless and the
     * post's own link is what gets stored instead.
     */
    fun keepsDirectLink(url: String): Boolean =
        platformOf(url) !in setOf("Instagram", "Facebook", "TikTok")

    /** A file that is already on disk (a saved photo) still belongs in the downloads list. */
    fun recordSaved(
        ctx: Context,
        url: String,
        title: String,
        thumb: String?,
        platform: String,
        sizeBytes: Long,
        savedTo: String?,
        contentUri: String?
    ) {
        val item = DownloadItem(
            id = UUID.randomUUID().toString(),
            url = url,
            title = title,
            thumb = thumb,
            platform = platform,
            quality = "Photo",
            audioOnly = false,
            formatId = null,
            status = DStatus.DONE,
            progress = 100f,
            path = savedTo,
            sizeBytes = sizeBytes,
            savedTo = savedTo,
            contentUri = contentUri
        )
        _items.value = listOf(item) + _items.value
        save()
        DownloadService.notifyProgress(_items.value, 0)
    }

    fun enqueue(ctx: Context, info: MediaInfo, format: MediaFormat?, audioOnly: Boolean, quality: String) {
        val item = DownloadItem(
            id = UUID.randomUUID().toString(),
            url = info.url,
            title = info.title,
            thumb = info.thumbnail,
            platform = platformOf(info.url),
            quality = quality,
            audioOnly = audioOnly,
            formatId = format?.id,
            directUrl = if (keepsDirectLink(info.url)) info.previewUrl else null
        )
        _items.value = listOf(item) + _items.value
        ContextCompat.startForegroundService(ctx, Intent(ctx, DownloadService::class.java))
        worker.execute { runDownload(ctx.applicationContext, item.id) }
    }

    private fun update(id: String, block: (DownloadItem) -> DownloadItem) {
        var terminal = false
        _items.value = _items.value.map {
            if (it.id != id) it else {
                val next = block(it)
                if (next.status == DStatus.DONE || next.status == DStatus.FAILED) terminal = true
                next
            }
        }
        if (terminal) save()
        val active = _items.value.count { it.status == DStatus.QUEUED || it.status == DStatus.RUNNING }
        DownloadService.notifyProgress(_items.value, active)
    }

    private fun runDownload(ctx: Context, id: String) {
        val item = _items.value.firstOrNull { it.id == id } ?: return
        update(id) { it.copy(status = DStatus.RUNNING, progress = 0f) }
        try {
            var attempt = 0
            var file: File? = null
            while (file == null) {
                try {
                    file = Engine.download(
                        url = item.url,
                        formatId = item.formatId,
                        audioOnly = item.audioOnly,
                        outDir = outputDir(ctx),
                        processId = id,
                        audioQuality = if (item.audioOnly) Prefs.audioQuality(ctx) else "Best",
                        onProgress = { p, eta -> update(id) { it.copy(progress = p, etaSec = eta) } }
                    )
                } catch (t: Throwable) {
                    attempt++
                    val message = (t.message ?: "").lowercase()
                    // A dropped connection is worth retrying; a refusal is not.
                    val finalFailure = attempt >= 3 || message.contains("sign in") ||
                        message.contains("not supported") || message.contains("private") ||
                        message.contains("unavailable") || message.contains("no video")
                    if (finalFailure) throw t
                    runCatching {
                        Diag.write(ctx, "RETRY", "attempt " + attempt + " for " + item.title.take(60))
                    }
                    update(id) { it.copy(status = DStatus.RUNNING, error = "Retrying…") }
                    Thread.sleep(2500L * attempt)
                }
            }
            val published = MediaSaver.publish(ctx, file)
            copyToChosenFolder(ctx, file)
            update(id) {
                it.copy(
                    status = DStatus.DONE,
                    progress = 100f,
                    path = file.absolutePath,
                    savedTo = published.displayPath,
                    contentUri = published.contentUri,
                    sizeBytes = file.length()
                )
            }
        } catch (t: Throwable) {
            update(id) { it.copy(status = DStatus.FAILED, error = t.message ?: "Download failed") }
        }
        if (_items.value.none { it.status == DStatus.QUEUED || it.status == DStatus.RUNNING }) {
            runCatching {
                val finished = _items.value.firstOrNull { it.id == id }
                DownloadService.notifyFinished(
                    ctx,
                    finished?.title ?: "Download"
                )
            }
            runCatching { ctx.stopService(Intent(ctx, DownloadService::class.java)) }
        }
    }

    /** Renames a finished file on disk and in MediaStore. */
    fun rename(ctx: Context, id: String, newName: String) {
        val item = _items.value.firstOrNull { it.id == id } ?: return
        val clean = newName.trim().trimEnd('.').ifBlank { return }
        runCatching {
            val old = item.path?.let { File(it) }
            if (old == null || !old.exists()) return@runCatching
            val ext = old.extension
            val fileName = if (ext.isNotBlank() && !clean.endsWith("." + ext)) clean + "." + ext else clean
            val target = File(old.parentFile, fileName)
            if (target.exists() && target != old) return@runCatching
            if (!old.renameTo(target)) return@runCatching
            MediaSaver.renamePublic(ctx, item.contentUri, fileName)
            update(id) {
                it.copy(path = target.absolutePath, savedTo = "Download/Badran/" + fileName)
            }
        }
    }

    /** Queues the same link again after a failure. */
    fun retry(ctx: Context, id: String) {
        val item = _items.value.firstOrNull { it.id == id } ?: return
        update(id) {
            it.copy(status = DStatus.QUEUED, progress = 0f, etaSec = 0L, error = null)
        }
        ContextCompat.startForegroundService(ctx, Intent(ctx, DownloadService::class.java))
        worker.execute { runDownload(ctx.applicationContext, item.id) }
    }

    /** Deletes a download for real: the private copy, the gallery row, then the list entry. */
    fun delete(ctx: Context, id: String) {
        val item = _items.value.firstOrNull { it.id == id }
        if (item != null) {
            runCatching {
                val f = item.path?.let { File(it) }
                if (f != null && f.exists()) f.delete()
            }
            runCatching {
                item.contentUri?.let { ctx.contentResolver.delete(Uri.parse(it), null, null) }
            }
            runCatching {
                val name = item.savedTo?.substringAfterLast('/')
                if (!name.isNullOrBlank()) {
                    MediaSaver.findContentUri(ctx, name)?.let { ctx.contentResolver.delete(it, null, null) }
                }
            }
        }
        remove(id)
    }

    fun remove(id: String) {
        _items.value = _items.value.filterNot { it.id == id }
        save()
    }

    fun clearCache(ctx: Context): Long {
        var freed = 0L
        ctx.cacheDir?.listFiles()?.forEach { f -> freed += f.length(); f.deleteRecursively() }
        return freed
    }

    fun cacheSize(ctx: Context): Long =
        ctx.cacheDir?.listFiles()?.sumOf { f -> if (f.isDirectory) f.walkTopDown().filter { it.isFile }.sumOf { it.length() } else f.length() } ?: 0L

    /** Mirrors the finished file into the folder the user picked in Settings, when one is set. */
    fun copyToChosenFolder(ctx: Context, src: File) {
        val tree = ctx.getSharedPreferences("badran", 0).getString("save_tree", null) ?: return
        runCatching {
            val treeUri = Uri.parse(tree)
            val parent = DocumentsContract.buildDocumentUriUsingTree(
                treeUri,
                DocumentsContract.getTreeDocumentId(treeUri)
            )
            val target = DocumentsContract.createDocument(
                ctx.contentResolver,
                parent,
                MediaSaver.mimeOf(src.name),
                src.name
            ) ?: return@runCatching
            ctx.contentResolver.openOutputStream(target)?.use { out ->
                src.inputStream().use { input -> input.copyTo(out) }
            }
            Diag.write(ctx, "SAVE", "copied to chosen folder: " + src.name)
        }.onFailure { Diag.write(ctx, "SAVE", "chosen folder copy failed: " + it) }
    }

    fun chosenFolder(ctx: Context): String? =
        ctx.getSharedPreferences("badran", 0).getString("save_tree", null)

    fun setChosenFolder(ctx: Context, tree: String?) {
        ctx.getSharedPreferences("badran", 0).edit().putString("save_tree", tree).apply()
    }

    private fun save() {
        runCatching {
            val ctx = BadranAppHolder.ctx
            val arr = org.json.JSONArray()
            _items.value.forEach { item ->
                if (item.status == DStatus.QUEUED || item.status == DStatus.RUNNING) return@forEach
                arr.put(org.json.JSONObject().apply {
                    put("id", item.id)
                    put("url", item.url)
                    put("title", item.title)
                    put("thumb", item.thumb ?: "")
                    put("platform", item.platform)
                    put("quality", item.quality)
                    put("audioOnly", item.audioOnly)
                    put("formatId", item.formatId ?: "")
                    put("status", item.status.name)
                    put("progress", item.progress.toDouble())
                    put("path", item.path ?: "")
                    put("sizeBytes", item.sizeBytes)
                    put("error", item.error ?: "")
                    put("savedTo", item.savedTo ?: "")
                    put("contentUri", item.contentUri ?: "")
                    put("directUrl", item.directUrl ?: "")
                    put("createdAt", item.createdAt)
                })
            }
            java.io.File(ctx.filesDir, "downloads.json").writeText(arr.toString())
        }
    }

    /** Restores finished downloads after the app is reopened. */
    fun load(ctx: Context) {
        runCatching {
            val f = java.io.File(ctx.filesDir, "downloads.json")
            if (!f.exists()) return
            val arr = org.json.JSONArray(f.readText())
            val list = ArrayList<DownloadItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val storedUrl = o.optString("url")
                val storedDirect = o.optString("directUrl").ifBlank { null }
                list.add(
                    DownloadItem(
                        id = o.optString("id"),
                        url = o.optString("url"),
                        title = o.optString("title"),
                        thumb = o.optString("thumb").ifBlank { null },
                        platform = o.optString("platform"),
                        quality = o.optString("quality"),
                        audioOnly = o.optBoolean("audioOnly"),
                        formatId = o.optString("formatId").ifBlank { null },
                        status = runCatching { DStatus.valueOf(o.optString("status")) }
                            .getOrDefault(DStatus.DONE),
                        progress = o.optDouble("progress", 100.0).toFloat(),
                        path = o.optString("path").ifBlank { null },
                        sizeBytes = o.optLong("sizeBytes"),
                        error = o.optString("error").ifBlank { null },
                        savedTo = o.optString("savedTo").ifBlank { null },
                        contentUri = o.optString("contentUri").ifBlank { null },
                        directUrl = if (keepsDirectLink(storedUrl)) storedDirect else null,
                        createdAt = o.optLong("createdAt")
                    )
                )
            }
            if (list.isNotEmpty()) {
                val repaired = list.map { item ->
                    if (item.status == DStatus.DONE && item.contentUri.isNullOrBlank()) {
                        val name = item.savedTo?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
                        val uri = if (name != null) MediaSaver.findContentUri(ctx, name) else null
                        if (uri != null) item.copy(contentUri = uri.toString()) else item
                    } else {
                        item
                    }
                }
                _items.value = repaired
            }
        }
    }
}
