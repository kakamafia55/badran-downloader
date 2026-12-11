package com.badran.downloader

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import com.badran.downloader.ui.BadranTheme
import com.badran.downloader.ui.Ink

/**
 * The platform's own sign-in page in its own activity. Running it outside the main screen
 * keeps the WebView alive while the user logs in and stops it from being torn down by
 * screen transitions.
 */
class WebLoginActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val platform = intent.getStringExtra(EXTRA_PLATFORM) ?: "Instagram"
        setContent {
            BadranTheme {
                Surface(color = Ink) {
                    LoginScreen(
                        platform = platform,
                        onDone = { ok ->
                            setResult(if (ok) Activity.RESULT_OK else Activity.RESULT_CANCELED)
                            finish()
                        },
                        onBack = {
                            setResult(Activity.RESULT_CANCELED)
                            finish()
                        }
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_PLATFORM = "platform"
    }
}
