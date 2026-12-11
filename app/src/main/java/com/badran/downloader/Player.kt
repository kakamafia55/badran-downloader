package com.badran.downloader

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/** Plays a downloaded video or audio file inside the app, and shows images full size. */
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(item: DownloadItem, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val name = item.path ?: item.savedTo ?: item.title
    val audio = isAudioFile(name)
    val image = isImageFile(name)
    val source = remember(item.id, item.path, item.contentUri) { playableSource(ctx, item) }
    var playError by remember(source) { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(Ink)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("< Back", color = TextMuted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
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

        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                source == null -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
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
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Surface1)
                )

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
                    DisposableEffect(source) {
                        onDispose { player.release() }
                    }
                    Column(Modifier.fillMaxWidth()) {
                        AndroidView(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (audio) Modifier.height(150.dp) else Modifier.aspectRatio(16f / 9f))
                                .clip(RoundedCornerShape(20.dp))
                                .background(Surface1),
                            factory = { c ->
                                PlayerView(c).apply {
                                    this.player = player
                                    useController = true
                                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                                }
                            }
                        )
                        val err = playError
                        if (err != null) {
                            Spacer(Modifier.height(10.dp))
                            Text(err, color = TextMuted, fontSize = 11.sp)
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { openExternally(ctx, source, MediaSaver.mimeOf(name)) },
                                colors = ButtonDefaults.buttonColors(containerColor = Violet)
                            ) { Text("Open in another app", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }

        Column(Modifier.padding(18.dp)) {
            Text(item.title, color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(4.dp))
            Text(
                item.platform + " · " + item.quality + " · " + (item.savedTo ?: ""),
                color = TextMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(10.dp))
            val openable = source
            if (openable != null) {
                Button(
                    onClick = { openExternally(ctx, openable, MediaSaver.mimeOf(name)) },
                    colors = ButtonDefaults.buttonColors(containerColor = Surface1)
                ) {
                    Text("Open with another app", color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
