package com.badran.downloader

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.badran.downloader.ui.Ink
import com.badran.downloader.ui.Surface1
import com.badran.downloader.ui.TextMain
import com.badran.downloader.ui.TextMuted
import com.badran.downloader.ui.Violet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class StatusFile(val uri: Uri, val name: String, val size: Long, val mime: String)

/**
 * Saves WhatsApp statuses the user can already see on their phone. Android no longer lets an app
 * read WhatsApp's folder directly, so the user grants that one folder through the system picker
 * and the app only touches what is inside it.
 */
@Composable
fun StatusScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tree by remember { mutableStateOf(Prefs.statusTree(ctx)) }
    var files by remember { mutableStateOf<List<StatusFile>>(emptyList()) }
    var status by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            Prefs.setStatusTree(ctx, uri.toString())
            tree = uri.toString()
        }
    }

    LaunchedEffect(tree) {
        val saved = tree ?: return@LaunchedEffect
        loading = true
        files = withContext(Dispatchers.IO) {
            runCatching {
                val root = DocumentFile.fromTreeUri(ctx, Uri.parse(saved))
                    ?: return@runCatching emptyList()
                root.listFiles()
                    .filter { it.isFile && !it.name.isNullOrBlank() }
                    .sortedByDescending { it.lastModified() }
                    .mapNotNull { doc ->
                        val name = doc.name ?: return@mapNotNull null
                        val mime = doc.type ?: MediaSaver.mimeOf(name)
                        StatusFile(doc.uri, name, doc.length(), mime)
                    }
            }.getOrDefault(emptyList())
        }
        loading = false
    }

    Column(Modifier.fillMaxSize().background(Ink).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text(if (Lang.isArabic) "رجوع" else "< Back", color = TextMuted, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.weight(1f))
            Text(
                Lang.t("STATUSES", "الحالات"),
                color = TextMuted,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            Lang.t("WhatsApp statuses", "حالات واتساب"),
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextMain
        )
        Spacer(Modifier.height(6.dp))
        Text(
            Lang.t(
                "Pick WhatsApp's statuses folder once. The app only reads that folder and copies what you choose into your gallery.",
                "اختار مجلد حالات واتساب مرة واحدة. التطبيق بيقرا المجلد ده بس، وبيحفظ اللي تختاره في المعرض."
            ),
            color = TextMuted,
            fontSize = 10.5.sp,
            lineHeight = 15.sp
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { picker.launch(null) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Violet)
            ) {
                Text(
                    if (tree == null) Lang.t("Choose folder", "اختار المجلد")
                    else Lang.t("Change folder", "غيّر المجلد"),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (tree != null) {
                TextButton(onClick = {
                    Prefs.setStatusTree(ctx, null)
                    tree = null
                    files = emptyList()
                }) {
                    Text(
                        Lang.t("Forget", "امسح"),
                        color = TextMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            Lang.t(
                "WhatsApp keeps them in WhatsApp/Media/.Statuses; WhatsApp Business uses its own folder.",
                "واتساب بيحفظهم في WhatsApp/Media/.Statuses، وواتساب بزنس له مجلد خاص."
            ),
            color = TextMuted,
            fontSize = 9.5.sp,
            lineHeight = 13.sp
        )

        val message = status
        if (message != null) {
            Spacer(Modifier.height(8.dp))
            Text(message, color = Violet, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(10.dp))
        if (loading) {
            Text(Lang.t("Reading folder…", "بيقرا المجلد…"), color = TextMuted, fontSize = 11.5.sp)
        } else if (tree != null && files.isEmpty()) {
            Text(
                Lang.t("No files in that folder yet.", "مفيش ملفات في المجلد ده."),
                color = TextMuted,
                fontSize = 11.5.sp
            )
        }

        LazyColumn(Modifier.weight(1f)) {
            items(files) { file ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Surface1)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Violet.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (file.mime.startsWith("video/")) "▶" else "▣",
                            color = Violet,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            file.name,
                            color = TextMain,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            (file.size / 1024).toString() + " KB",
                            color = TextMuted,
                            fontSize = 9.5.sp
                        )
                    }
                    TextButton(onClick = {
                        status = Lang.t("Saving…", "بيحفظ…")
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                runCatching {
                                    ctx.contentResolver.openInputStream(file.uri)?.use { input ->
                                        MediaSaver.publishStream(ctx, file.name, file.mime, input)
                                    } ?: false
                                }.getOrDefault(false)
                            }
                            status = if (ok) {
                                Lang.t("Saved to your gallery", "اتحفظ في المعرض")
                            } else {
                                Lang.t("Couldn't save that file", "مش قادر يحفظ الملف")
                            }
                        }
                    }) {
                        Text(
                            Lang.t("Save", "احفظ"),
                            color = Violet,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
