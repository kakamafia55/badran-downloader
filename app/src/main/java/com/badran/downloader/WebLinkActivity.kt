package com.badran.downloader

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.fragment.app.FragmentActivity

/**
 * Instagram (and sometimes TikTok) answer a share link with a page that jumps to the real
 * post through JavaScript, which no plain HTTP call can follow. This opens that page in a
 * WebView, watches where it lands, and hands the post address back to the app.
 */
class WebLinkActivity : FragmentActivity() {

    private var done = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val start = intent.getStringExtra(EXTRA_URL)
        if (start.isNullOrBlank()) {
            finishWith(null)
            return
        }
        val web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.userAgentString =
                "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) " +
                    "Chrome/124.0.0.0 Mobile Safari/537.36"
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val next = request?.url?.toString()
                    if (next != null && Links.looksLikePost(next)) {
                        finishWith(next)
                        return true
                    }
                    return false
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    if (url != null && Links.looksLikePost(url)) finishWith(url)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    if (url != null && Links.looksLikePost(url)) finishWith(url)
                }
            }
            loadUrl(start)
        }
        setContentView(web)
        Handler(Looper.getMainLooper()).postDelayed({ if (!done) finishWith(null) }, 15000)
    }

    private fun finishWith(url: String?) {
        if (done) return
        done = true
        val data = Intent().putExtra(EXTRA_RESULT, url ?: "")
        setResult(if (url.isNullOrBlank()) Activity.RESULT_CANCELED else Activity.RESULT_OK, data)
        finish()
    }

    companion object {
        const val EXTRA_URL = "link_url"
        const val EXTRA_RESULT = "link_result"
    }
}
