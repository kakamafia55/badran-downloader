package com.badran.downloader

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
            Button(
                onClick = {
                    val saved = Cookies.save(
                        ctx,
                        host,
                        listOf(lastUrl, startUrl) + Cookies.cookieUrls(platform)
                    )
                    onDone(saved)
                },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Violet),
                modifier = Modifier.padding(4.dp)
            ) {
                Text("DONE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Text(
            "This is $platform's own page. Your password never touches the app.",
            color = TextMuted,
            fontSize = 10.5.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )
        AndroidView(
            modifier = Modifier.weight(1f),
            factory = { context: Context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.userAgentString = settings.userAgentString
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (url != null) lastUrl = url
                        }
                    }
                    loadUrl(startUrl)
                }
            }
        )
    }
}
