package com.badran.downloader

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import com.badran.downloader.ui.Ink
import com.badran.downloader.ui.TextMain
import com.badran.downloader.ui.TextMuted
import com.badran.downloader.ui.Violet

/**
 * The platform's own login page inside the app. The user types their password into
 * Instagram/Facebook, never into a form of ours. When they come back we keep the
 * resulting session cookies on the device for the extractor.
 */
@Composable
fun LoginScreen(platform: String, onDone: (Boolean) -> Unit, onBack: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val host = Cookies.hostFor(platform) ?: "instagram.com"
    val startUrl = Cookies.loginUrl(platform)
    var lastUrl by remember { mutableStateOf(startUrl) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var loadedOnce by remember { mutableStateOf(false) }
    var webRef by remember { mutableStateOf<WebView?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var sessionReady by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf<String?>(null) }
    var resultOk by remember { mutableStateOf(false) }

    // A WebView that never reports back must not leave a silent blank screen.
    LaunchedEffect(startUrl) {
        delay(15000)
        if (!loadedOnce) {
            loading = false
            failed = true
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
                "Sign in to $platform",
                color = TextMain,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp
            )
            Spacer(Modifier.weight(1f))
            if (resultText == null) {
                Button(
                    onClick = {
                        val saved = Cookies.save(
                            ctx,
                            host,
                            listOf(lastUrl, startUrl) + Cookies.cookieUrls(platform)
                        )
                        val session = Cookies.signedIn(ctx, host)
                        Diag.write(
                            ctx,
                            "COOKIES",
                            "after sign-in " + Cookies.summary(ctx, host) +
                                " saved=" + saved + " session=" + session
                        )
                        resultOk = session
                        resultText = if (session) {
                            "Signed in to $platform. The session is saved on this device."
                        } else {
                            "Sign-in didn't finish: " + Cookies.missingReason(ctx, host) +
                                ". Wait for the feed to load, then tap DONE again."
                        }
                    },
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet),
                    modifier = Modifier.padding(4.dp)
                ) {
                    Text("DONE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            } else {
                TextButton(
                    onClick = { onDone(resultOk) },
                    modifier = Modifier.padding(4.dp)
                ) {
                    Text(
                        if (resultOk) "BACK TO SETTINGS" else "BACK",
                        color = if (resultOk) Color(0xFF4ADE80) else Violet,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
        val result = resultText
        if (result != null) {
            Text(
                result,
                color = if (resultOk) Color(0xFF4ADE80) else Color(0xFFFF9AAE),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        val hint = notice
        if (hint != null) {
            Text(
                hint,
                color = Color(0xFFFF9AAE),
                fontSize = 10.5.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }
        Text(
            if (failed) "Couldn't reach $platform. Check your internet, then go back and try again."
            else if (loading) "Loading $platform's page…"
            else if (sessionReady) "Signed in. Tap DONE."
            else "This is $platform's own page. Your password never touches the app.",
            color = when {
                failed -> Color(0xFFFF9AAE)
                sessionReady -> Color(0xFF4ADE80)
                else -> TextMuted
            },
            fontSize = 10.5.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                .background(Violet.copy(alpha = 0.12f))
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text(
                "Use your phone number, email or username to sign in.",
                color = TextMain,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "Google blocks its sign-in button inside apps. " +
                    "If $platform only offers Google, open the page in your browser instead - " +
                    "but the app can't keep that session.",
                color = TextMuted,
                fontSize = 9.5.sp,
                lineHeight = 13.sp
            )
            TextButton(
                onClick = {
                    runCatching {
                        ctx.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(startUrl)
                            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                Text("Open in my browser instead", color = Violet, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (loading && !failed) {
            androidx.compose.material3.LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = Violet,
                trackColor = Color.White.copy(alpha = 0.08f)
            )
        }
        if (failed) {
            Button(
                onClick = {
                    failed = false
                    loading = true
                    loadedOnce = false
                    webRef?.reload()
                },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Violet),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            ) { Text("TRY AGAIN", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold) }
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
                    settings.setSupportMultipleWindows(false)
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                            loading = true
                            failed = false
                            if (url != null) lastUrl = url
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            loading = false
                            loadedOnce = true
                            if (url != null) lastUrl = url
                            val target = url ?: return
                            val pastLogin = !target.contains("accounts/login") &&
                                !target.contains("/login") &&
                                !target.contains("challenge")
                            if (!pastLogin) return
                            // Keep the jar current on every page: the session cookie lands late.
                            runCatching {
                                Cookies.save(ctx, host, listOf(target, startUrl) + Cookies.cookieUrls(platform))
                                val ok = Cookies.signedIn(ctx, host)
                                if (ok != sessionReady) {
                                    Diag.write(
                                        ctx,
                                        "COOKIES",
                                        "page finished " + Cookies.summary(ctx, host) + " session=" + ok
                                    )
                                }
                                sessionReady = ok
                                if (ok) notice = null
                            }
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: android.webkit.WebResourceRequest?,
                            error: android.webkit.WebResourceError?
                        ) {
                            if (request?.isForMainFrame == true) {
                                loading = false
                                failed = true
                            }
                        }
                    }
                    webRef = this
                    loadUrl(startUrl)
                }
            }
        )
    }
}
