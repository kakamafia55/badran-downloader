package com.badran.downloader

import android.content.Context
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
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONTokener

/** One thing the page offered: an image or a video, with the size the page reported. */
data class Captured(val url: String, val video: Boolean, val w: Int, val h: Int)

/**
 * The platform page opened by the user, in the app's own browser, with the session he
 * already created. The page renders exactly as it does for him, and the app reads what it
 * rendered - the image or video address - then saves that. Nothing is fetched on his behalf.
 */
@Composable
fun StoryScreen(startUrl: String, onBack: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val captured = remember { mutableStateListOf<Captured>() }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var webRef by remember { mutableStateOf<WebView?>(null) }
    var lastLogged by remember { mutableStateOf(-1) }

    fun add(url: String, video: Boolean, w: Int, h: Int) {
        val clean = url.trim()
        if (clean.isBlank() || clean.startsWith("data:")) return
        if (captured.size > 120) return
        if (captured.any { it.url == clean }) return
        captured.add(Captured(clean, video, w, h))
        val videos = captured.count { it.video }
        if (captured.size != lastLogged) {
            lastLogged = captured.size
            runCatching {
                Diag.write(
                    ctx,
                    "STORY",
                    "media " + captured.size + " (video=" + videos + ", image=" +
                        (captured.size - videos) + ")"
                )
            }
        }
    }

    fun best(): Captured? {
        val videos = captured.filter { it.video }
        if (videos.isNotEmpty()) return videos.maxByOrNull { it.w * it.h } ?: videos.first()
        return captured.filterNot { it.video }.maxByOrNull { it.w * it.h } ?: captured.firstOrNull()
    }

    fun readPage(view: WebView?) {
        view ?: return
        runCatching {
            view.evaluateJavascript(CAPTURE_JS) { raw ->
                runCatching {
                    val text = JSONTokener(raw ?: "").nextValue() as? String ?: return@runCatching
                    val arr = JSONTokener(text).nextValue() as? JSONArray ?: return@runCatching
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val u = o.optString("u")
                        if (u.isBlank()) continue
                        add(
                            url = u,
                            video = o.optString("t") == "video",
                            w = o.optInt("w"),
                            h = o.optInt("h")
                        )
                    }
                }
            }
        }
    }

    // The page draws after it loads, so keep asking while the screen is open.
    LaunchedEffect(startUrl) {
        repeat(30) {
            delay(1200)
            readPage(webRef)
        }
    }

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
                        runCatching { Diag.write(ctx, "STORY", "download tapped with nothing captured") }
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
                "This is the platform's own page inside the app, opened by you. Play the story, then tap DOWNLOAD.",
                "دي صفحة المنصة نفسها جوه التطبيق، وانت اللي فتحتها. شغّل الستوري وبعدين اضغط تحميل."
            ),
            color = TextMuted,
            fontSize = 10.5.sp,
            lineHeight = 15.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )
        Text(
            if (captured.isEmpty()) {
                Lang.t("Looking for the media on this page…", "بيدور على الميديا في الصفحة…")
            } else {
                Lang.t(
                    captured.size.toString() + " ready to save",
                    captured.size.toString() + " جاهزة للحفظ"
                )
            },
            color = if (captured.isEmpty()) TextMuted else Color(0xFF4ADE80),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )
        val hint = message
        if (hint != null) {
            Text(
                hint,
                color = if (hint.startsWith("Saved") || hint.startsWith("اتحفظت")) Color(0xFF4ADE80)
                else Color(0xFFFF9AAE),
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
                            readPage(view)
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            runCatching {
                                val u = request?.url?.toString() ?: return@runCatching
                                if (isVideo(u)) add(u, true, 0, 0)
                                else if (isImage(u)) add(u, false, 0, 0)
                            }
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

/**
 * Reads what the page actually rendered. Instagram draws its posts with JavaScript, so the
 * raw HTML carries nothing; the drawn page always carries the image or the video element.
 */
private const val CAPTURE_JS = "(function(){var out=[];try{" +
    "document.querySelectorAll('meta[property=\"og:image\"],meta[property=\"og:video\"]').forEach(function(m){" +
    "if(m.content)out.push({u:m.content,t:m.getAttribute('property')==='og:video'?'video':'image',w:0,h:0});});" +
    "document.querySelectorAll('img').forEach(function(i){" +
    "var s=i.currentSrc||i.src;if(s)out.push({u:s,t:'image',w:i.naturalWidth||i.width||0,h:i.naturalHeight||i.height||0});});" +
    "document.querySelectorAll('video').forEach(function(v){" +
    "var s=v.currentSrc||v.src;if(s)out.push({u:s,t:'video',w:v.videoWidth||0,h:v.videoHeight||0});});" +
    "document.querySelectorAll('video source').forEach(function(s){" +
    "if(s.src)out.push({u:s.src,t:'video',w:0,h:0});});" +
    "}catch(e){}return JSON.stringify(out);})()"

/** The address knows its own format; the query string does not. */
private fun extensionOf(url: String, video: Boolean): String {
    val path = url.substringBefore('?').substringBefore('#')
    val ext = path.substringAfterLast('.', "").lowercase()
    if (ext in setOf("mp4", "jpg", "jpeg", "png", "webp", "mov", "m4v")) {
        return if (ext == "jpeg") "jpg" else ext
    }
    return if (video) "mp4" else "jpg"
}

private fun isVideo(url: String): Boolean {
    val u = url.lowercase()
    return u.contains(".mp4") || u.contains("video/mp4") || u.contains("/o1/v/")
}

private fun isImage(url: String): Boolean {
    val u = url.lowercase()
    return u.contains(".jpg") || u.contains(".jpeg") || u.contains(".webp") || u.contains("/o1/r/")
}

/** Streams the address the page itself used straight into the gallery. */
private fun save(ctx: Context, item: Captured): String {
    val ext = extensionOf(item.url, item.video)
    val name = "badran_story_" + System.currentTimeMillis() + "." + ext
    val mime = MediaSaver.mimeOf(name)
    var conn: HttpURLConnection? = null
    return try {
        conn = (URL(item.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", Links.UA_DESKTOP)
            setRequestProperty("Referer", "https://www.instagram.com/")
        }
        val code = conn.responseCode
        runCatching {
            Diag.write(ctx, "STORY", "save " + code + " " + item.url.take(110))
        }
        if (code !in 200..299) {
            return Lang.t(
                "The page didn't hand over the file (" + code + ").",
                "الصفحة ما سلمتش الملف (" + code + ")."
            )
        }
        conn.inputStream.use { input ->
            val ok = MediaSaver.publishStream(ctx, name, mime, input)
            if (ok) {
                Lang.t("Saved to your gallery.", "اتحفظت في المعرض.")
            } else {
                Lang.t("Couldn't save the file to your gallery.", "ما قدرتش أحفظ الملف في المعرض.")
            }
        }
    } catch (t: Throwable) {
        Lang.t(
            "Couldn't save the file: " + (t.message ?: "unknown error"),
            "ما قدرتش أحفظ الملف: " + (t.message ?: "خطأ غير معروف")
        )
    } finally {
        runCatching { conn?.disconnect() }
    }
}
