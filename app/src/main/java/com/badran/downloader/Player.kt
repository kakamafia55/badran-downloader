package com.badran.downloader

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.badran.downloader.ui.Ink
import com.badran.downloader.ui.Surface1
import com.badran.downloader.ui.TextMain
import com.badran.downloader.ui.TextMuted
import com.badran.downloader.ui.Violet
import kotlinx.coroutines.delay
import java.io.File

fun isImageFile(path: String) =
    MediaSaver.mimeOf(path).startsWith("image/")

fun isAudioFile(path: String) =
    MediaSaver.mimeOf(path).startsWith("audio/")

/**
 * Resolves something the player can actually open: the private file when it is still on disk,
 * otherwise the MediaStore row the download published.
 */
fun playableSource(ctx: Context, item: DownloadItem): Uri? {
    val path = item.path
    if (!path.isNullOrBlank()) {
        val file = File(path)
        if (file.exists() && file.length() > 0L) return Uri.fromFile(file)
    }
    val stored = item.contentUri
    if (!stored.isNullOrBlank()) return Uri.parse(stored)
    val name = item.savedTo?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
    if (name != null) return MediaSaver.findContentUri(ctx, name)
    return null
}

private fun openExternally(ctx: Context, uri: Uri, mime: String) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { ctx.startActivity(intent) }
}

private fun clock(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val total = ms / 1000
    val m = total / 60
    val s = total % 60
    return m.toString() + ":" + (if (s < 10) "0" else "") + s
}

/** Plays a downloaded video or audio file inside the app, and shows images full size. */
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    item: DownloadItem,
    onBack: () -> Unit,
    onDelete: () -> Unit = {},
    onRename: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val name = item.path ?: item.savedTo ?: item.title
    val audio = isAudioFile(name)
    val image = isImageFile(name)
    val source = remember(item.id, item.path, item.contentUri) {
        playableSource(ctx, item)
            ?: item.savedTo?.substringAfterLast('/')
                ?.takeIf { it.isNotBlank() }
                ?.let { MediaSaver.findContentUri(ctx, it) }
    }
    var playError by remember(source) { mutableStateOf<String?>(null) }
    var fullscreen by remember { mutableStateOf(false) }
    val activity = ctx as? Activity

    // Fullscreen goes landscape and hides the system bars; leaving it restores both.
    DisposableEffect(fullscreen) {
        if (activity != null) {
            val window = activity.window
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (fullscreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (activity != null) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    Column(Modifier.fillMaxSize().background(if (fullscreen) Color.Black else Ink)) {
        if (!fullscreen) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text(
                        if (Lang.isArabic) "رجوع" else "< Back",
                        color = TextMuted,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(
                    if (image) "Image" else if (audio) "Audio" else "Video",
                    color = TextMain,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.weight(1f))
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            when {
                source == null -> Column(
                    Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("This file isn't on the phone any more.", color = TextMain, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "It may have been moved or deleted. Download it again from the original link.",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }

                image -> AsyncImage(
                    model = source,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { fullscreen = !fullscreen }
                )

                audio -> {
                    val player = remember(source) {
                        ExoPlayer.Builder(ctx).build().apply {
                            setMediaItem(MediaItem.fromUri(source))
                            prepare()
                            addListener(object : Player.Listener {
                                override fun onPlayerError(error: PlaybackException) {
                                    playError = "This file can't be played here. Try opening it in another app."
                                }
                            })
                        }
                    }
                    DisposableEffect(source) { onDispose { player.release() } }
                    Column(
                        Modifier.fillMaxSize().padding(18.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        AudioPlayer(player = player, item = item, error = playError)
                    }
                }

                else -> {
                    val player = remember(source) {
                        ExoPlayer.Builder(ctx).build().apply {
                            setMediaItem(MediaItem.fromUri(source))
                            prepare()
                            playWhenReady = true
                            addListener(object : Player.Listener {
                                override fun onPlayerError(error: PlaybackException) {
                                    playError = "This file can't be played here. Try opening it in another app."
                                }
                            })
                        }
                    }
                    DisposableEffect(source) { onDispose { player.release() } }
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { c ->
                            PlayerView(c).apply {
                                this.player = player
                                useController = true
                                resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                            }
                        }
                    )
                    if (playError != null) {
                        Text(
                            playError ?: "",
                            color = TextMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            if (source != null && !audio) {
                IconButton(
                    onClick = { fullscreen = !fullscreen },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = if (fullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                        contentDescription = if (fullscreen) "Exit fullscreen" else "Fullscreen",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        if (!fullscreen) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(
                    item.title,
                    color = TextMain,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    item.platform + " · " + item.quality + " · " + (item.savedTo ?: ""),
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = {
                        val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                            as android.content.ClipboardManager
                        cm.setPrimaryClip(
                            android.content.ClipData.newPlainText("link", item.url)
                        )
                    },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Text(
                        Lang.t("Copy original link", "انسخ اللينك الأصلي"),
                        color = Violet,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                val openable = source
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (openable != null) {
                        Box(
                            Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(Surface1)
                                .clickable { openExternally(ctx, openable, MediaSaver.mimeOf(name)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                            Lang.t("Open with another app", "افتحه في تطبيق تاني"),
                            color = TextMain,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        }
                    }
                    Box(
                        Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(Surface1)
                            .clickable { onRename() }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            Lang.t("Rename", "تغيير الاسم"),
                            color = TextMain,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(Color(0x22FF5C7A))
                            .clickable { onDelete() }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            Lang.t("Delete", "حذف"),
                            color = Color(0xFFFF9AAE),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/** Audio gets its own screen: artwork, title, seek bar and one big play button. */
@Composable
private fun AudioPlayer(player: ExoPlayer, item: DownloadItem, error: String?) {
    var playing by remember { mutableStateOf(player.isPlaying) }
    var position by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(player) {
        while (true) {
            position = runCatching { player.currentPosition }.getOrDefault(0L).coerceAtLeast(0L)
            duration = runCatching { player.duration }.getOrDefault(0L).coerceAtLeast(0L)
            delay(400)
        }
    }

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(180.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Surface1),
            contentAlignment = Alignment.Center
        ) {
            val thumb = item.thumb
            if (!thumb.isNullOrBlank()) {
                AsyncImage(
                    model = thumb,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text("♪", color = Violet, fontSize = 54.sp)
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            item.title,
            color = TextMain,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(item.platform + " · " + item.quality, color = TextMuted, fontSize = 10.5.sp)

        Spacer(Modifier.height(14.dp))
        val max = if (duration > 0L) duration.toFloat() else 1f
        Slider(
            value = position.coerceAtMost(duration.coerceAtLeast(1L)).toFloat(),
            onValueChange = { player.seekTo(it.toLong()) },
            valueRange = 0f..max,
            colors = SliderDefaults.colors(
                thumbColor = Violet,
                activeTrackColor = Violet,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(Modifier.fillMaxWidth()) {
            Text(clock(position), color = TextMuted, fontSize = 10.sp)
            Spacer(Modifier.weight(1f))
            Text(clock(duration), color = TextMuted, fontSize = 10.sp)
        }

        Spacer(Modifier.height(10.dp))
        IconButton(
            onClick = {
                if (player.isPlaying) player.pause() else player.play()
                playing = player.isPlaying
            },
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(Violet)
        ) {
            Icon(
                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (playing) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }

        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(error, color = TextMuted, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}
