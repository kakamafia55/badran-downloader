package com.badran.downloader

import android.content.Context
import android.content.Intent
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
    val createdAt: Long = System.currentTimeMillis()
)

object Repo {

    private val _items = MutableStateFlow<List<DownloadItem>>(emptyList())
    val items: StateFlow<List<DownloadItem>> = _items

    private val worker = Executors.newSingleThreadExecutor()

    fun outputDir(ctx: Context): File =
        File(ctx.getExternalFilesDir(null), "Badran").apply { if (!exists()) mkdirs() }

    fun platformOf(url: String): String {
        val host = runCatching { java.net.URI(url).host ?: "" }.getOrDefault("").lowercase()
        return when {
            host.contains("tiktok") -> "TikTok"
            host.contains("instagram") -> "Instagram"
            host.contains("facebook") || host.contains("fb.watch") -> "Facebook"
            host.contains("youtube") || host.contains("youtu.be") -> "YouTube"
            host.contains("twitter") || host.startsWith("x.") -> "X"
            host.isBlank() -> "Link"
            else -> host.removePrefix("www.")
        }
    }

    fun isYouTube(url: String) = platformOf(url) == "YouTube"

    fun enqueue(ctx: Context, info: MediaInfo, format: MediaFormat?, audioOnly: Boolean, quality: String) {
        val item = DownloadItem(
            id = UUID.randomUUID().toString(),
            url = info.url,
            title = info.title,
            thumb = info.thumbnail,
            platform = platformOf(info.url),
            quality = quality,
            audioOnly = audioOnly,
            formatId = format?.id
        )
        _items.value = listOf(item) + _items.value
        ContextCompat.startForegroundService(ctx, Intent(ctx, DownloadService::class.java))
        worker.execute { runDownload(ctx.applicationContext, item.id) }
    }

    private fun update(id: String, block: (DownloadItem) -> DownloadItem) {
        _items.value = _items.value.map { if (it.id == id) block(it) else it }
        val active = _items.value.count { it.status == DStatus.QUEUED || it.status == DStatus.RUNNING }
        DownloadService.notifyProgress(_items.value, active)
    }

    private fun runDownload(ctx: Context, id: String) {
        val item = _items.value.firstOrNull { it.id == id } ?: return
        update(id) { it.copy(status = DStatus.RUNNING, progress = 0f) }
        try {
            val file = Engine.download(
                url = item.url,
                formatId = item.formatId,
                audioOnly = item.audioOnly,
                outDir = outputDir(ctx),
                processId = id,
                onProgress = { p, eta -> update(id) { it.copy(progress = p, etaSec = eta) } }
            )
            val publicPath = MediaSaver.publish(ctx, file)
            update(id) {
                it.copy(
                    status = DStatus.DONE,
                    progress = 100f,
                    path = file.absolutePath,
                    savedTo = publicPath,
                    sizeBytes = file.length()
                )
            }
        } catch (t: Throwable) {
            update(id) { it.copy(status = DStatus.FAILED, error = t.message ?: "Download failed") }
        }
        if (_items.value.none { it.status == DStatus.QUEUED || it.status == DStatus.RUNNING }) {
            runCatching { ctx.stopService(Intent(ctx, DownloadService::class.java)) }
        }
    }

    fun remove(id: String) {
        _items.value = _items.value.filterNot { it.id == id }
    }

    fun clearCache(ctx: Context): Long {
        var freed = 0L
        ctx.cacheDir?.listFiles()?.forEach { f -> freed += f.length(); f.deleteRecursively() }
        return freed
    }

    fun cacheSize(ctx: Context): Long =
        ctx.cacheDir?.listFiles()?.sumOf { f -> if (f.isDirectory) f.walkTopDown().filter { it.isFile }.sumOf { it.length() } else f.length() } ?: 0L
}
