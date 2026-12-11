package com.badran.downloader

import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.badran.downloader.ui.Ink
import com.badran.downloader.ui.Surface1
import com.badran.downloader.ui.TextMain
import com.badran.downloader.ui.TextMuted
import java.io.File

fun isImageFile(path: String) =
    MediaSaver.mimeOf(path).startsWith("image/")

fun isAudioFile(path: String) =
    MediaSaver.mimeOf(path).startsWith("audio/")

/** Plays a downloaded video or audio file inside the app, and shows images full size. */
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(item: DownloadItem, onBack: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val path = item.path ?: return
    val file = File(path)
    val audio = isAudioFile(path)
    val image = isImageFile(path)

    Column(Modifier.fillMaxSize().background(Ink)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("< Back", color = TextMuted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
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
            if (image) {
                AsyncImage(
                    model = file,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Surface1)
                )
            } else {
                val player = remember(path) {
                    ExoPlayer.Builder(ctx)
                        .build()
                        .apply {
                            setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
                            prepare()
                            playWhenReady = true
                        }
                }
                DisposableEffect(path) {
                    onDispose { player.release() }
                }
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (audio) 180.dp else 320.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Surface1),
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            this.player = player
                            useController = true
                            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                        }
                    }
                )
            }
        }

        Column(Modifier.padding(18.dp)) {
            Text(item.title, color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(4.dp))
            Text(
                item.platform + " · " + item.quality + " · " + item.savedTo.orEmpty(),
                color = TextMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}
