package com.badran.downloader

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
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
 * rendered, shows every item it found, and saves the one he picks.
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
    var picked by remember { mutableStateOf(-1) }

    fun add(url: String, video: Boolean, w: Int, h: Int) {
        val clean = url.trim()
        if (clean.isBlank() || clean.startsWith("data:")) return
        if (isChrome(clean)) return
        if (captured.size > 120) return
        val path = clean.substringBefore('?')
        if (captured.any { it.url.substringBefore('?') == path }) return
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

    fun chosen(): Captured? = captured.getOrNull(picked)

    fun saveAll() {
        val items = captured.toList()
        if (items.isEmpty()) return
        saving = true
        message = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                var ok = 0
                items.forEachIndexed { i, item ->
                    if (saveItemQuiet(ctx, item, i + 1)) ok++
                }
                ok
            }
            saving = false
            message = Lang.t(
                "Saved " + result + " of " + items.size + " to your gallery.",
                "اتحفظ " + result + " من " + items.size + " في المعرض."
            )
        }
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
                Lang.t("Post", "المنشور"),
                color = TextMain,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp
            )
            Spacer(Modifier.weight(1f))
            if (captured.size > 1) {
                TextButton(onClick = { saveAll() }, enabled = !saving) {
                    Text(
                        Lang.t("SAVE ALL", "حفظ الكل"),
                        color = Violet,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Button(
                onClick = {
                    val target = chosen() ?: captured.firstOrNull()
                    if (target == null) {
                        message = Lang.t(
                            "Nothing to save yet. Let the post load, then tap SAVE.",
                            "لسه مفيش حاجة تتحفظ. سيب المنشور يفتح وبعدين اضغط حفظ."
                        )
                        runCatching { Diag.write(ctx, "STORY", "save tapped with nothing captured") }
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
                    if (saving) Lang.t("SAVING…", "بيتحفظ…") else Lang.t("SAVE", "حفظ"),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Text(
            if (captured.isEmpty()) {
                Lang.t(
                    "This is the platform's own page, opened by you. Let the post load.",
                    "دي صفحة المنصة نفسها، وانت اللي فتحتها. سيب المنشور يفتح."
                )
            } else {
                Lang.t(
                    "Tap the one you want, then SAVE.",
                    "دوس على اللي عايزه وبعدين حفظ."
                )
            },
            color = TextMuted,
            fontSize = 10.5.sp,
            lineHeight = 15.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )
        val hint = message
        if (hint != null) {
            Text(
                hint,
                color = if (hint.startsWith("Saved") || hint.startsWith("اتحفظ")) Color(0xFF4ADE80)
                else Color(0xFFFF9AAE),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        if (captured.isNotEmpty()) {
            Text(
                Lang.t(
                    captured.size.toString() + " found · " + (picked + 1) + " selected",
                    captured.size.toString() + " موجودة · المختار " + (picked + 1)
                ),
                color = Color(0xFF4ADE80),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                items(captured.size) { i ->
                    val item = captured[i]
                    val isPicked = i == picked
                    Box(
                        Modifier
                            .padding(3.dp)
                            .size(72.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .then(
                                if (isPicked) Modifier.border(2.dp, Violet, RoundedCornerShape(10.dp))
                                else Modifier
                            )
                            .clickable { picked = i }
                    ) {
                        AsyncImage(
                            model = item.url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (item.video) {
                            Text(
                                "▶",
                                color = Color.White,
                                fontSize = 16.sp,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        Text(
                            (i + 1).toString(),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(3.dp)
                        )
                    }
                }
            }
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
 * Collects what a platform page draws without showing it: the page runs off screen, the app
 * reads the items it rendered, and the home screen shows them. Nothing is opened in front of
 * the user, and the page is closed as soon as the items arrive.
 */
@Composable
fun HiddenCollector(
    url: String,
    onUpdate: (List<Captured>) -> Unit,
    storyMode: Boolean = false
) {
    val captured = remember(url) { mutableStateListOf<Captured>() }
    val web = remember(url) { mutableStateOf<WebView?>(null) }

    fun add(u: String, video: Boolean, w: Int, h: Int) {
        val clean = u.trim()
        if (clean.isBlank() || clean.startsWith("data:")) return
        if (isChrome(clean)) return
        val path = clean.substringBefore('?')
        if (captured.any { it.url.substringBefore('?') == path }) return
        captured.add(Captured(clean, video, w, h))
        onUpdate(captured.toList())
    }

    LaunchedEffect(url) {
        repeat(28) {
            val attempt = it
            delay(700)
            // The page answers within a second or two when it answers at all, so the loop
            // leaves the moment something lands instead of waiting the whole window out.
            if (captured.isNotEmpty()) return@LaunchedEffect
            val view = web.value ?: return@repeat
            // Instagram sends /stories/<name>/ to the profile page: the viewer only opens
            // from the ring, so the first few passes press it and then look again.
            if (storyMode && attempt < 6) {
                runCatching {
                    view.evaluateJavascript(OPEN_STORY_JS) { raw ->
                        runCatching {
                            Diag.write(BadranAppHolder.ctx, "COLLECT", "ring " + (raw ?: "?"))
                        }
                    }
                }
            }
            if (storyMode && attempt == 3) {
                runCatching {
                    view.evaluateJavascript(REELS_JS) { raw ->
                        runCatching {
                            Diag.write(BadranAppHolder.ctx, "COLLECT", "reels " + (raw ?: "?"))
                        }
                    }
                }
            }
            if (storyMode && (attempt == 6 || attempt == 9 || attempt == 12)) {
                runCatching {
                    view.evaluateJavascript(REELS_READ_JS) { raw ->
                        runCatching {
                            val text = JSONTokener(raw ?: "").nextValue() as? String
                                ?: return@runCatching
                            Diag.write(
                                BadranAppHolder.ctx,
                                "COLLECT",
                                "reels answer " + text.take(90)
                            )
                            val obj = JSONTokener(text).nextValue() as? org.json.JSONObject
                                ?: return@runCatching
                            val arr = obj.optJSONArray("items") ?: return@runCatching
                            for (i in 0 until arr.length()) {
                                val o = arr.optJSONObject(i) ?: continue
                                val u = o.optString("u")
                                if (u.isBlank()) continue
                                add(u, o.optString("t") == "video", o.optInt("w"), o.optInt("h"))
                            }
                        }
                    }
                }
            }
            if (attempt == 5) {
                runCatching {
                    view.evaluateJavascript(PAGE_JS) { raw ->
                        runCatching {
                            Diag.write(BadranAppHolder.ctx, "COLLECT", "page " + (raw ?: "?"))
                        }
                    }
                }
            }
            runCatching {
                view.evaluateJavascript(CAPTURE_JS) { raw ->
                    runCatching {
                        val text = JSONTokener(raw ?: "").nextValue() as? String ?: return@runCatching
                        val arr = JSONTokener(text).nextValue() as? JSONArray ?: return@runCatching
                        if (arr.length() > 0) {
                            runCatching {
                                Diag.write(BadranAppHolder.ctx, "COLLECT", "attempt items=" + arr.length())
                            }
                        }
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val u = o.optString("u")
                            if (u.isBlank()) continue
                            add(u, o.optString("t") == "video", o.optInt("w"), o.optInt("h"))
                        }
                    }
                }
            }
        }
    }

    AndroidView(
        modifier = Modifier.size(1.dp),
        factory = { context: Context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.setSupportMultipleWindows(false)
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        // A profile page fetches every grid thumbnail it draws. In story mode the
                        // page is only a way in, so nothing it downloads on its own is an item.
                        if (storyMode) return super.shouldInterceptRequest(view, request)
                        runCatching {
                            val u = request?.url?.toString() ?: return@runCatching
                            if (isVideo(u)) add(u, true, 0, 0)
                            else if (isImage(u)) add(u, false, 0, 0)
                        }
                        return super.shouldInterceptRequest(view, request)
                    }

                    override fun onPageFinished(view: WebView?, u: String?) {
                        runCatching {
                            Diag.write(
                                context,
                                "COLLECT",
                                "loaded url=" + (u ?: "?") + " title=" + (view?.title ?: "?")
                            )
                        }
                    }
                }

                // The saved session has to be in this WebView's cookie jar before it asks for
                // the page, or Instagram answers with a profile or a login wall.
                var cookieCount = 0
                runCatching {
                    val header = Cookies.cookieHeader(context, "instagram.com")
                    if (!header.isNullOrBlank()) {
                        val jar = CookieManager.getInstance()
                        jar.setAcceptCookie(true)
                        header.split(";").forEach { pair ->
                            val name = pair.substringBefore("=").trim()
                            val value = pair.substringAfter("=", "").trim()
                            if (name.isNotBlank()) {
                                jar.setCookie("https://www.instagram.com", name + "=" + value)
                                jar.setCookie("https://instagram.com", name + "=" + value)
                                cookieCount++
                            }
                        }
                        jar.flush()
                    }
                }
                runCatching { Diag.write(context, "COLLECT", "session cookies set=" + cookieCount) }
                web.value = this
                loadUrl(url)
            }
        }
    )
}

/**
 * Reads what the page actually rendered. Instagram draws its posts with JavaScript, so the
 * raw HTML carries nothing; the drawn page always carries the image or the video element.
 */
private const val CAPTURE_JS = "(function(){var out=[];try{" +
    "var dlg=document.querySelector('div[role=\\\"dialog\\\"]');" +
    "var root=dlg?dlg:document.body;" +
    "function bad(u,w,h,alt,strict){if(!u)return true;if(u.indexOf('data:')===0)return true;" +
    "var s=(u+' '+(alt||'')).toLowerCase();" +
    "if(/avatar|profile_pic|s150x150|s320x320|s240x240|s640x640|emoji|rsrc\\.php|static\\.cdninstagram|favicon/.test(s))return true;" +
    "if(strict&&(w<600||h<600))return true;" +
    "return false;}" +
    "function inGrid(el){var p=el;for(var i=0;i<9&&p;i++){" +
    "if(p.tagName==='A'){var hr=p.getAttribute('href')||'';" +
    "if(hr.indexOf('/reel/')>=0||hr.indexOf('/p/')>=0||hr.indexOf('/tv/')>=0)return true;}" +
    "p=p.parentElement;}return false;}" +
    "function best(i){var set=i.getAttribute('srcset');" +
    "if(set){var parts=set.split(',');var top=null;var tw=0;" +
    "for(var k=0;k<parts.length;k++){var p=parts[k].trim().split(' ');" +
    "var w=parseInt((p[1]||'0').replace('w',''))||0;if(w>tw){tw=w;top=p[0];}}" +
    "if(top)return top;}" +
    "return i.currentSrc||i.src;}" +
    "root.querySelectorAll('img').forEach(function(i){" +
    "var s=best(i);var w=i.naturalWidth||i.width||0;var h=i.naturalHeight||i.height||0;" +
    "var alt=i.getAttribute('alt');" +
    "if(dlg){if(!bad(s,w,h,alt,false))out.push({u:s,t:'image',w:w,h:h});}" +
    "else if(!inGrid(i)&&!bad(s,w,h,alt,true))out.push({u:s,t:'image',w:w,h:h});});" +
    "root.querySelectorAll('video').forEach(function(v){" +
    "var s=v.currentSrc||v.src;var w=v.videoWidth||0;var h=v.videoHeight||0;" +
    "if(dlg){if(!bad(s,w,h,'',false))out.push({u:s,t:'video',w:w,h:h});}" +
    "else if(!bad(s,w,h,'',true))out.push({u:s,t:'video',w:w,h:h});});" +
    "root.querySelectorAll('video source').forEach(function(v){" +
    "var s=v.src;if(!dlg&&!bad(s,0,0,'',false))out.push({u:s,t:'video',w:0,h:0});});" +
    "}catch(e){}return JSON.stringify(out);})()""

/** Presses the account's story ring, which is the only way the viewer opens. */
private const val OPEN_STORY_JS = "(function(){try{" +
    "function press(el,label){var t=el;for(var k=0;k<6&&t;k++){" +
    "var role=t.getAttribute&&t.getAttribute('role');var tag=t.tagName;" +
    "if(role==='button'||tag==='BUTTON'||tag==='A'||(t.getAttribute&&t.getAttribute('tabindex')==='0')){" +
    "try{t.scrollIntoView({block:'center'});}catch(e){}" +
    "try{t.click();}catch(e){}" +
    "try{['pointerdown','mousedown','pointerup','mouseup'].forEach(function(n){" +
    "t.dispatchEvent(new MouseEvent(n,{bubbles:true,cancelable:true,view:window}));});}catch(e){}" +
    "return 'press '+label+'@'+tag;}t=t.parentElement;}" +
    "try{el.click();}catch(e){}return 'press '+label+'@raw';}" +
    "var c=[['hdr-canvas','header canvas'],['hdr-img','header img']," +
    "['story-alt','img[alt*=\\\"story\\\" i]'],['aria','[aria-label*=\\\"story\\\" i]']];" +
    "for(var i=0;i<c.length;i++){var el=document.querySelector(c[i][1]);" +
    "if(el){return press(el,c[i][0]);}}" +
    "return 'none hdr='+document.querySelectorAll('header img').length+' cv='+document.querySelectorAll('canvas').length;" +
    "}catch(e){return 'err';}})()"

/** Asks Instagram's own endpoint for the account's stories, from inside the signed-in page. */
private const val REELS_JS = "(function(){try{" +
    "var html=document.documentElement.innerHTML;var id=null;var m=" +
    "html.match(/\\\"profile_id\\\":\\\"(\\d+)/)||html.match(/\\\"user_id\\\":\\\"(\\d+)/)||" +
    "html.match(/\\\"id\\\":\\\"(\\d{6,})/);" +
    "if(m)id=m[1];" +
    "if(!id){window.__badranReels=JSON.stringify({e:'noid'});return 'noid';}" +
    "window.__badranReels='pending';" +
    "fetch('/api/v1/feed/reels_media/?reel_ids='+id,{credentials:'include'," +
    "headers:{'X-IG-App-ID':'936619743392459'}})" +
    ".then(function(r){return r.text();})" +
    ".then(function(t){try{var j=JSON.parse(t);var out=[];var reels=j.reels||{};" +
    "for(var k in reels){var items=reels[k].items||[];" +
    "for(var i=0;i<items.length;i++){var it=items[i];" +
    "if(it.video_versions&&it.video_versions.length){var v=it.video_versions[0];" +
    "out.push({u:v.url,t:'video',w:v.width||0,h:v.height||0});}" +
    "var cc=(it.image_versions2&&it.image_versions2.candidates)||[];" +
    "if(cc.length){out.push({u:cc[0].url,t:'image',w:cc[0].width||0,h:cc[0].height||0});}}}" +
    "window.__badranReels=JSON.stringify({n:out.length,st:(j.status||''),items:out});" +
    "}catch(e){window.__badranReels=JSON.stringify({e:'parse',b:(t||'').slice(0,100)});}})" +
    ".catch(function(e){window.__badranReels=JSON.stringify({e:'fetch'});});" +
    "return 'id '+id;}catch(e){return 'err';}})()"

/** Reads back what the endpoint answered. */
private const val REELS_READ_JS = "(function(){return (window.__badranReels||'none');})()"

/** What the page actually built, so an empty capture can be explained from the log. */
private const val PAGE_JS = "(function(){try{return JSON.stringify({" +
    "a:document.querySelectorAll('article').length," +
    "d:document.querySelectorAll('[role=\\\"dialog\\\"]').length," +
    "v:document.querySelectorAll('video').length," +
    "i:document.querySelectorAll('img').length," +
    "login:location.href.indexOf('accounts/login')>=0," +
    "u:location.href});}catch(e){return 'err';}})()"

/** Page furniture: avatars, icons and the tiny renditions a page also ships. */
fun isChrome(url: String): Boolean {
    val u = url.lowercase()
    return u.contains("s150x150") || u.contains("s320x320") || u.contains("s640x640") ||
        u.contains("profile_pic") || u.contains("rsrc.php") || u.contains("/static/") ||
        u.contains("avatar") || u.contains("emoji")
}

/** Writes one address to a file, so it can go through the same save path as a video. */
fun grabToFile(url: String, target: java.io.File, referer: String = "https://www.instagram.com/"): Boolean {
    var conn: HttpURLConnection? = null
    return try {
        conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", Links.UA_DESKTOP)
            setRequestProperty("Referer", referer)
        }
        if (conn.responseCode !in 200..299) return false
        conn.inputStream.use { input -> target.outputStream().use { out -> input.copyTo(out) } }
        target.length() > 0
    } catch (t: Throwable) {
        false
    } finally {
        runCatching { conn?.disconnect() }
    }
}

/** The address knows its own format; the query string does not. */
fun extensionOf(url: String, video: Boolean): String {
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

/** Saves one item without touching the screen, so a whole post can be written in turn. */
fun saveItemQuiet(ctx: Context, item: Captured, index: Int): Boolean {
    val name = "badran_story_" + System.currentTimeMillis() + "_" + index + "." +
        extensionOf(item.url, item.video)
    var conn: HttpURLConnection? = null
    return try {
        conn = (URL(item.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", Links.UA_DESKTOP)
            setRequestProperty("Referer", "https://www.instagram.com/")
        }
        if (conn.responseCode !in 200..299) return false
        conn.inputStream.use { input ->
            MediaSaver.publishStream(ctx, name, MediaSaver.mimeOf(name), input)
        }
    } catch (t: Throwable) {
        runCatching {
            Diag.write(ctx, "STORY", "save " + index + " failed: " + t.javaClass.simpleName)
        }
        false
    } finally {
        runCatching { conn?.disconnect() }
    }
}

/** Streams the address the page itself used straight into the gallery. */
private fun save(ctx: Context, item: Captured): String {
    val name = "badran_story_" + System.currentTimeMillis() + "." +
        extensionOf(item.url, item.video)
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
