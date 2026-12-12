package com.badran.downloader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import com.badran.downloader.ui.BadranTheme
import com.badran.downloader.ui.Ink

/**
 * Opens one platform page (a story) in the app's own browser, on the user's tap.
 * Nothing is opened on his behalf and no saved cookie file is touched.
 */
class StoryActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL).orEmpty()
        if (url.isBlank()) {
            finish()
            return
        }
        setContent {
            BadranTheme {
                Surface(color = Ink) {
                    StoryScreen(startUrl = url, onBack = { finish() })
                }
            }
        }
    }

    companion object {
        const val EXTRA_URL = "url"
    }
}
