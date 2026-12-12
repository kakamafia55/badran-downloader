package com.badran.downloader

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.badran.downloader.ui.Ink
import com.badran.downloader.ui.Surface1
import com.badran.downloader.ui.TextMain
import com.badran.downloader.ui.TextMuted
import com.badran.downloader.ui.Violet

/** "1 file", "2 files", "9 files" - and the same care in Arabic. */
fun filesLabel(n: Int): String = when {
    n == 1 -> Lang.t("1 file", "ملف واحد")
    n == 2 -> Lang.t("2 files", "ملفين")
    n in 3..10 -> n.toString() + Lang.t(" files", " ملفات")
    else -> n.toString() + Lang.t(" files", " ملف")
}

private fun sizeText(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(java.util.Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}

private data class KindStat(
    val key: String,
    val label: String,
    val count: Int,
    val bytes: Long,
    val color: Color
)

/** What the app has downloaded, split by kind, with a bar per kind. */
@Composable
fun StatsScreen(items: List<DownloadItem>, onBack: () -> Unit) {
    val done = items.filter { it.status == DStatus.DONE }

    fun kindOf(item: DownloadItem): String {
        val name = item.savedTo ?: item.path ?: item.title
        val mime = MediaSaver.mimeOf(name)
        return when {
            mime.startsWith("video/") -> "video"
            mime.startsWith("audio/") -> "audio"
            mime.startsWith("image/") -> "image"
            else -> "other"
        }
    }

    val groups = listOf("video", "image", "audio", "other")
    val stats = groups.mapNotNull { key ->
        val list = done.filter { kindOf(it) == key }
        if (list.isEmpty()) return@mapNotNull null
        val label = when (key) {
            "video" -> Lang.t("Video", "فيديو")
            "image" -> Lang.t("Images", "صور")
            "audio" -> Lang.t("Audio", "صوت")
            else -> Lang.t("Other", "تاني")
        }
        val color = when (key) {
            "video" -> Violet
            "image" -> Color(0xFF4FC3F7)
            "audio" -> Color(0xFFFFB74D)
            else -> Color(0xFF9E9E9E)
        }
        KindStat(key, label, list.size, list.sumOf { it.sizeBytes }, color)
    }
    val totalBytes = done.sumOf { it.sizeBytes }
    val biggest = done.maxByOrNull { it.sizeBytes }
    val largest = stats.maxOfOrNull { it.bytes } ?: 0L

    Column(
        Modifier
            .fillMaxSize()
            .background(Ink)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text(
                    if (Lang.isArabic) "رجوع" else "< Back",
                    color = TextMuted,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                Lang.t("NUMBERS", "الأرقام"),
                color = TextMuted,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            Lang.t("Your downloads", "إحصائياتك"),
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextMain
        )
        Spacer(Modifier.height(12.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Violet.copy(alpha = 0.16f))
                .padding(16.dp)
        ) {
            Text(
                Lang.t("Everything you saved", "إجمالي اللي اتحفظ"),
                color = Violet,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                sizeText(totalBytes),
                color = TextMain,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                filesLabel(done.size),
                color = TextMuted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(Modifier.height(14.dp))

        if (stats.isEmpty()) {
            Text(
                Lang.t(
                    "Nothing downloaded yet. Once you save something, its numbers show up here.",
                    "لسه مفيش تحميلات. أول ما تحفظ حاجة، أرقامها هتظهر هنا."
                ),
                color = TextMuted,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }

        stats.forEach { stat ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Surface1)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(stat.color)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stat.label,
                        color = TextMain,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        filesLabel(stat.count),
                        color = TextMuted,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        sizeText(stat.bytes),
                        color = TextMain,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                ) {
                    val fraction = if (largest <= 0L) 0f
                    else (stat.bytes.toFloat() / largest.toFloat()).coerceIn(0.02f, 1f)
                    Box(
                        Modifier
                            .fillMaxWidth(fraction)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(stat.color)
                    )
                }
            }
        }

        if (biggest != null) {
            Spacer(Modifier.height(4.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Surface1)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    Lang.t("Biggest file", "أكبر ملف"),
                    color = TextMuted,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    biggest.title,
                    color = TextMain,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    sizeText(biggest.sizeBytes) + " · " + biggest.platform,
                    color = TextMuted,
                    fontSize = 10.5.sp
                )
            }
        }

        Spacer(Modifier.height(18.dp))
    }
}
