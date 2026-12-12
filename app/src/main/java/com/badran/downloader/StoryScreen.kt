package com.badran.downloader

import android.content.Context
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.badran.downloader.ui.Ink
import com.badran.downloader.ui.TextMain
import com.badran.downloader.ui.TextMuted
import com.badran.downloader.ui.Violet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * The story page opened by the user, in the app's own browser, with the session he already
 * created. Nothing here talks to a platform API and no cookie file is read: the page loads
 * as it would for him, and the app keeps the media address the page itself asks for.
 */
@Composable
fun StoryScreen(startUrl: String, onBack: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val media = remember { mutableStateListOf<String>() }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var webRef by remember { mutableStateOf<WebView?>(null) }

    fun remember(url: String) {
        if (url.isBlank()) return
        if (!isVideo(url) && !isImage(url)) return
        if (media.size > 60) return
        if (!media.contains(url)) media.add(url)
    }

    fun best(): String? = media.lastOrNull { isVideo(it) } ?: media.lastOrNull { isImage(it) }

    Column(Modifier.fillMaxSize().background(Ink)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("< Back", color = TextMuted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Text(
                Lang.t("Story", "الستوري"),
                color = TextMain,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp
            )
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    val target = best()
                    if (target == null) {
                        message = Lang.t(
                            "Nothing to save yet. Let the story play for a second, then tap DOWNLOAD.",
                            "لسه مفيش حاجة تتحفظ. سيب الستوري تشتغل ثانية وبعدين اضغط تحميل."
                        )
                        return@Button
                    }
                    saving = true
                    message = null
                    scope.launch {
                        val result = withContext(Dispatchers.IO) { save(ctx, target) }
                        saving = false
                        message = result
                    }
                },
                enabled = !saving,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Violet),
                modifier = Modifier.padding(4.dp)
            ) {
                Text(
                    if (saving) Lang.t("SAVING…", "بيتحفظ…") else Lang.t("DOWNLOAD", "تحميل"),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Text(
            Lang.t(
                "This is Instagram's own page inside the app, opened by you. Play the story, then tap DOWNLOAD.",
                "دي صفحة انستجرام نفسها جوه التطبيق، وانت اللي فتحتها. شغّل الستوري وبعدين اضغط تحميل."
            ),
            color = TextMuted,
            fontSize = 10.5.sp,
            lineHeight = 15.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )
        val hint = message
        if (hint != null) {
            Text(
                hint,
                color = if (hint.startsWith("Saved")) Color(0xFF4ADE80) else Color(0xFFFF9AAE),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = Violet,
                trackColor = Color.White.copy(alpha = 0.08f)
            )
        }
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { context: Context ->
                WebView(context).apply {
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.setSupportMultipleWindows(false)
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            loading = false
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            runCatching { request?.url?.toString()?.let { remember(it) } }
                            return super.shouldInterceptRequest(view, request)
                        }
                    }
                    webRef = this
                    loadUrl(startUrl)
                }
            }
        )
    }
}

private fun isVideo(url: String): Boolean {
    val u = url.lowercase()
    return u.contains(".mp4") || u.contains("video/mp4") || u.contains("/o1/v/")
}

private fun isImage(url: String): Boolean {
    val u = url.lowercase()
    return u.contains(".jpg") || u.contains(".jpeg") || u.contains(".webp") || u.contains("/o1/r/")
}

/** Streams the address the page itself requested straight into the gallery. */
private fun save(ctx: Context, url: String): String {
    val video = isVideo(url)
    val name = "badran_story_" + System.currentTimeMillis() +
        if (video) ".mp4" else ".jpg"
    val mime = if (video) "video/mp4" else "image/jpeg"
    var conn: HttpURLConnection? = null
    return try {
        conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", Links.UA_DESKTOP)
        }
        val code = conn.responseCode
        if (code !in 200..299) return "The page didn't hand over the file (" + code + ")."
        conn.inputStream.use { input ->
            val ok = MediaSaver.publishStream(ctx, name, mime, input)
            if (ok) "Saved to your gallery." else "Couldn't save the file to your gallery."
        }
    } catch (t: Throwable) {
        "Couldn't save the file: " + (t.message ?: "unknown error")
    } finally {
        runCatching { conn?.disconnect() }
    }
}
