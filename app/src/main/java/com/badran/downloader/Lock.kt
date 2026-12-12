package com.badran.downloader

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.badran.downloader.ui.Ink
import com.badran.downloader.ui.Surface1
import com.badran.downloader.ui.TextMain
import com.badran.downloader.ui.TextMuted
import com.badran.downloader.ui.Violet

/**
 * The biometric service answers over IPC, and on some phones that call blocks the main thread
 * long enough to freeze the screen on the way back from the background, so the answer is cached.
 */
@Volatile
private var lockAvailableCache: Boolean? = null

/** True when this phone can actually do a biometric or device-credential check. */
fun lockAvailable(ctx: android.content.Context): Boolean {
    lockAvailableCache?.let { return it }
    val allowed = BiometricManager.Authenticators.BIOMETRIC_WEAK or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    val ok = runCatching {
        BiometricManager.from(ctx).canAuthenticate(allowed) == BiometricManager.BIOMETRIC_SUCCESS
    }.getOrDefault(false)
    lockAvailableCache = ok
    return ok
}

/** Cached answer, or null when it has not been computed yet. Never blocks on IPC. */
fun lockAvailableCached(ctx: android.content.Context): Boolean? = lockAvailableCache

/** Warms the cache off the main thread so the first screen never waits for it. */
fun warmLockAvailability(ctx: android.content.Context) {
    if (lockAvailableCache != null) return
    Thread({ runCatching { lockAvailable(ctx) } }, "badran-lock").apply { isDaemon = true }.start()
}

fun promptUnlock(activity: FragmentActivity, onSuccess: () -> Unit, onFail: (String) -> Unit) {
    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onFail(errString.toString())
            }
        }
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Badran Downloader")
        .setSubtitle("Unlock to open your downloads")
        .setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        .build()
    prompt.authenticate(info)
}

@Composable
fun LockScreen(onUnlock: () -> Unit) {
    val ctx = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    val activity = ctx as? FragmentActivity
    var prompted by remember { mutableStateOf(false) }

    // Ask for the fingerprint the moment the screen appears, without an extra tap.
    androidx.compose.runtime.LaunchedEffect(activity) {
        if (activity != null && !prompted) {
            prompted = true
            kotlinx.coroutines.delay(350)
            runCatching {
                promptUnlock(activity, onSuccess = { onUnlock() }, onFail = { message = it })
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Ink), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(28.dp)
        ) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(Surface1),
                contentAlignment = Alignment.Center
            ) {
                Text("🔒", fontSize = 26.sp)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Badran Downloader",
                color = TextMain,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                message ?: "Unlock to see your downloads",
                color = TextMuted,
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    if (activity == null) {
                        onUnlock()
                    } else {
                        promptUnlock(activity, onSuccess = { onUnlock() }, onFail = { message = it })
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Violet)
            ) {
                Text(
                    if (message == null) "Unlock" else "Try again",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
