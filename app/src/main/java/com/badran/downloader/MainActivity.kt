package com.badran.downloader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import android.graphics.Bitmap
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import coil.compose.AsyncImage
import com.badran.downloader.ui.BadranTheme
import com.badran.downloader.ui.Blue
import com.badran.downloader.ui.BrandBrush
import com.badran.downloader.ui.Green
import com.badran.downloader.ui.Ink
import com.badran.downloader.ui.Surface1
import com.badran.downloader.ui.TextMain
import com.badran.downloader.ui.TextMuted
import com.badran.downloader.ui.Violet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class MainActivity : FragmentActivity() {

    private var sharedUrl by mutableStateOf<String?>(null)
    private var locked by mutableStateOf(false)
    private var backgroundedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        // One system-owned splash: it holds until the first screen is composed, then fades out.
        val splash = installSplashScreen()
        splash.setKeepOnScreenCondition { !firstFrameReady }
        splash.setOnExitAnimationListener { view ->
            view.view.animate().alpha(0f).setDuration(200L).withEndAction { view.remove() }.start()
        }
        super.onCreate(savedInstanceState)
        BadranAppHolder.ctx = applicationContext
        DownloadService.ensureChannel(this)
        readShare(intent)
        AppTheme.mode.value = Prefs.themeMode(this)
        Lang.current.value = Prefs.language(this)
        locked = Prefs.appLock(this) && lockAvailable(this) && !sessionUnlocked
        setContent {
            val dark = when (AppTheme.mode.value) {
                "light" -> false
                "dark" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            BadranTheme(dark = dark) {
                Surface(color = Ink, modifier = Modifier.fillMaxSize()) {
                    if (locked) {
                        LockScreen(onUnlock = {
                            locked = false
                            sessionUnlocked = true
                        })
                    } else {
                        AppRoot(sharedUrl)
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Leaving for a share sheet, a picker or the installer must not re-lock the app;
        // only real time away does, and the wait is configurable.
        if (!isChangingConfigurations && Prefs.appLock(this) && lockAvailable(this)) {
            backgroundedAt = System.currentTimeMillis()
        }
    }

    override fun onStart() {
        val started = System.currentTimeMillis()
        super.onStart()
        // Nothing here may touch the biometric service on the main thread: on some phones that
        // call takes long enough to freeze the screen on the way back from the background.
        if (!Prefs.appLock(this) || lockAvailableCached(this) == false) return
        val away = if (backgroundedAt == 0L) Long.MAX_VALUE
        else System.currentTimeMillis() - backgroundedAt
        if (away >= Prefs.lockTimeout(this) * 1000L) locked = true
        Diag.write(this, "RESUME", "onStart " + (System.currentTimeMillis() - started) + "ms")
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readShare(intent)
    }

    companion object {
        const val PASTE_LINK = "com.badran.downloader.PASTE_LINK"

        /** Flipped by the first composition, so the splash leaves when the app is actually drawn. */
        @Volatile
        internal var firstFrameReady = false

        /** Survives a rotation or a theme change, so turning the phone doesn't re-ask for a fingerprint. */
        @Volatile
        private var sessionUnlocked = false
    }

    private fun readShare(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            sharedUrl = intent.getStringExtra(Intent.EXTRA_TEXT)
        }
        // Long-press shortcut on the launcher icon: take whatever link is on the clipboard.
        if (intent?.action == PASTE_LINK) {
            runCatching {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                sharedUrl = cm.primaryClip?.getItemAt(0)?.text?.toString()
            }
        }
    }
}

/**
 * Turns what the user typed for account stories into the page to read: a bare name becomes
 * the stories page, a full link is taken as it is. Anything else returns null so the screen
 * can say what it wants instead of opening a page that cannot exist.
 */
private fun storiesPage(platform: String, input: String): String? {
    val raw = input.trim()
    if (raw.isEmpty()) return null
    if (raw.startsWith("http://") || raw.startsWith("https://")) return raw
    val name = raw.trimStart('@').trim().trimEnd('/')
    if (!name.matches(Regex("[A-Za-z0-9._]{1,40}"))) return null
    return when (platform) {
        "Facebook" -> "https://www.facebook.com/stories/" + name + "/"
        "TikTok" -> "https://www.tiktok.com/@" + name
        else -> "https://www.instagram.com/stories/" + name + "/"
    }
}

private fun storyPage(input: String): String? {
    val raw = input.trim()
    if (raw.isEmpty()) return null
    if (raw.startsWith("http://") || raw.startsWith("https://")) {
        // A pasted profile link carries query junk (?cnvx=...) and sometimes a /stories/
        // segment. The account name is what matters; a post or share link is kept untouched.
        val uri = runCatching { java.net.URI(raw) }.getOrNull() ?: return raw
        val host = (uri.host ?: "").lowercase()
        if (!host.endsWith("instagram.com")) return raw
        val parts = (uri.path ?: "").trim('/').split('/').filter { it.isNotBlank() }
        val name = when {
            parts.size >= 2 && parts[0] == "stories" -> parts[1]
            parts.size == 1 && parts[0].lowercase() !in
                setOf("p", "reel", "reels", "share", "explore", "tv", "accounts") -> parts[0]
            else -> ""
        }
        if (name.isBlank()) return raw
        return "https://www.instagram.com/stories/" + name + "/"
    }
    val cleaned = raw.trimStart('@').trim()
        .removePrefix("instagram.com/stories/")
        .removePrefix("www.instagram.com/stories/")
        .trimEnd('/')
        .trimStart('@')
    if (!cleaned.matches(Regex("[A-Za-z0-9._]{1,40}"))) return null
    return "https://www.instagram.com/stories/" + cleaned + "/"
}

private fun firstUrl(text: String): String {
    val match = Regex("https?://\\S+").find(text)
    return match?.value ?: text.trim()
}

/** A finished download ready to hand to another app: uri, mime and file name. */
private data class SharePayload(val uri: android.net.Uri, val mime: String, val name: String)

private fun sharePayload(ctx: android.content.Context, item: DownloadItem): SharePayload? = runCatching {
    val path = item.path
    val file = path?.let { java.io.File(it) }?.takeIf { it.exists() && it.length() > 0L }
    val uri: android.net.Uri
    if (file != null) {
        val provider = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
        val readable = runCatching {
            ctx.contentResolver.openInputStream(provider)?.use { it.read() } != null
        }.getOrDefault(false)
        if (!readable) return@runCatching null
        uri = provider
    } else {
        uri = item.contentUri?.let { android.net.Uri.parse(it) } ?: return@runCatching null
    }
    val name = (item.savedTo ?: path ?: item.title).substringAfterLast('/')
    // The mime must describe the bytes actually handed over, never the button the user pressed.
    var mime = MediaSaver.mimeOf(name.ifBlank { item.title })
    if (mime == "application/octet-stream") mime = if (item.audioOnly) "audio/mpeg" else "video/mp4"
    if (!item.audioOnly && file != null) {
        val realVideo = runCatching { MediaCheck.hasVideo(file) }.getOrDefault(false)
        Diag.write(ctx, "SHARE", name + " video=" + realVideo + " mime=" + mime)
        if (mime == "video/webm" || mime == "application/octet-stream") mime = "video/mp4"
    }
    SharePayload(uri, mime, name)
}.getOrNull()

/** Cached: the package manager call is IPC and the share sheet asks on every recomposition. */
private val installedCache = java.util.Collections.synchronizedMap(HashMap<String, Boolean>())

private fun appInstalled(ctx: android.content.Context, pkg: String): Boolean {
    installedCache[pkg]?.let { return it }
    val installed = runCatching {
        ctx.packageManager.getPackageInfo(pkg, 0)
        true
    }.getOrElse { e ->
        // Android 11+ hides packages that are not in <queries>; say which one so it can be seen.
        Diag.write(ctx, "SHARE", "not visible: " + pkg + " (" + (e.javaClass.simpleName) + ")")
        false
    }
    installedCache[pkg] = installed
    return installed
}

private const val IG_PACKAGE = "com.instagram.android"
private const val FB_PACKAGE = "com.facebook.katana"

/** Which hand-off a target needs: a plain send, or one of the story extras. */
private const val TIKTOK_PACKAGE = "com.zhiliaoapp.musically"

private fun shareToPackage(
    ctx: android.content.Context,
    item: DownloadItem,
    pkg: String,
    storyExtra: String? = null
) {
    val payload = sharePayload(ctx, item) ?: return
    shareFileToPackage(ctx, payload, pkg, storyExtra, item)
}

/** Hands one prepared file to one package. Shared by normal sends and prepared story files. */
private fun shareFileToPackage(
    ctx: android.content.Context,
    payload: SharePayload,
    pkg: String,
    storyExtra: String? = null,
    item: DownloadItem? = null
) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        setPackage(pkg)
        type = payload.mime
        putExtra(Intent.EXTRA_STREAM, payload.uri)
        putExtra(Intent.EXTRA_TITLE, payload.name)
        clipData = android.content.ClipData.newRawUri(payload.name, payload.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (storyExtra != null) putExtra(storyExtra, true)
    }
    runCatching { ctx.grantUriPermission(pkg, payload.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    val ok = runCatching {
        ctx.startActivity(intent)
        true
    }.getOrDefault(false)
    Diag.write(
        ctx,
        "SHARE",
        "to=" + pkg + " type=" + payload.mime + " extra=" + (storyExtra ?: "-") + " ok=" + ok
    )
    if (!ok && item != null) {
        // No activity took it: fall back to the system chooser so nothing dies silently.
        shareItem(ctx, item)
    }
}

/** Story hand-off after StoryPrep has produced an MP4 that Instagram/Facebook will accept. */
private fun sharePreparedStory(
    ctx: android.content.Context,
    prep: StoryPrep.Prepared,
    pkg: String,
    storyExtra: String,
    item: DownloadItem
) {
    val file = prep.file ?: return
    val uri = runCatching {
        FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
    }.getOrNull() ?: return
    val name = if (prep.original) {
        (item.savedTo ?: item.path ?: "video.mp4").substringAfterLast('/')
    } else {
        (item.title.ifBlank { "story" }) + ".mp4"
    }
    shareFileToPackage(ctx, SharePayload(uri, "video/mp4", name), pkg, storyExtra, item)
}

/** Launcher icon of an installed app, drawn to a bitmap for the in-app share sheet. */
private fun appIconBitmap(ctx: android.content.Context, pkg: String): androidx.compose.ui.graphics.ImageBitmap? =
    runCatching {
        val drawable = ctx.packageManager.getApplicationIcon(pkg)
        val size = 144
        val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        bitmap.asImageBitmap()
    }.getOrNull()

/** One app button in the in-app share sheet. */
@Composable
private fun ShareAppButton(
    label: String,
    icon: androidx.compose.ui.graphics.ImageBitmap?,
    fallback: androidx.compose.ui.graphics.vector.ImageVector,
    iconSize: Dp = 46.dp,
    width: Dp = 72.dp,
    onClick: () -> Unit
) {
    Column(
        Modifier.width(width).clip(RoundedCornerShape(16.dp)).clickable { onClick() }.padding(3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (icon != null) {
            androidx.compose.foundation.Image(
                bitmap = icon,
                contentDescription = label,
                modifier = Modifier.size(iconSize).clip(CircleShape)
            )
        } else {
            Box(
                Modifier.size(iconSize).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(fallback, contentDescription = label, tint = TextMuted, modifier = Modifier.size(iconSize / 2))
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            label,
            fontSize = 9.sp,
            color = TextMuted,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun StoryPill(label: String, onClick: () -> Unit) {
    Text(
        label,
        fontSize = 9.5.sp,
        color = Violet,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Violet.copy(alpha = 0.14f))
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 5.dp)
    )
}

/** A small share menu that opens right above (or below) the share button it belongs to. */
@Composable
private fun SharePopup(
    anchor: androidx.compose.ui.geometry.Rect,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val density = LocalDensity.current
    val provider = remember(anchor) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val margin = with(density) { 8.dp.roundToPx() }
                val w = popupContentSize.width
                val h = popupContentSize.height
                val centre = ((anchor.left + anchor.right) / 2f).toInt()
                var x = centre - w / 2
                val maxX = (windowSize.width - w - margin).coerceAtLeast(margin)
                x = x.coerceIn(margin, maxX)
                val above = (anchor.top - h - margin).toInt()
                val y = if (above >= margin) {
                    above
                } else {
                    (anchor.bottom + margin).toInt()
                        .coerceAtMost((windowSize.height - h - margin).coerceAtLeast(margin))
                }
                return IntOffset(x, y)
            }
        }
    }
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = {
            shown = false
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ onDismiss() }, 120L)
        },
        properties = PopupProperties(focusable = true)
    ) {
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.85f, animationSpec = tween(150)),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.85f, animationSpec = tween(120))
        ) {
            content()
        }
    }
}

private fun shareItem(ctx: android.content.Context, item: DownloadItem) {
    runCatching {
        val path = item.path
        val file = path?.let { java.io.File(it) }?.takeIf { it.exists() && it.length() > 0L }
        val uri: android.net.Uri
        if (file != null) {
            // Make sure the provider path really covers this file, and that it is readable.
            val readable = runCatching {
                ctx.contentResolver.openInputStream(
                    FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
                )?.use { it.read() } != null
            }.getOrDefault(false)
            if (!readable) return
            uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
        } else {
            uri = item.contentUri?.let { android.net.Uri.parse(it) } ?: return
        }

        val name = (item.savedTo ?: path ?: item.title).substringAfterLast('/')
        // The mime must describe the bytes actually handed over, never the button the user pressed.
        var mime = MediaSaver.mimeOf(name.ifBlank { item.title })
        if (mime == "application/octet-stream") {
            mime = if (item.audioOnly) "audio/mpeg" else "video/mp4"
        }
        if (!item.audioOnly && file != null) {
            // Informational only: the container check never decides what the user may share.
            val realVideo = runCatching { MediaCheck.hasVideo(file) }.getOrDefault(false)
            Diag.write(ctx, "SHARE", name + " video=" + realVideo + " mime=" + mime)
            if (mime == "video/webm" || mime == "application/octet-stream") mime = "video/mp4"
        }

        fun base(): Intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, name)
            putExtra(Intent.EXTRA_SUBJECT, name)
            // Clip data is what actually carries the read grant to the receiving app.
            clipData = android.content.ClipData.newRawUri(name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        fun direct(pkg: String): Intent {
            // The chooser can drop the read grant, so each direct target gets it explicitly.
            runCatching {
                ctx.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            return base().apply { setPackage(pkg) }
        }

        val directTargets = listOf(
            "com.whatsapp",
            "com.whatsapp.w4b",
            "com.facebook.katana",
            "com.instagram.android",
            "org.telegram.messenger"
        ).filter { pkg ->
            runCatching { ctx.packageManager.getPackageInfo(pkg, 0); true }.getOrDefault(false)
        }.map { direct(it) }.toTypedArray()

        val chooser = Intent.createChooser(base(), "Share").apply {
            putExtra(Intent.EXTRA_INITIAL_INTENTS, directTargets)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(chooser)
    }
}

private fun formatSize(bytes: Long?): String {
    if (bytes == null || bytes <= 0) return ""
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) String.format("%.1f GB", mb / 1024) else String.format("%.1f MB", mb)
}

@Composable
private fun AppRoot(initialUrl: String?) {
    LaunchedEffect(Unit) { MainActivity.firstFrameReady = true }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val items by Repo.items.collectAsState()
    val updatePhase by Updater.state.phase.collectAsState()
    val updateProgress by Updater.state.percent.collectAsState()
    val updateRead by Updater.state.readBytes.collectAsState()
    val updateTotal by Updater.state.totalBytes.collectAsState()
    val updateReason by Updater.state.reason.collectAsState()

    var tab by remember { mutableStateOf(0) }
    var url by remember { mutableStateOf("") }
    var info by remember { mutableStateOf<MediaInfo?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<MediaFormat?>(null) }
    var audioOnly by remember { mutableStateOf(false) }
    var engineVersion by remember { mutableStateOf("…") }
    var browserOpen by remember { mutableStateOf(false) }
    var connected by remember { mutableStateOf(listOf<String>()) }
    var saveFolder by remember { mutableStateOf<String?>(null) }
    var clipboardUrl by remember { mutableStateOf<String?>(null) }
    var batchInfo by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<DownloadItem?>(null) }
    var renameText by remember { mutableStateOf("") }
    var storageOpen by remember { mutableStateOf(false) }
    var statsOpen by remember { mutableStateOf(false) }
    var statusesOpen by remember { mutableStateOf(false) }
    var audioQualityState by remember { mutableStateOf(Prefs.audioQuality(ctx)) }
    var lockTick by remember { mutableStateOf(0) }
    var appLockState by remember { mutableStateOf(Prefs.appLock(ctx)) }
    var lockTimeoutSec by remember { mutableStateOf(Prefs.lockTimeout(ctx)) }
    val loginLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch {
                connected = withContext(Dispatchers.IO) {
                    listOfNotNull(
                        "Instagram".takeIf { Cookies.signedIn(ctx, "instagram.com") },
                        "Facebook".takeIf { Cookies.signedIn(ctx, "facebook.com") },
                        "TikTok".takeIf { Cookies.signedIn(ctx, "tiktok.com") }
                    )
                }
            }
        }
    }
    val folderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            Repo.setChosenFolder(ctx, uri.toString())
            saveFolder = uri.toString()
        }
    }
    val probeCache = remember { mutableMapOf<String, Pair<Long, MediaInfo>>() }

    // "What's new" once per installed version.
    var whatsNew by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    fun dismissWhatsNew() {
        ctx.getSharedPreferences("badran", 0).edit().putString("seen_version", AppInfo.VERSION).apply()
        whatsNew = emptyList()
    }
    LaunchedEffect(Unit) {
        val seen = ctx.getSharedPreferences("badran", 0).getString("seen_version", null)
        if (seen != AppInfo.VERSION) whatsNew = Changelog.notes(AppInfo.VERSION)
    }
    if (whatsNew.isNotEmpty()) {
        Dialog(onDismissRequest = { dismissWhatsNew() }) {
            Column(
                Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Surface1)
                    .padding(20.dp)
            ) {
                Text(
                    Lang.t("What's new", "الجديد في التحديث") + " · " + AppInfo.VERSION,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextMain
                )
                Spacer(Modifier.height(12.dp))
                whatsNew.take(8).forEach { (en, ar) ->
                    Row(Modifier.padding(bottom = 9.dp)) {
                        Box(
                            Modifier
                                .padding(top = 6.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(Violet)
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            Lang.t(en, ar),
                            fontSize = 12.sp,
                            color = TextMuted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { dismissWhatsNew() },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        Lang.t("Got it", "تمام"),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
    var cacheBytes by remember { mutableStateOf(Repo.cacheSize(ctx)) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var pendingUpdate by remember { mutableStateOf<Updater.Release?>(null) }

    var showQuality by remember { mutableStateOf(false) }
    var showPlatforms by remember { mutableStateOf(false) }
    var errorDetail by remember { mutableStateOf<String?>(null) }
    var showErrorDetail by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf<DownloadItem?>(null) }
    var collectUrl by remember { mutableStateOf<String?>(null) }
    var found by remember { mutableStateOf<List<Captured>>(emptyList()) }
    var collecting by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<Set<String>>(emptySet()) }
    var grabMessage by remember { mutableStateOf<String?>(null) }
    var playlist by remember { mutableStateOf<List<Engine.PlaylistEntry>?>(null) }
    var playlistPicked by remember { mutableStateOf<Set<String>>(emptySet()) }
    var playlistLoading by remember { mutableStateOf(false) }
    var playlistQuality by remember { mutableStateOf("1080") }
    var searchOpen by remember { mutableStateOf(false) }
    var storiesOpen by remember { mutableStateOf(false) }
    var storiesPlatform by remember { mutableStateOf("") }
    var storiesName by remember { mutableStateOf("") }
    var storiesNote by remember { mutableStateOf<String?>(null) }
    var previewUrl by remember { mutableStateOf<String?>(null) }
    var previewTitle by remember { mutableStateOf("") }
    var clipPromptDone by remember { mutableStateOf(false) }

    fun startCollect(link: String, emptyMessage: String? = null) {
        collectUrl = link
        found = emptyList()
        picked = emptySet()
        grabMessage = null
        collecting = true
        runCatching { Diag.write(ctx, "COLLECT", "start " + link.take(110)) }
        scope.launch {
            delay(18000)
            if (collecting && found.isEmpty()) {
                collecting = false
                collectUrl = null
                runCatching { Diag.write(ctx, "COLLECT", "nothing captured for " + link.take(110)) }
                error = emptyMessage ?: Lang.t(
                    "This link gave the app no photos or videos. It may be private, or the app may not read it.",
                    "الرابط ده مادّاش للتطبيق صور ولا فيديو. ممكن يكون خاص، أو التطبيق مش قادر يقراه."
                )
            }
        }
    }

    fun downloadPicked() {
        val chosen = found.filter { picked.contains(it.url) }
        if (chosen.isEmpty()) return
        grabMessage = Lang.t("Saving…", "بيتحفظ…")
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                var saved = 0
                chosen.forEachIndexed { i, item ->
                    val name = "badran_" + System.currentTimeMillis() + "_" + (i + 1) + "." +
                        extensionOf(item.url, item.video)
                    val file = java.io.File(ctx.cacheDir, name)
                    if (grabToFile(item.url, file)) {
                        val published = MediaSaver.publish(ctx, file)
                        Repo.recordSaved(
                            ctx = ctx,
                            url = item.url,
                            title = Lang.t(
                                if (item.video) "Instagram video" else "Instagram photo",
                                if (item.video) "فيديو انستجرام" else "صورة انستجرام"
                            ),
                            thumb = item.url,
                            platform = Repo.platformOf(url),
                            sizeBytes = file.length(),
                            savedTo = published.displayPath,
                            contentUri = published.contentUri
                        )
                        saved++
                    }
                }
                saved
            }
            grabMessage = Lang.t(
                "Saved " + ok + " of " + chosen.size + " to your gallery.",
                "اتحفظ " + ok + " من " + chosen.size + " في المعرض."
            )
            picked = emptySet()
        }
    }

    fun probe(target: String) {
        val typed = target.trim()
        // A name on its own is not a link: it is an account, and the stories page is what
        // the user means. Without this the engine is handed "name" and answers "not a URL".
        if (typed.isNotEmpty() && !typed.contains(".") && !typed.contains("/") &&
            !typed.contains(" ") && typed.matches(Regex("@?[A-Za-z0-9._]{1,40}"))
        ) {
            val page = storyPage(typed)
            if (page != null) {
                url = page
                error = null
                runCatching { Diag.write(ctx, "STORY", "bare name in the link box -> " + page) }
                startCollect(
                    page,
                    Lang.t(
                        "This account has no active story right now.",
                        "الحساب ده مالوش ستوري نشط دلوقتي."
                    )
                )
                return
            }
        }
        val link = firstUrl(target)
        if (link.isBlank()) return
        url = link
        loading = true
        error = null
        info = null
        val cached = probeCache[link]
        if (cached != null && System.currentTimeMillis() - cached.first < 10 * 60 * 1000L) {
            info = cached.second
            selected = cached.second.videoFormats.firstOrNull()
            audioOnly = false
            loading = false
            return
        }
        if (Repo.isYouTube(link) && (link.contains("list=") || link.contains("/playlist"))) {
            loading = true
            playlistLoading = true
            error = null
            scope.launch {
                val entries = withContext(Dispatchers.IO) {
                    runCatching { Engine.playlist(link) }
                }
                loading = false
                playlistLoading = false
                entries.onSuccess { list ->
                    if (list.isEmpty()) {
                        error = Lang.t(
                        "This playlist is empty, or YouTube didn't list it.",
                        "البلاي ليست فاضي، أو يوتيوب مقالش محتواه."
                    )
                    } else {
                        playlist = list
                        playlistPicked = list.map { it.url }.toSet()
                    }
                }
                entries.onFailure {
                    error = it.message ?: Lang.t("Couldn't read this playlist", "مقدرتش أقرا البلاي ليست")
                    errorDetail = (it as? EngineError)?.detail
                }
            }
            return
        }
        scope.launch {
            // Resolution is plain HTTP only: no page is ever opened for the user's account.
            val usable = withTimeoutOrNull(25_000L) {
                val resolved = withContext(Dispatchers.IO) { Links.resolve(link) }
                runCatching { Diag.write(ctx, "LINK", link + " -> " + resolved) }
                resolved
            } ?: link
            val result = withTimeoutOrNull(120_000L) {
                withContext(Dispatchers.IO) {
                    runCatching { Engine.ensureReady(ctx) }
                    runCatching { Engine.probe(usable) }
                }
            }
            loading = false
            if (result == null) {
                error = Lang.t(
                    "The platform took too long to answer. Check your internet and try again.",
                    "المنصة اتأخرت في الرد. اتأكد من النت وجرب تاني."
                )
                errorDetail = null
                return@launch
            }
            result.onSuccess { found ->
                // YouTube is handled like every other platform now: no special refusal.
                info = found
                selected = found.videoFormats.firstOrNull()
                audioOnly = false
                probeCache[link] = System.currentTimeMillis() to found
            }
            engineVersion = withContext(Dispatchers.IO) { Engine.engineVersion() }
            result.onFailure {
                val platform = Repo.platformOf(link)
                if (platform == "Instagram" || platform == "Facebook") {
                    // No page is put in front of the user: the post is read off screen and
                    // its photos appear under the fetch box.
                    error = null
                    errorDetail = null
                    startCollect(link)
                } else {
                    error = it.message ?: Lang.t("Couldn't read this link", "مقدرتش أقرا الرابط ده")
                    errorDetail = (it as? EngineError)?.detail
                    showErrorDetail = false
                }
            }
        }
    }

    fun downloadMany(text: String): Boolean {
        val links = Regex("https?://\\S+").findAll(text).map { it.value }.distinct().toList()
        if (links.size < 2) return false
        loading = true
        error = null
        batchInfo = "Adding " + links.size + " links…"
        scope.launch {
            val added = withContext(Dispatchers.IO) {
                var n = 0
                links.forEach { link ->
                    runCatching {
                        Engine.ensureReady(ctx)
                        val found = Engine.probe(link)
                        val best = found.videoFormats.firstOrNull()
                        Repo.enqueue(ctx, found, best, false, best?.label ?: "Auto")
                        n++
                    }
                }
                n
            }
            loading = false
            batchInfo = if (added > 0) "Added " + added + " link(s) to the queue"
            else "None of these links could be read"
            if (added > 0) tab = 1
        }
        return true
    }

    LaunchedEffect(Unit) {
        val prepared = withContext(Dispatchers.IO) {
            runCatching { Engine.ensureReady(ctx) }
            if (Engine.needsEngineRefresh(ctx)) {
                runCatching { Engine.updateEngine() }
                Engine.markEngineChecked(ctx)
            }
            listOfNotNull(
                "Instagram".takeIf { Cookies.has(ctx, "instagram.com") },
                "Facebook".takeIf { Cookies.has(ctx, "facebook.com") },
                "TikTok".takeIf { Cookies.has(ctx, "tiktok.com") }
            )
        }
        connected = prepared
        saveFolder = withContext(Dispatchers.IO) { Repo.chosenFolder(ctx) }
        runCatching {
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val text = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
            val found = Regex("https?://\\S+").find(text)?.value
            if (!found.isNullOrBlank()) clipboardUrl = found
        }
        engineVersion = withContext(Dispatchers.IO) { Engine.engineVersion() }
        pendingUpdate = withContext(Dispatchers.IO) {
            runCatching { Updater.availableUpdate(ctx) }.getOrNull()
        }
    }

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank()) {
            tab = 0
            probe(initialUrl)
        }
    }

    val canGoBack = playing != null || browserOpen || info != null || statsOpen ||
        showPlatforms || showQuality || tab != 0
    BackHandler(enabled = canGoBack) {
        when {
            statsOpen -> statsOpen = false
            playing != null -> playing = null
            browserOpen -> browserOpen = false
            info != null -> info = null
            showPlatforms -> showPlatforms = false
            showQuality -> showQuality = false
            tab != 0 -> tab = 0
        }
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            val current = info
            val nowPlaying = playing
            val route = when {
                nowPlaying != null -> "player"
                browserOpen -> "browser"
                storageOpen -> "storage"
                statsOpen -> "stats"
                statusesOpen -> "statuses"
                current != null -> "result"
                tab == 0 -> "home"
                tab == 1 -> "downloads"
                showPlatforms -> "platforms"
                else -> "settings"
            }
            Crossfade(targetState = route, animationSpec = tween(220), label = "screen") { r ->
                when (r) {
                    "player" -> nowPlaying?.let { now ->
                        PlayerScreen(
                            item = now,
                            onBack = { playing = null },
                            onDelete = {
                                Repo.remove(now.id)
                                playing = null
                            },
                            onRename = {
                                renameTarget = now
                                renameText = (now.savedTo ?: now.title).substringAfterLast('/').substringBeforeLast('.')
                            }
                        )
                    }

                    "stats" -> StatsScreen(items = items, onBack = { statsOpen = false })

                    "statuses" -> StatusScreen(onBack = { statusesOpen = false })

                    "storage" -> StorageScreen(
                        items = items,
                        onBack = { storageOpen = false },
                        onDelete = { Repo.remove(it.id) },
                        onDeleteAll = { items.filter { it.status == DStatus.DONE }.forEach { d -> Repo.remove(d.id) } },
                        onPlay = { playing = it }
                    )

                    "browser" -> BrowserScreen(
                        startUrl = url,
                        onDownload = { link ->
                            browserOpen = false
                            probe(link)
                        },
                        onBack = { browserOpen = false }
                    )

                    "result" -> current?.let { c ->
                        ResultScreen(
                            info = c,
                            selected = selected,
                            audioOnly = audioOnly,
                            onPickFormat = { selected = it; audioOnly = false },
                            onPickAudio = { audioOnly = true },
                            onDownload = {
                                Repo.enqueue(
                                    ctx = ctx,
                                    info = c,
                                    format = if (audioOnly) c.audioFormats.firstOrNull() else selected,
                                    audioOnly = audioOnly,
                                    quality = if (audioOnly) "Audio" else (selected?.label ?: "Auto")
                                )
                                tab = 1
                                info = null
                            },
                            onOpenOriginal = {
                                runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(c.url))) }
                            },
                            onBack = { info = null },
                            onOpenQuality = { showQuality = true },
                            onPreview = {
                                previewUrl = c.previewUrl
                                previewTitle = c.title
                            },
                            saveLabel = if (saveFolder == null) {
                                Lang.t("Gallery + Downloads/Badran", "المعرض + Downloads/Badran")
                            } else {
                                Lang.t("Gallery + your folder", "المعرض + مجلدك")
                            },
                            onChooseFolder = { folderLauncher.launch(null) }
                        )
                    }

                    "home" -> HomeScreen(
                        url = url,
                        onUrlChange = { url = it },
                        loading = loading,
                        error = error,
                        onProbe = { if (!downloadMany(url)) probe(url) },
                        collecting = collecting,
                        found = found,
                        picked = picked,
                        onTogglePick = { link ->
                            picked = if (picked.contains(link)) picked - link else picked + link
                        },
                        onDownloadPicked = { downloadPicked() },
                        grabMessage = grabMessage,
                        onPaste = {
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val text = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                            if (text.isNotBlank()) {
                                url = firstUrl(text)
                                probe(text)
                            }
                        },
                        items = items,
                        updateStatus = updateStatus,
                        errorDetail = errorDetail,
                        showErrorDetail = showErrorDetail,
                        onToggleDetails = { showErrorDetail = !showErrorDetail },
                        onOpenBrowser = { browserOpen = true },
                        clipboardUrl = clipboardUrl,
                        batchInfo = batchInfo,
                        onUseClipboard = {
                            val link = clipboardUrl
                            if (link != null) {
                                url = link
                                probe(link)
                                clipboardUrl = null
                            }
                        },
                        engineVersion = engineVersion,
                        onOpenSearch = { searchOpen = true },
                        onOpenStories = {
                            storiesOpen = !storiesOpen
                            storiesNote = null
                        },
                        storiesOpen = storiesOpen,
                        storiesPlatform = storiesPlatform,
                        storiesName = storiesName,
                        storiesNote = storiesNote,
                        onPickStoriesPlatform = {
                            storiesPlatform = it
                            storiesNote = null
                        },
                        onStoriesName = { storiesName = it },
                        onCloseStories = {
                            storiesOpen = false
                            storiesPlatform = ""
                            storiesName = ""
                            storiesNote = null
                        },
                        onStartStories = {
                            val page = storiesPage(storiesPlatform, storiesName)
                            if (page == null) {
                                storiesNote = Lang.t(
                                    "Type the account name without spaces, or paste the full link.",
                                    "اكتب اسم الحساب من غير مسافات، أو الصق الرابط كامل."
                                )
                            } else {
                                val platform = storiesPlatform
                                storiesNote = null
                                storiesOpen = false
                                storiesName = ""
                                runCatching {
                                    Diag.write(ctx, "STORY", platform + " " + page)
                                }
                                error = null
                                startCollect(
                                    page,
                                    Lang.t(
                                        "No stories came from this account. Check the name, or that the account has an active story.",
                                        "مفيش ستوري طلعت من الحساب ده. اتأكد من الاسم، أو إن الحساب عنده ستوري نشط."
                                    )
                                )
                            }
                        },
                        onPlay = { playing = it }
                    )

                    "downloads" -> DownloadsScreen(
                        list = items,
                        onPlay = { playing = it },
                        onRetry = { Repo.retry(ctx, it.id) },
                        onShare = { shareItem(ctx, it) },
                        onOpenStats = { statsOpen = true }
                    )

                    "platforms" -> PlatformScreen(
                        onBack = { showPlatforms = false },
                        engineVersion = engineVersion,
                        connected = connected,
                        onConnect = { platform ->
                            loginLauncher.launch(
                                Intent(ctx, WebLoginActivity::class.java)
                                    .putExtra(WebLoginActivity.EXTRA_PLATFORM, platform)
                            )
                        }
                    )

                    else -> SettingsScreen(
                        engineVersion = engineVersion,
                        cacheBytes = cacheBytes,
                        onClearCache = { cacheBytes = 0L; Repo.clearCache(ctx) },
                        onUpdateEngine = {
                            scope.launch {
                                withContext(Dispatchers.IO) { runCatching { Engine.updateEngine() } }
                                engineVersion = Engine.engineVersion()
                            }
                        },
                        onOpenPlatforms = { showPlatforms = true },
                        connected = connected,
                        onConnect = { platform ->
                            loginLauncher.launch(
                                Intent(ctx, WebLoginActivity::class.java)
                                    .putExtra(WebLoginActivity.EXTRA_PLATFORM, platform)
                            )
                        },
                        saveFolder = saveFolder,
                        onChooseFolder = { folderLauncher.launch(null) },
                        storageLabel = filesLabel(items.count { it.status == DStatus.DONE }) +
                            " · " +
                            formatSize(items.filter { it.status == DStatus.DONE }.sumOf { it.sizeBytes }),
                        onToggleLanguage = {
                            val next = if (Lang.isArabic) "en" else "ar"
                            Lang.current.value = next
                            Prefs.setLanguage(ctx, next)
                        },
                        onCycleTheme = {
                            val next = when (AppTheme.mode.value) {
                                "system" -> "light"
                                "light" -> "dark"
                                else -> "system"
                            }
                            AppTheme.mode.value = next
                            Prefs.setThemeMode(ctx, next)
                        },
                        audioQuality = audioQualityState,
                        onCycleAudioQuality = {
                            val next = when (Prefs.audioQuality(ctx)) {
                                "Best" -> "320"
                                "320" -> "192"
                                "192" -> "128"
                                else -> "Best"
                            }
                            Prefs.setAudioQuality(ctx, next)
                            audioQualityState = next
                        },
                        onOpenStorage = { storageOpen = true },
                        onOpenStats = { statsOpen = true },
                        themeMode = AppTheme.mode.value,
                        onToggleLock = {
                            if (!appLockState && !lockAvailable(ctx)) {
                                error = Lang.t(
                                    "This phone has no fingerprint or screen lock set up.",
                                    "الموبايل مافيهوش بصمة ولا قفل شاشة متسجل."
                                )
                            } else {
                                Prefs.setAppLock(ctx, !appLockState)
                                appLockState = !appLockState
                                lockTick++
                            }
                        },
                        onOpenStatuses = { statusesOpen = true },
                        appLockOn = appLockState,
                        lockTimeoutSec = lockTimeoutSec,
                        onCycleLockTimeout = {
                            val next = when {
                                lockTimeoutSec >= 300 -> 30L
                                lockTimeoutSec >= 60 -> 300L
                                else -> 60L
                            }
                            Prefs.setLockTimeout(ctx, next)
                            lockTimeoutSec = next
                        },
                        onSignOut = { platform ->
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    Cookies.hostFor(platform)?.let { Cookies.clearSession(ctx, it) }
                                }
                                connected = withContext(Dispatchers.IO) {
                                    listOfNotNull(
                                        "Instagram".takeIf { Cookies.has(ctx, "instagram.com") },
                                        "Facebook".takeIf { Cookies.has(ctx, "facebook.com") },
                                        "TikTok".takeIf { Cookies.has(ctx, "tiktok.com") }
                                    )
                                }
                            }
                        }
                    )
                }
            }

            val collectorUrl = collectUrl
            if (collectorUrl != null) {
                HiddenCollector(
                    url = collectorUrl,
                    storyMode = collectorUrl.contains("/stories/"),
                    onUpdate = { list ->
                        if (list.isNotEmpty() && collecting) {
                            collecting = false
                            runCatching {
                                Diag.write(
                                    ctx,
                                    "COLLECT",
                                    "captured=" + list.size + " from " + collectorUrl.take(110)
                                )
                            }
                        }
                        found = list
                    }
                )
            }

            val currentInfo = info
            val list = playlist
            if (list != null) {
                PlaylistSheet(
                    entries = list,
                    picked = playlistPicked,
                    onToggle = { link ->
                        playlistPicked =
                            if (playlistPicked.contains(link)) playlistPicked - link
                            else playlistPicked + link
                    },
                    onAll = { playlistPicked = list.map { it.url }.toSet() },
                    onNone = { playlistPicked = emptySet() },
                    quality = playlistQuality,
                    onPickQuality = { playlistQuality = it },
                    onDownload = {
                        val chosen = list.filter { playlistPicked.contains(it.url) }
                        val audio = playlistQuality == "mp3"
                        val height = playlistQuality.toIntOrNull() ?: 1080
                        val preset = MediaFormat(
                            "q:" + height, height.toString() + "p", "mp4", null, "fixed", false
                        )
                        chosen.forEach { entry ->
                            Repo.enqueue(
                                ctx = ctx,
                                info = MediaInfo(
                                    url = entry.url,
                                    title = entry.title,
                                    uploader = "YouTube",
                                    thumbnail = null,
                                    durationSec = entry.seconds,
                                    videoFormats = if (audio) emptyList() else listOf(preset),
                                    audioFormats = emptyList()
                                ),
                                format = if (audio) null else preset,
                                audioOnly = audio,
                                quality = if (audio) "MP3" else height.toString() + "p"
                            )
                        }
                        playlist = null
                        playlistPicked = emptySet()
                        tab = 1
                    },
                    onDismiss = { playlist = null }
                )
            }

            if (showQuality && currentInfo != null) {
                QualitySheet(
                    info = currentInfo,
                    selected = selected,
                    audioOnly = audioOnly,
                    onPickFormat = { selected = it; audioOnly = false; showQuality = false },
                    onPickAudio = {
                        audioOnly = true
                        selected = currentInfo.audioFormats.firstOrNull()
                        showQuality = false
                    },
                    onDismiss = { showQuality = false }
                )
            }
        }
    val previewLink = previewUrl
    if (previewLink != null) {
        Dialog(
            onDismissRequest = { previewUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            PreviewScreen(
                url = previewLink,
                title = previewTitle,
                onClose = { previewUrl = null }
            )
        }
    }

    if (!clipPromptDone && clipboardUrl != null) {
        val clip = clipboardUrl ?: ""
        Dialog(onDismissRequest = { clipPromptDone = true }) {
            Column(
                Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Surface1)
                    .padding(20.dp)
            ) {
                Text(
                    Lang.t("Download this link?", "تحمّله؟"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextMain
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    Repo.platformOf(clip) + " · " + clip.take(46),
                    color = TextMuted,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = { clipPromptDone = true }, modifier = Modifier.weight(1f)) {
                        Text(
                            Lang.t("Not now", "بعدين"),
                            color = TextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            clipPromptDone = true
                            probe(clip)
                            clipboardUrl = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            Lang.t("Download", "حمّل"),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (searchOpen) {
        SearchDialog(
            onClose = { searchOpen = false },
            onPick = { entry ->
                Repo.enqueue(
                    ctx = ctx,
                    info = MediaInfo(
                        url = entry.url,
                        title = entry.title,
                        uploader = "YouTube",
                        thumbnail = null,
                        durationSec = entry.seconds,
                        videoFormats = emptyList(),
                        audioFormats = emptyList()
                    ),
                    format = null,
                    audioOnly = false,
                    quality = "Auto"
                )
                searchOpen = false
                tab = 1
            }
        )
    }

    if (false) {
        StoriesDialog(
            onClose = { storiesOpen = false },
            onGo = { typed ->
                storiesOpen = false
                val link = storyPage(typed)
                if (link != null) {
                    runCatching { Diag.write(ctx, "STORY", "typed=" + typed + " url=" + link) }
                    error = null
                    // The same off-screen page read that already works for photo posts.
                    startCollect(
                        link,
                        Lang.t(
                            "This account has no active story right now. If it does, open Instagram once in the app and try again.",
                            "الحساب ده مالوش ستوري نشط دلوقتي. لو عنده، افتح انستجرام مرة من التطبيق وجرب تاني."
                        )
                    )
                } else {
                    error = Lang.t(
                        "Type the account name only, like muhamedbaraan, or paste the full stories link.",
                        "اكتب اسم الحساب بس، زي muhamedbaraan، أو الصق رابط الستوري كامل."
                    )
                }
            }
        )
    }

        val subScreen = playing != null || browserOpen || storageOpen || statsOpen ||
            statusesOpen || showPlatforms
        if (!subScreen) BottomBar(tab) { target ->
            // A tab press always wins over whatever sub-screen was open: without this the
            // route keeps pointing at that sub-screen and the bar looks dead.
            info = null
            showPlatforms = false
            storageOpen = false
            statsOpen = false
            statusesOpen = false
            browserOpen = false
            playing = null
            tab = target
        }
    }

    val renaming = renameTarget
    if (renaming != null) {
        Dialog(onDismissRequest = { renameTarget = null }) {
            Column(
                Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Surface1)
                    .padding(20.dp)
            ) {
                Text(Lang.t("Rename file", "غيّر اسم الملف"), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = TextMain)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Violet,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                        focusedContainerColor = Ink,
                        unfocusedContainerColor = Ink,
                        focusedTextColor = TextMain,
                        unfocusedTextColor = TextMain
                    )
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { renameTarget = null }, modifier = Modifier.weight(1f)) {
                        Text(Lang.t("Cancel", "إلغاء"), color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            val target = renaming
                            Repo.rename(ctx, target.id, renameText)
                            renameTarget = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet),
                        modifier = Modifier.weight(1f)
                    ) { Text(Lang.t("Save", "حفظ"), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    val release = pendingUpdate
    if (release != null) {
        Dialog(onDismissRequest = { if (updatePhase != "downloading") pendingUpdate = null }) {
            Column(
                Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Surface1)
                    .padding(20.dp)
            ) {
                Text("Update available", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = TextMain)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Badran Downloader " + release.version + " · " + formatSize(release.sizeBytes),
                    fontSize = 12.sp,
                    color = TextMuted,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(14.dp))
                when (updatePhase) {
                    "downloading" -> {
                        LinearProgressIndicator(
                            progress = { updateProgress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = Violet,
                            trackColor = Color.White.copy(alpha = 0.10f)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Downloading " + updateProgress + "% · " +
                                (updateRead / (1024 * 1024)) + " of " + (updateTotal / (1024 * 1024)) + " MB",
                            fontSize = 11.sp,
                            color = TextMuted,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "You can close the app - the download keeps going and the notification tells you when it is ready.",
                            fontSize = 10.sp,
                            color = TextMuted,
                            lineHeight = 14.sp
                        )
                    }
                    "ready" -> {
                        Text(
                            "Downloaded. Android will ask you to confirm the install.",
                            fontSize = 11.5.sp,
                            color = TextMuted,
                            lineHeight = 17.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                runCatching {
                                    Updater.installApk(
                                        ctx,
                                        Updater.targetFile(ctx, release.version)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Violet),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("INSTALL", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp) }
                    }
                    "error" -> {
                        val reason = updateReason
                        val message = when (reason) {
                            "http403" -> "GitHub is limiting update requests right now. Try again in a few minutes."
                            "http404" -> "This update file is no longer on GitHub. Install it from the releases page."
                            "space" -> "Not enough free space for the update (" + formatSize(release.sizeBytes) + ")."
                            "incomplete" -> "The download stopped before it finished. Tap try again to resume it."
                            "storage" -> "The update file couldn't be saved on this phone."
                            "redirects" -> "GitHub kept redirecting the download. Use the releases page instead."
                            else -> "Couldn't download the update. Check your connection and try again."
                        }
                        Text(
                            message,
                            fontSize = 11.5.sp,
                            color = Color(0xFFFF9AAE),
                            lineHeight = 17.sp
                        )
                        if (reason != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Reason: " + reason,
                                fontSize = 9.5.sp,
                                color = Color(0xFF7E849C)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                runCatching {
                                    ctx.startActivity(
                                        Intent(Intent.ACTION_VIEW, android.net.Uri.parse(Updater.releasesPage()))
                                    )
                                }
                            }
                        ) {
                            Text(
                                "Open the releases page",
                                color = Violet,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = {
                                Updater.state.reset()
                                ctx.startForegroundService(
                                    Intent(ctx, DownloadService::class.java)
                                        .setAction(DownloadService.ACTION_UPDATE)
                                        .putExtra(DownloadService.EXTRA_URL, release.apkUrl)
                                        .putExtra(DownloadService.EXTRA_VERSION, release.version)
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Violet),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("TRY AGAIN", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp) }
                    }
                    else -> {
                        Button(
                            onClick = {
                                Updater.state.reset()
                                ctx.startForegroundService(
                                    Intent(ctx, DownloadService::class.java)
                                        .setAction(DownloadService.ACTION_UPDATE)
                                        .putExtra(DownloadService.EXTRA_URL, release.apkUrl)
                                        .putExtra(DownloadService.EXTRA_VERSION, release.version)
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Violet),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("UPDATE NOW", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        TextButton(onClick = { pendingUpdate = null }, modifier = Modifier.fillMaxWidth()) {
                            Text("Later", color = TextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomBar(tab: Int, onTab: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Surface1)
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(24.dp))
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavItem("Home", Icons.Filled.Home, tab == 0) { onTab(0) }
        NavItem("Downloads", Icons.Filled.Download, tab == 1) { onTab(1) }
        NavItem("Settings", Icons.Filled.Settings, tab == 2) { onTab(2) }
    }
}

@Composable
private fun NavItem(label: String, icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(if (active) Violet else TextMuted, label = "navTint")
    val pill by animateColorAsState(
        if (active) Violet.copy(alpha = 0.13f) else Color.Transparent,
        label = "navPill"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(pill)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, color = tint, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp)
    }
}

/**
 * The brand card, with one violet light that keeps travelling around its edge: a quiet loading
 * cue that runs the whole time the screen is open.
 */
@Composable
private fun HeroBanner() {
    val travel = rememberInfiniteTransition(label = "hero")
    val phase by travel.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "phase"
    )
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
    ) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
        val span = widthPx.coerceAtLeast(1f)
        val start = Offset((phase * 2.4f - 0.7f) * span, 0f)
        val brush = Brush.linearGradient(
            colors = listOf(
                Violet.copy(alpha = 0.12f),
                Violet.copy(alpha = 0.95f),
                Blue.copy(alpha = 0.65f),
                Violet.copy(alpha = 0.12f)
            ),
            start = start,
            end = Offset(start.x + span * 0.55f, span * 0.35f)
        )
        Image(
            painter = androidx.compose.ui.res.painterResource(id = R.drawable.hero_logo),
            contentDescription = "Badran Downloader",
            modifier = Modifier.fillMaxWidth(),
            contentScale = ContentScale.FillWidth
        )
        Box(
            Modifier
                .matchParentSize()
                .border(1.6.dp, brush, RoundedCornerShape(22.dp))
        )
        BrandRing(Modifier.matchParentSize())
    }
}

/**
 * The light that runs around the name: a short bright segment travelling the outline of the
 * wordmark, on and on, while the screen is open. The little bar under the name becomes the
 * start of that loop.
 */
@Composable
private fun BrandRing(modifier: Modifier) {
    val travel = rememberInfiniteTransition(label = "ring")
    val phase by travel.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing)),
        label = "ringPhase"
    )
    Canvas(modifier) {
        val left = size.width * 0.400f
        val top = size.height * 0.235f
        val right = size.width * 0.860f
        val bottom = size.height * 0.735f
        val rect = androidx.compose.ui.geometry.Rect(left, top, right, bottom)
        val radius = CornerRadius(size.height * 0.10f, size.height * 0.10f)
        // A quiet outline, so the loop reads as one continuous line.
        drawRoundRect(
            color = Violet.copy(alpha = 0.16f),
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = radius,
            style = Stroke(width = 2.dp.toPx())
        )
        val outline = Path().apply { addRoundRect(RoundRect(rect, radius)) }
        val measure = PathMeasure().apply { setPath(outline, false) }
        val length = measure.length
        if (length <= 0f) return@Canvas
        val segment = length * 0.20f
        val head = phase * length
        val light = Path()
        measure.getSegment(head, minOf(head + segment, length), light, true)
        if (head + segment > length) {
            measure.getSegment(0f, (head + segment) - length, light, true)
        }
        drawPath(
            path = light,
            brush = Brush.linearGradient(listOf(Violet, Blue)),
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}


/** The official marks, as paths, so nothing is drawn by hand. */
private const val IG_PATH = "M7.0301.084c-1.2768.0602-2.1487.264-2.911.5634-.7888.3075-1.4575.72-2.1228 1.3877-.6652.6677-1.075 1.3368-1.3802 2.127-.2954.7638-.4956 1.6365-.552 2.914-.0564 1.2775-.0689 1.6882-.0626 4.947.0062 3.2586.0206 3.6671.0825 4.9473.061 1.2765.264 2.1482.5635 2.9107.308.7889.72 1.4573 1.388 2.1228.6679.6655 1.3365 1.0743 2.1285 1.38.7632.295 1.6361.4961 2.9134.552 1.2773.056 1.6884.069 4.9462.0627 3.2578-.0062 3.668-.0207 4.9478-.0814 1.28-.0607 2.147-.2652 2.9098-.5633.7889-.3086 1.4578-.72 2.1228-1.3881.665-.6682 1.0745-1.3378 1.3795-2.1284.2957-.7632.4966-1.636.552-2.9124.056-1.2809.0692-1.6898.063-4.948-.0063-3.2583-.021-3.6668-.0817-4.9465-.0607-1.2797-.264-2.1487-.5633-2.9117-.3084-.7889-.72-1.4568-1.3876-2.1228C21.2982 1.33 20.628.9208 19.8378.6165 19.074.321 18.2017.1197 16.9244.0645 15.6471.0093 15.236-.005 11.977.0014 8.718.0076 8.31.0215 7.0301.0839m.1402 21.6932c-1.17-.0509-1.8053-.2453-2.2287-.408-.5606-.216-.96-.4771-1.3819-.895-.422-.4178-.6811-.8186-.9-1.378-.1644-.4234-.3624-1.058-.4171-2.228-.0595-1.2645-.072-1.6442-.079-4.848-.007-3.2037.0053-3.583.0607-4.848.05-1.169.2456-1.805.408-2.2282.216-.5613.4762-.96.895-1.3816.4188-.4217.8184-.6814 1.3783-.9003.423-.1651 1.0575-.3614 2.227-.4171 1.2655-.06 1.6447-.072 4.848-.079 3.2033-.007 3.5835.005 4.8495.0608 1.169.0508 1.8053.2445 2.228.408.5608.216.96.4754 1.3816.895.4217.4194.6816.8176.9005 1.3787.1653.4217.3617 1.056.4169 2.2263.0602 1.2655.0739 1.645.0796 4.848.0058 3.203-.0055 3.5834-.061 4.848-.051 1.17-.245 1.8055-.408 2.2294-.216.5604-.4763.96-.8954 1.3814-.419.4215-.8181.6811-1.3783.9-.4224.1649-1.0577.3617-2.2262.4174-1.2656.0595-1.6448.072-4.8493.079-3.2045.007-3.5825-.006-4.848-.0608M16.953 5.5864A1.44 1.44 0 1 0 18.39 4.144a1.44 1.44 0 0 0-1.437 1.4424M5.8385 12.012c.0067 3.4032 2.7706 6.1557 6.173 6.1493 3.4026-.0065 6.157-2.7701 6.1506-6.1733-.0065-3.4032-2.771-6.1565-6.174-6.1498-3.403.0067-6.156 2.771-6.1496 6.1738M8 12.0077a4 4 0 1 1 4.008 3.9921A3.9996 3.9996 0 0 1 8 12.0077"
private const val FB_PATH = "M14222 7111c0,-3927 -3184,-7111 -7111,-7111 -3927,0 -7111,3184 -7111,7111 0,3549 2600,6491 6000,7025l0 -4969 -1806 0 0 -2056 1806 0 0 -1567c0,-1782 1062,-2767 2686,-2767 778,0 1592,139 1592,139l0 1750 -897 0c-883,0 -1159,548 -1159,1111l0 1334 1972 0 -315 2056 -1657 0 0 4969c3400,-533 6000,-3475 6000,-7025z"
private const val TT_PATH = "M12.525.02c1.31-.02 2.61-.01 3.91-.02.08 1.53.63 3.09 1.75 4.17 1.12 1.11 2.7 1.62 4.24 1.79v4.03c-1.44-.05-2.89-.35-4.2-.97-.57-.26-1.1-.59-1.62-.93-.01 2.92.01 5.84-.02 8.75-.08 1.4-.54 2.79-1.35 3.94-1.31 1.92-3.58 3.17-5.91 3.21-1.43.08-2.86-.31-4.08-1.03-2.02-1.19-3.44-3.37-3.65-5.71-.02-.5-.03-1-.01-1.49.18-1.9 1.12-3.72 2.58-4.96 1.66-1.44 3.98-2.13 6.15-1.72.02 1.48-.04 2.96-.04 4.44-.99-.32-2.15-.23-3.02.37-.63.41-1.11 1.04-1.36 1.75-.21.51-.15 1.07-.14 1.61.24 1.64 1.82 3.02 3.5 2.87 1.12-.01 2.19-.66 2.77-1.61.19-.33.4-.67.41-1.06.1-1.79.06-3.57.07-5.36.01-4.03-.01-8.05.02-12.07z"

/** The three platforms as icons, with the chosen one ringed in violet. */
@Composable
private fun StoriesPlatformRow(selected: String, onPick: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Instagram", "Facebook", "TikTok").forEach { platform ->
            PlatformIcon(platform = platform, selected = platform == selected) {
                onPick(platform)
            }
        }
    }
}

@Composable
private fun PlatformIcon(platform: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val radius = 18.dp
    Box(
        modifier = Modifier
            .size(60.dp)
            .shadow(
                elevation = if (selected) 18.dp else 9.dp,
                shape = shape,
                ambientColor = Violet.copy(alpha = if (selected) 0.60f else 0.25f),
                spotColor = Violet.copy(alpha = if (selected) 0.85f else 0.35f)
            )
            .clip(shape)
            .clickable { onClick() }
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                color = if (selected) Violet else Color.White.copy(alpha = 0.10f),
                shape = shape
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val side = size.width
            val corner = CornerRadius(radius.toPx())
            when (platform) {
                "Instagram" -> drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(
                            Color(0xFFFEDA75),
                            Color(0xFFFA7E1E),
                            Color(0xFFD62976),
                            Color(0xFF962FBF),
                            Color(0xFF4F5BD5)
                        ),
                        start = Offset(0f, side),
                        end = Offset(side, 0f)
                    ),
                    size = size,
                    cornerRadius = corner
                )
                "Facebook" -> drawRoundRect(
                    color = Color(0xFF1877F2),
                    size = size,
                    cornerRadius = corner
                )
                else -> drawRoundRect(
                    color = Color(0xFF010101),
                    size = size,
                    cornerRadius = corner
                )
            }

            when (platform) {
                "Instagram" -> {
                    val k = side * 0.60f / 24f
                    val pad = (side - 24f * k) / 2f
                    withTransform({
                        translate(pad, pad)
                        scale(k, k, Offset.Zero)
                    }) {
                        drawPath(PathParser().parsePathString(IG_PATH).toPath(), Color.White)
                    }
                }
                "Facebook" -> {
                    val r = side * 0.465f
                    drawCircle(Color.White, radius = r, center = center)
                    val k = r / 7111f
                    val pad = side / 2f - 7111f * k
                    withTransform({
                        translate(pad, pad)
                        scale(k, k, Offset.Zero)
                    }) {
                        drawPath(PathParser().parsePathString(FB_PATH).toPath(), Color(0xFF1877F2))
                    }
                }
                else -> {
                    val k = side * 0.58f / 24f
                    val pad = (side - 24f * k) / 2f
                    val shift = 0.7.dp.toPx()
                    val note = PathParser().parsePathString(TT_PATH).toPath()
                    withTransform({
                        translate(pad, pad)
                        scale(k, k, Offset.Zero)
                    }) {
                        drawPath(note, Color(0xFF25F4EE).copy(alpha = 0.85f))
                    }
                    withTransform({
                        translate(pad - shift, pad + shift)
                        scale(k, k, Offset.Zero)
                    }) {
                        drawPath(note, Color(0xFFFE2C55).copy(alpha = 0.85f))
                    }
                    withTransform({
                        translate(pad, pad)
                        scale(k, k, Offset.Zero)
                    }) {
                        drawPath(note, Color.White)
                    }
                }
            }
        }
    }
}

/** Account stories are kept but hidden: the platforms do not answer reliably yet. */
private const val STORIES_UI = false

@Composable
private fun HomeScreen(
    url: String,
    onUrlChange: (String) -> Unit,
    loading: Boolean,
    error: String?,
    onProbe: () -> Unit,
    onPaste: () -> Unit,
    items: List<DownloadItem>,
    updateStatus: String?,
    errorDetail: String?,
    showErrorDetail: Boolean,
    onToggleDetails: () -> Unit,
    onOpenBrowser: () -> Unit,
    clipboardUrl: String?,
    onUseClipboard: () -> Unit,
    batchInfo: String?,
    engineVersion: String,
    onPlay: (DownloadItem) -> Unit,
    collecting: Boolean = false,
    found: List<Captured> = emptyList(),
    picked: Set<String> = emptySet(),
    onTogglePick: (String) -> Unit = {},
    onDownloadPicked: () -> Unit = {},
    grabMessage: String? = null,
    onOpenSearch: () -> Unit = {},
    onOpenStories: () -> Unit = {},
    storiesOpen: Boolean = false,
    storiesPlatform: String = "",
    storiesName: String = "",
    storiesNote: String? = null,
    onPickStoriesPlatform: (String) -> Unit = {},
    onStoriesName: (String) -> Unit = {},
    onStartStories: () -> Unit = {},
    onCloseStories: () -> Unit = {}
) {
    var storiesAnchor by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        HeroBanner()

        Spacer(Modifier.height(18.dp))

        val clip = clipboardUrl
        if (clip != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Surface1)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "A link is in your clipboard",
                        color = TextMain,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        Repo.platformOf(clip) + " · " + clip.take(38),
                        color = TextMuted,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onUseClipboard) {
                    Text("Download", color = Violet, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Violet.copy(alpha = 0.16f))
                .border(1.dp, Violet.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .padding(14.dp)
        ) {
            Text("PASTE A LINK", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Violet)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = url,
                onValueChange = onUrlChange,
                placeholder = { Text("https://www.tiktok.com/@user/video/...", color = TextMuted, fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    if (url.isNotEmpty()) {
                        IconButton(onClick = { onUrlChange("") }) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = Lang.t("Clear the link", "امسح اللينك"),
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Violet,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                    focusedContainerColor = Ink,
                    unfocusedContainerColor = Ink,
                    cursorColor = Violet,
                    focusedTextColor = TextMain,
                    unfocusedTextColor = TextMain
                )
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPaste,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.10f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = null, tint = TextMain, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Paste", color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onProbe,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (loading) "Reading..." else "Fetch", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onOpenSearch, modifier = Modifier.weight(1f)) {
                    Text(
                        Lang.t("Search YouTube", "ابحث في يوتيوب"),
                        color = Violet,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                // Account stories are off the home screen until the platforms answer again;
                // the whole path is still here behind this switch.
                if (STORIES_UI) {
                    TextButton(
                        onClick = onOpenStories,
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { storiesAnchor = it.boundsInWindow() }
                    ) {
                        Text(
                            Lang.t("Account stories", "ستوري حساب"),
                            color = Violet,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            val storiesAt = storiesAnchor
            if (STORIES_UI && storiesOpen && storiesAt != null) {
                SharePopup(anchor = storiesAt, onDismiss = onCloseStories) {
                    Column(
                        Modifier
                            .width(300.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Surface1)
                            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(22.dp))
                            .padding(14.dp)
                    ) {
                        if (storiesPlatform.isBlank()) {
                            Text(
                                Lang.t("Where are the stories?", "الستوري على أنهي منصة؟"),
                                color = TextMain,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(10.dp))
                            StoriesPlatformRow(
                                selected = "",
                                onPick = onPickStoriesPlatform
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StoriesPlatformRow(
                                    selected = storiesPlatform,
                                    onPick = onPickStoriesPlatform
                                )
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = onCloseStories) {
                                    Text(
                                        Lang.t("Change", "غيّر"),
                                        color = TextMuted,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            OutlinedTextField(
                                value = storiesName,
                                onValueChange = onStoriesName,
                                singleLine = true,
                                placeholder = {
                                    Text(
                                        Lang.t("@account or a full link", "@الحساب أو رابط كامل"),
                                        color = TextMuted,
                                        fontSize = 11.5.sp
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Violet,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                                    focusedContainerColor = Ink,
                                    unfocusedContainerColor = Ink,
                                    focusedTextColor = TextMain,
                                    unfocusedTextColor = TextMain
                                )
                            )
                            val note = storiesNote
                            if (note != null) {
                                Spacer(Modifier.height(4.dp))
                                Text(note, color = Color(0xFFFF9AAE), fontSize = 10.5.sp)
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = onStartStories,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Violet),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    Lang.t("Collect stories", "اجمع الستوري"),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Or tap Share in any app - it opens here",
                fontSize = 11.sp,
                color = TextMuted,
                fontWeight = FontWeight.SemiBold
            )
        }

        val batch = batchInfo
        if (batch != null) {
            Spacer(Modifier.height(8.dp))
            Text(batch, color = Violet, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }

        if (collecting) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(15.dp),
                    color = Violet,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    Lang.t("Getting the photos…", "بجيب الصور…"),
                    color = TextMuted,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (found.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                Lang.t(
                    found.size.toString() + " found · " + picked.size + " selected",
                    found.size.toString() + " موجودة · اخترت " + picked.size
                ),
                color = Violet,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(6.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp)
            ) {
                items(found.size) { i ->
                    val item = found[i]
                    val isPicked = picked.contains(item.url)
                    Box(
                        Modifier
                            .padding(3.dp)
                            .height(104.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .then(
                                if (isPicked) Modifier.border(2.dp, Violet, RoundedCornerShape(12.dp))
                                else Modifier
                            )
                            .clickable { onTogglePick(item.url) }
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
                                fontSize = 18.sp,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        if (isPicked) {
                            Text(
                                "✓",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(2.dp)
                                    .background(Violet, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onDownloadPicked,
                enabled = picked.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Violet),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    Lang.t(
                        "Download selected (" + picked.size + ")",
                        "تحميل المختار (" + picked.size + ")"
                    ),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        val grab = grabMessage
        if (grab != null) {
            Spacer(Modifier.height(6.dp))
            Text(grab, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onOpenBrowser, modifier = Modifier.fillMaxWidth()) {
            Text(
                "Browse inside the app",
                color = Violet,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (updateStatus != null) {
            Spacer(Modifier.height(12.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Violet.copy(alpha = 0.14f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("Update", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(updateStatus, color = TextMuted, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
        }

        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0x22FF5C7A)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        Lang.t("Can't download this link", "مش قادر أحمّل الرابط ده"),
                        color = Color(0xFFFF9AAE),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(error ?: "", color = TextMuted, fontSize = 11.5.sp, lineHeight = 17.sp)

                    if (errorDetail != null) {
                        Spacer(Modifier.height(2.dp))
                        TextButton(onClick = onToggleDetails) {
                            Text(
                                if (showErrorDetail) "Hide details" else "Details",
                                color = Violet,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (showErrorDetail) {
                            Text(
                                errorDetail ?: "",
                                color = Color(0xFF7E849C),
                                fontSize = 9.sp,
                                lineHeight = 13.sp,
                                maxLines = 12,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("Recent", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = TextMain)
        Spacer(Modifier.height(10.dp))

        val recent = items.take(6)
        if (recent.isEmpty()) {
            Text("Nothing downloaded yet.", color = TextMuted, fontSize = 12.sp)
        }
        recent.forEach { item ->
            Box(Modifier.clickable { onPlay(item) }) { DownloadRow(item) }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            copyrightLine(),
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            fontSize = 9.5.sp,
            color = Color(0xFF5B6076),
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun DownloadRow(item: DownloadItem) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Surface1)
            .padding(9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = item.thumb,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Color.White.copy(alpha = 0.06f))
        )
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                style = TextStyle(textDirection = TextDirection.Content)
            )
            Spacer(Modifier.height(3.dp))
            val animatedProgress by animateFloatAsState(targetValue = item.progress / 100f, label = "progress")
            Text(
                when (item.status) {
                    DStatus.RUNNING -> (animatedProgress * 100).toInt().toString() + "%" +
                        (if (item.etaSec > 0) " · " + item.etaSec + "s left" else "") +
                        " · " + item.quality
                    DStatus.DONE -> item.platform + " · " + item.quality + " · " + formatSize(item.sizeBytes)
                    DStatus.FAILED -> item.platform + " · failed"
                    else -> item.platform + " · queued"
                },
                fontSize = 10.5.sp,
                color = TextMuted,
                fontWeight = FontWeight.SemiBold
            )
            if (item.status == DStatus.RUNNING) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Violet,
                    trackColor = Color.White.copy(alpha = 0.10f)
                )
            }
        }
    }
}

@Composable
private fun ResultScreen(
    info: MediaInfo,
    selected: MediaFormat?,
    audioOnly: Boolean,
    onPickFormat: (MediaFormat) -> Unit,
    onPickAudio: () -> Unit,
    onDownload: () -> Unit,
    onOpenOriginal: () -> Unit,
    onBack: () -> Unit,
    onOpenQuality: () -> Unit,
    onPreview: () -> Unit,
    saveLabel: String,
    onChooseFolder: () -> Unit
) {
    val ctx = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("< Back", color = TextMuted, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.weight(1f))
            Text(Repo.platformOf(info.url), color = TextMain, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (info.previewUrl != null) {
                TextButton(onClick = onPreview) {
                    Text(
                        Lang.t("Preview", "معاينة"),
                        color = Violet,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            val direct = info.previewUrl
            if (direct != null && Repo.keepsDirectLink(info.url)) {
                TextButton(onClick = {
                    runCatching {
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("direct", direct))
                    }
                }) {
                    Text(
                        Lang.t("Copy direct link", "انسخ الرابط المباشر"),
                        color = TextMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(248.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Surface1)
        ) {
            AsyncImage(
                model = info.thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.55f to Color.Transparent,
                            1f to Color(0xCC06070D)
                        )
                    )
            )
            if (info.durationSec > 0) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        (info.durationSec / 60).toString() + ":" +
                            (info.durationSec % 60).toString().padStart(2, '0'),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    Repo.platformOf(info.url).uppercase(),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(info.title, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = TextMain, lineHeight = 22.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            listOfNotNull(
                info.uploader.takeIf { it.isNotBlank() },
                (info.durationSec / 60).toString() + ":" + (info.durationSec % 60).toString().padStart(2, '0')
            ).joinToString(" · "),
            fontSize = 11.sp,
            color = TextMuted,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(16.dp))
        Text("Quality", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMuted)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            info.videoFormats.take(3).forEach { f ->
                Chip(
                    text = f.label + (formatSize(f.sizeBytes).let { if (it.isBlank()) "" else " · " + it }),
                    active = !audioOnly && selected?.id == f.id,
                    onClick = { onPickFormat(f) }
                )
            }
            if (info.audioFormats.isNotEmpty()) {
                Chip(text = "Audio", active = audioOnly, onClick = onPickAudio)
            }
        }
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onOpenQuality) {
            Text("All formats and sizes", color = Violet, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(16.dp))
        val sizeText = if (audioOnly) formatSize(info.audioFormats.firstOrNull()?.sizeBytes)
        else formatSize(selected?.sizeBytes)
        if (sizeText.isNotEmpty()) {
            Text("Expected file: $sizeText", fontSize = 11.sp, color = TextMuted, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(BrandBrush)
                .clickable { onDownload() },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("DOWNLOAD", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color.White, letterSpacing = 0.6.sp)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                Lang.t("Save to: ", "الحفظ في: ") + saveLabel,
                color = TextMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onChooseFolder) {
                Text(Lang.t("Change", "تغيير"), color = Violet, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onOpenOriginal,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.06f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Open in " + Repo.platformOf(info.url), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun Chip(text: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(13.dp))
            .background(if (active) Violet.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f))
            .border(
                1.dp,
                if (active) Violet else Color.White.copy(alpha = 0.08f),
                RoundedCornerShape(13.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Text(text, color = if (active) TextMain else TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadCard(
    item: DownloadItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onShare: ((androidx.compose.ui.geometry.Rect) -> Unit)? = null,
    onRetry: (() -> Unit)? = null
) {
    var shareRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Surface1)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = item.thumb,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Color.White.copy(alpha = 0.06f))
        )
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                style = TextStyle(textDirection = TextDirection.Content)
            )
            Spacer(Modifier.height(3.dp))
            val animatedProgress by animateFloatAsState(targetValue = item.progress / 100f, label = "progress")
            Text(
                when (item.status) {
                    DStatus.RUNNING -> (animatedProgress * 100).toInt().toString() + "%" +
                        (if (item.etaSec > 0) " · " + item.etaSec + "s left" else "") +
                        " · " + item.quality
                    DStatus.DONE -> item.platform + " · " + item.quality + " · " + formatSize(item.sizeBytes)
                    DStatus.FAILED -> item.platform + " · failed"
                    else -> item.platform + " · queued"
                },
                fontSize = 10.5.sp,
                color = TextMuted,
                fontWeight = FontWeight.SemiBold
            )
            if (item.status == DStatus.RUNNING) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Violet,
                    trackColor = Color.White.copy(alpha = 0.10f)
                )
            }
        }
        when {
            item.status == DStatus.DONE && onShare != null -> {
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.Filled.Share,
                    contentDescription = "Share",
                    tint = TextMuted,
                    modifier = Modifier
                        .size(30.dp)
                        .onGloballyPositioned { shareRect = it.boundsInWindow() }
                        .clip(CircleShape)
                        .clickable { onShare?.invoke(shareRect) }
                        .padding(5.dp)
                )
            }
            item.status == DStatus.FAILED && onRetry != null -> {
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = "Retry",
                    tint = Violet,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable { onRetry?.invoke() }
                        .padding(4.dp)
                )
            }
        }
    }
}

@Composable
private fun SheetAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (danger) Color(0xFFFF7A94) else TextMuted,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(13.dp))
        Text(
            label,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (danger) Color(0xFFFF7A94) else TextMain
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DownloadsScreen(
    list: List<DownloadItem>,
    onPlay: (DownloadItem) -> Unit,
    onRetry: (DownloadItem) -> Unit,
    onShare: (DownloadItem) -> Unit,
    onOpenStats: () -> Unit
) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var sheetItem by remember { mutableStateOf<DownloadItem?>(null) }
    var renameTarget by remember { mutableStateOf<DownloadItem?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<DownloadItem?>(null) }
    var shareTarget by remember { mutableStateOf<DownloadItem?>(null) }
    var shareAnchor by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var storyBusy by remember { mutableStateOf<String?>(null) }
    var storyError by remember { mutableStateOf<String?>(null) }
    val storyScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun kindOf(item: DownloadItem): String {
        val name = item.savedTo ?: item.path ?: item.title
        val mime = MediaSaver.mimeOf(name)
        return when {
            mime.startsWith("video/") -> "Video"
            mime.startsWith("audio/") -> "Audio"
            mime.startsWith("image/") -> "Image"
            else -> "Other"
        }
    }

    val shown = list.filter { item ->
        val matchesText = query.isBlank() ||
            item.title.contains(query, ignoreCase = true) ||
            item.platform.contains(query, ignoreCase = true)
        val matchesKind = filter == "All" || kindOf(item) == filter
        matchesText && matchesKind
    }
    val finished = list.filter { it.status == DStatus.DONE }
    val usedBytes = finished.sumOf { it.sizeBytes }

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Downloads", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextMain)
                Spacer(Modifier.height(2.dp))
                Text(
                    filesLabel(finished.size) +
                        " · " + formatSize(usedBytes),
                    fontSize = 10.5.sp,
                    color = TextMuted,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onOpenStats) {
                Text(
                    Lang.t("Stats", "إحصائيات"),
                    color = Violet,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            TextButton(onClick = { finished.forEach { Repo.remove(it.id) } }) {
                Text("Clear list", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("Search downloads", color = TextMuted, fontSize = 12.sp) },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(17.dp))
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Violet,
                unfocusedBorderColor = Color.White.copy(alpha = 0.10f),
                focusedContainerColor = Surface1,
                unfocusedContainerColor = Surface1,
                focusedTextColor = TextMain,
                unfocusedTextColor = TextMain
            )
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("All", "Video", "Audio", "Image").forEach { kind ->
                Chip(text = kind, active = filter == kind) { filter = kind }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (shown.isEmpty()) {
            Text(
                if (list.isEmpty()) "No downloads yet." else "Nothing matches that search.",
                color = TextMuted,
                fontSize = 12.sp
            )
        }
        LazyColumn {
            items(shown, key = { it.id }) { item ->
                DownloadCard(
                    item = item,
                    onClick = { onPlay(item) },
                    onLongClick = { sheetItem = item },
                    onShare = if (item.status == DStatus.DONE) ({ r: androidx.compose.ui.geometry.Rect ->
                        shareAnchor = r
                        shareTarget = item
                    }) else null,
                    onRetry = if (item.status == DStatus.FAILED) ({ onRetry(item) }) else null
                )
            }
        }
    }

    val sheetTarget = sheetItem
    if (sheetTarget != null) {
        ModalBottomSheet(
            onDismissRequest = { sheetItem = null },
            sheetState = sheetState,
            containerColor = Surface1,
            contentColor = TextMain
        ) {
            Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 26.dp)) {
                Text(
                    sheetTarget.title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMain,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    sheetTarget.platform + " · " + sheetTarget.quality + " · " +
                        formatSize(sheetTarget.sizeBytes),
                    fontSize = 10.5.sp,
                    color = TextMuted,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(12.dp))
                if (sheetTarget.status == DStatus.DONE) {
                    SheetAction(Icons.Filled.Share, Lang.t("Share", "مشاركة")) {
                        sheetItem = null
                        shareTarget = sheetTarget
                    }
                }
                val directLink = sheetTarget.directUrl
                if (!directLink.isNullOrBlank()) {
                    SheetAction(
                        Icons.Filled.ContentCopy,
                        Lang.t("Copy direct link", "انسخ رابط التحميل المباشر")
                    ) {
                        runCatching {
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("direct", directLink))
                        }
                        sheetItem = null
                    }
                }
                SheetAction(Icons.Filled.ContentCopy, Lang.t("Copy link", "نسخ اللينك")) {
                    runCatching {
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("link", sheetTarget.url))
                    }
                    sheetItem = null
                }
                if (sheetTarget.status == DStatus.FAILED) {
                    SheetAction(Icons.Filled.Refresh, Lang.t("Try again", "حاول تاني")) {
                        sheetItem = null
                        onRetry(sheetTarget)
                    }
                }
                SheetAction(Icons.Filled.Edit, Lang.t("Rename", "إعادة تسمية")) {
                    val name = sheetTarget.savedTo?.substringAfterLast('/')
                    renameText = name?.substringBeforeLast('.') ?: sheetTarget.title
                    renameTarget = sheetTarget
                    sheetItem = null
                }
                SheetAction(Icons.Filled.Delete, Lang.t("Delete", "حذف"), danger = true) {
                    deleteTarget = sheetTarget
                    sheetItem = null
                }
            }
        }
    }

    fun startStory(item: DownloadItem, pkg: String, extra: String) {
        if (storyBusy != null) return
        storyError = null
        storyBusy = Lang.t("Preparing the video for the story…", "بنجهّز الفيديو للستوري…")
        storyScope.launch {
            val prep = withContext(Dispatchers.IO) {
                StoryPrep.prepare(ctx, item.path ?: item.savedTo, item.title)
            }
            storyBusy = null
            if (prep.file == null) {
                storyError = prep.error
                    ?: Lang.t("Could not prepare this video.", "مش عارف أجهّز الفيديو ده.")
                return@launch
            }
            sharePreparedStory(ctx, prep, pkg, extra, item)
            shareTarget = null
            if (!prep.original) {
                val tmp = prep.file ?: return@launch
                android.os.Handler(android.os.Looper.getMainLooper())
                    .postDelayed({ runCatching { tmp.delete() } }, 120_000L)
            }
        }
    }

    val sharing = shareTarget
    val anchorRect = shareAnchor
    if (sharing != null && anchorRect != null) {
        val targets = listOf(
            Triple("whatsapp", "com.whatsapp", Lang.t("WhatsApp", "واتساب")),
            Triple("tiktok", TIKTOK_PACKAGE, "TikTok"),
            Triple("instagram", IG_PACKAGE, Lang.t("Instagram", "انستجرام")),
            Triple("facebook", FB_PACKAGE, Lang.t("Facebook", "فيسبوك"))
        ).filter { (_, pkg, _) -> appInstalled(ctx, pkg) }
        SharePopup(anchor = anchorRect, onDismiss = { shareTarget = null }) {
            Column(
                Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(Surface1)
                    .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    targets.forEach { (_, pkg, label) ->
                        ShareAppButton(
                            label = label,
                            icon = appIconBitmap(ctx, pkg),
                            fallback = Icons.Filled.Share,
                            iconSize = 42.dp,
                            width = 58.dp
                        ) {
                            shareTarget = null
                            shareToPackage(ctx, sharing, pkg)
                        }
                    }
                    Column(
                        Modifier
                            .width(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                shareTarget = null
                                onShare(sharing)
                            }
                            .padding(vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Share,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            Lang.t("More", "المزيد"),
                            fontSize = 8.5.sp,
                            color = TextMuted,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
                if (!sharing.audioOnly &&
                    (appInstalled(ctx, IG_PACKAGE) || appInstalled(ctx, FB_PACKAGE))
                ) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            Lang.t("Story", "ستوري"),
                            fontSize = 9.sp,
                            color = TextMuted,
                            fontWeight = FontWeight.Bold
                        )
                        if (appInstalled(ctx, IG_PACKAGE)) {
                            StoryPill(Lang.t("Instagram", "انستجرام")) {
                                startStory(sharing, IG_PACKAGE, "com.instagram.share.ADD_TO_STORY")
                            }
                        }
                        if (appInstalled(ctx, FB_PACKAGE)) {
                            StoryPill(Lang.t("Facebook", "فيسبوك")) {
                                startStory(sharing, FB_PACKAGE, "com.facebook.stories.ADD_TO_STORY")
                            }
                        }
                    }
                }
                val busy = storyBusy
                if (busy != null) {
                    Spacer(Modifier.height(9.dp))
                    Row(
                        Modifier.padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 2.dp,
                            color = Violet
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(busy, fontSize = 10.sp, color = TextMain, fontWeight = FontWeight.SemiBold)
                    }
                }
                val storyIssue = storyError
                if (storyIssue != null) {
                    Spacer(Modifier.height(9.dp))
                    Text(
                        storyIssue,
                        fontSize = 10.sp,
                        color = Color(0xFFFF6B6B),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
        }
    }

    val renaming = renameTarget
    if (renaming != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = Surface1,
            title = {
                Text(
                    Lang.t("Rename", "إعادة تسمية"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextMain
                )
            },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Violet,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                        focusedContainerColor = Ink,
                        unfocusedContainerColor = Ink,
                        focusedTextColor = TextMain,
                        unfocusedTextColor = TextMain
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    Repo.rename(ctx, renaming.id, renameText)
                    renameTarget = null
                }) {
                    Text(Lang.t("Save", "حفظ"), color = Violet, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(Lang.t("Cancel", "إلغاء"), color = TextMuted, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    val deleting = deleteTarget
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Surface1,
            title = {
                Text(
                    Lang.t("Delete this download?", "أحذف التحميل ده؟"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextMain
                )
            },
            text = {
                Text(
                    Lang.t(
                        "The file will be removed from your phone too.",
                        "الملف هيتمسح من الموبايل كمان."
                    ),
                    fontSize = 12.sp,
                    color = TextMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    Repo.delete(ctx, deleting.id)
                    deleteTarget = null
                }) {
                    Text(Lang.t("Delete", "حذف"), color = Color(0xFFFF7A94), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(Lang.t("Cancel", "إلغاء"), color = TextMuted, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun SettingsScreen(
    engineVersion: String,
    cacheBytes: Long,
    onClearCache: () -> Unit,
    onUpdateEngine: () -> Unit,
    onOpenPlatforms: () -> Unit,
    connected: List<String>,
    onConnect: (String) -> Unit,
    saveFolder: String?,
    onChooseFolder: () -> Unit,
    onSignOut: (String) -> Unit,
    storageLabel: String,
    onToggleLanguage: () -> Unit,
    onCycleTheme: () -> Unit,
    audioQuality: String,
    onCycleAudioQuality: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenStats: () -> Unit,
    themeMode: String,
    onToggleLock: () -> Unit,
    onOpenStatuses: () -> Unit,
    appLockOn: Boolean,
    lockTimeoutSec: Long,
    onCycleLockTimeout: () -> Unit
) {
    val settingsCtx = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Text("Settings", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextMain)
        Spacer(Modifier.height(16.dp))

        listOf(
            "Instagram" to "Sign in to download posts that need a session",
            "Facebook" to "Sign in for public videos that need a session",
            "TikTok" to "Sign in if TikTok asks for a session"
        ).forEach { (platform, hint) ->
            val signedIn = connected.contains(platform)
            val missing = if (signedIn) "" else
                " · " + Cookies.missingReason(settingsCtx, Cookies.hostFor(platform) ?: "")
            SettingRow(
                platform,
                if (signedIn) "Signed in on this device · session stored privately" else hint + missing,
                if (signedIn) "Sign out" else "Connect",
                if (signedIn) ({ onSignOut(platform) }) else ({ onConnect(platform) })
            )
        }
        SettingRow("Download engine", "yt-dlp " + engineVersion, "Check", onUpdateEngine)
        SettingRow(
            Lang.t("Language", "اللغة"),
            Lang.t("English interface", "الواجهة بالعربي"),
            Lang.t("Switch", "تغيير"),
            onToggleLanguage
        )
        SettingRow(
            Lang.t("Theme", "الثيم"),
            when (themeMode) {
                "light" -> Lang.t("Light", "فاتح")
                "dark" -> Lang.t("Dark", "غامق")
                else -> Lang.t("Follows the phone", "بيتبع الموبايل")
            },
            Lang.t("Change", "تغيير"),
            onCycleTheme
        )
        SettingRow(
            Lang.t("Audio quality", "جودة الصوت"),
            Lang.t("MP3 bitrate for audio-only downloads", "جودة MP3 للتحميل الصوتي"),
            audioQuality,
            onCycleAudioQuality
        )
        SettingRow(
            Lang.t("App lock", "قفل التطبيق"),
            if (appLockOn) {
                Lang.t("On - asks for your fingerprint when the app opens", "مفعّل - بيطلب البصمة أول ما التطبيق يفتح")
            } else {
                Lang.t("Off - the app opens with no fingerprint", "متوقف - التطبيق بيفتح من غير بصمة")
            },
            if (appLockOn) Lang.t("Turn off", "وقّفه") else Lang.t("Turn on", "شغّله"),
            onToggleLock
        )
        SettingRow(
            Lang.t("Lock after", "يقفل بعد"),
            Lang.t("Time away before it asks again", "المدة برة التطبيق قبل ما يطلب البصمة"),
            if (lockTimeoutSec >= 300) Lang.t("5 min", "٥ دقايق")
            else if (lockTimeoutSec >= 60) Lang.t("1 min", "دقيقة")
            else Lang.t("30 s", "٣٠ ثانية"),
            onCycleLockTimeout
        )
        SettingRow(
            Lang.t("Downloads folder", "مجلد التحميلات"),
            Lang.t("Open it in the phone's file manager", "افتحه في مدير الملفات"),
            Lang.t("Open", "افتح"),
            {
                runCatching {
                    val folder = android.provider.DocumentsContract.buildDocumentUri(
                        "com.android.externalstorage.documents",
                        "primary:Download/Badran"
                    )
                    settingsCtx.startActivity(
                        Intent(Intent.ACTION_VIEW)
                            .setDataAndType(folder, "vnd.android.document/directory")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
                Unit
            }
        )
        SettingRow(
            Lang.t("WhatsApp statuses", "حالات واتساب"),
            Lang.t("Save the statuses already on this phone", "احفظ الحالات اللي على الموبايل"),
            Lang.t("Open", "افتح"),
            onOpenStatuses
        )
        SettingRow(
            Lang.t("Storage", "التخزين"),
            storageLabel.ifBlank { Lang.t("No saved files", "مفيش ملفات") },
            Lang.t("Manage", "إدارة"),
            onOpenStorage
        )
        SettingRow(
            Lang.t("Your numbers", "إحصائياتك"),
            Lang.t("Video, images, audio - count and size for each", "فيديو وصور وصوت - العدد والحجم لكل نوع"),
            Lang.t("Open", "افتح"),
            onOpenStats
        )
        SettingRow("Clear cache", "Thumbnails and temporary files", formatSize(cacheBytes), onClearCache)
        SettingRow(
            "Save to",
            if (saveFolder == null) "Gallery and Downloads/Badran" else "Gallery and your chosen folder",
            if (saveFolder == null) "Choose" else "Change",
            onChooseFolder
        )
        SettingRow("Supported platforms", "TikTok · Instagram · Facebook · X · 1,000+ sites", "See all", onOpenPlatforms)

        Spacer(Modifier.height(18.dp))
        Text(
            "Public content only - private accounts and logins are never bypassed.",
            color = TextMuted,
            fontSize = 10.5.sp,
            lineHeight = 16.sp
        )

        Spacer(Modifier.height(22.dp))
        val ctx = LocalContext.current
        var diag by remember { mutableStateOf("") }
        LaunchedEffect(Unit) { diag = withContext(Dispatchers.IO) { Diag.tail(ctx, 30) } }
        Text("Diagnostics", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = TextMain)
        Spacer(Modifier.height(6.dp))
        Text(
            if (diag.isBlank()) "No freezes or crashes recorded." else diag,
            color = Color(0xFF7E849C),
            fontSize = 9.sp,
            lineHeight = 13.sp,
            maxLines = 18,
            overflow = TextOverflow.Ellipsis
        )
        Row {
            TextButton(onClick = {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("diagnostics", diag.ifBlank { "no diagnostics" }))
            }) {
                Text("Copy log", color = Violet, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = { Diag.clear(ctx); diag = "" }) {
                Text("Clear", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            Lang.t("About", "عن التطبيق"),
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextMain
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Badran Downloader " + AppInfo.VERSION,
            color = Color(0xFF7E849C),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(10.dp))
        Text(
            copyrightLine(),
            color = Color(0xFF6C7189),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
    }
}

/** Copyright line; the year comes from the device clock so it never goes stale. */
private fun copyrightLine(): String =
    "ENG-Mohamed Badran \u00A9 " +
        java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString()

@Composable
private fun SettingRow(title: String, subtitle: String, action: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 9.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Surface1)
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = TextMain)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, fontSize = 10.5.sp, color = TextMuted)
        }
        if (action.isNotEmpty()) {
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(Violet.copy(alpha = 0.20f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) { Text(action, color = Violet, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }
        }
    }
}



@Composable
private fun BrowserScreen(startUrl: String, onDownload: (String) -> Unit, onBack: () -> Unit) {
    var address by remember { mutableStateOf(startUrl) }
    var currentUrl by remember { mutableStateOf(startUrl) }
    var web by remember { mutableStateOf<WebView?>(null) }

    BackHandler(enabled = true) {
        val view = web
        if (view != null && view.canGoBack()) view.goBack() else onBack()
    }

    var addressNote by remember { mutableStateOf<String?>(null) }

    fun normalize(input: String): String {
        val t = input.trim()
        if (t.isEmpty()) return ""
        if (t.startsWith("http://") || t.startsWith("https://")) return t
        // A bare word is not a site: prefixing it with https:// produced pages like
        // "https://name/" that can only fail, so it is refused with a line of its own.
        return if (t.contains(".")) "https://" + t else ""
    }

    Column(Modifier.fillMaxSize().background(Ink)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("< Back", color = TextMuted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Violet,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                    focusedContainerColor = Surface1,
                    unfocusedContainerColor = Surface1,
                    focusedTextColor = TextMain,
                    unfocusedTextColor = TextMain
                )
            )
            TextButton(onClick = {
                val target = normalize(address)
                if (target.isEmpty()) {
                    addressNote = Lang.t(
                        "That isn't a web address. Type one like instagram.com/p/...",
                        "ده مش عنوان موقع. اكتب عنوان زي instagram.com/p/..."
                    )
                } else {
                    addressNote = null
                    web?.loadUrl(target)
                }
            }) {
                Text("Go", color = Violet, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        val note = addressNote
        if (note != null) {
            Text(
                note,
                color = Color(0xFFFF9AAE),
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        AndroidView(
            modifier = Modifier.fillMaxWidth().weight(1f),
            factory = { c ->
                WebView(c).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, u: String?, favicon: Bitmap?) {
                            if (u != null) currentUrl = u
                        }

                        override fun onPageFinished(view: WebView?, u: String?) {
                            if (u != null) {
                                currentUrl = u
                                address = u
                            }
                        }
                    }
                    val first = normalize(startUrl)
                    if (first.isNotEmpty()) loadUrl(first) else addressNote = Lang.t(
                        "That isn't a web address. Type one like instagram.com/p/...",
                        "ده مش عنوان موقع. اكتب عنوان زي instagram.com/p/..."
                    )
                    web = this
                }
            }
        )

        Button(
            onClick = { onDownload(currentUrl) },
            colors = ButtonDefaults.buttonColors(containerColor = Violet),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(14.dp)
        ) {
            Text("Download this page", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}


@Composable
private fun StorageScreen(
    items: List<DownloadItem>,
    onBack: () -> Unit,
    onDelete: (DownloadItem) -> Unit,
    onDeleteAll: () -> Unit,
    onPlay: (DownloadItem) -> Unit
) {
    val done = items.filter { it.status == DStatus.DONE }
    val total = done.sumOf { it.sizeBytes }
    var confirmAll by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text(if (Lang.isArabic) "رجوع" else "< Back", color = TextMuted, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            Lang.t("Storage", "التخزين"),
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextMain
        )
        Spacer(Modifier.height(4.dp))
        Text(
            filesLabel(done.size) + " · " + formatSize(total),
            color = TextMuted,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(14.dp))

        if (done.isEmpty()) {
            Text(Lang.t("No saved files yet.", "مفيش ملفات محفوظة لسه."), color = TextMuted, fontSize = 12.sp)
        }

        LazyColumn(Modifier.weight(1f)) {
            items(done) { item ->
                Row(
                    Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Surface1)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).clickable { onPlay(item) }) {
                        Text(
                            item.title,
                            color = TextMain,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            item.platform + " · " + formatSize(item.sizeBytes),
                            color = TextMuted,
                            fontSize = 10.sp
                        )
                    }
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete",
                        tint = Color(0xFFFF9AAE),
                        modifier = Modifier.size(21.dp).clickable { onDelete(item) }
                    )
                }
            }
        }

        if (done.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color(0x22FF5C7A))
                    .clickable { confirmAll = true },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    Lang.t("Delete every saved file", "احذف كل الملفات المحفوظة"),
                    color = Color(0xFFFF9AAE),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(14.dp))
    }

    if (confirmAll) {
        Dialog(onDismissRequest = { confirmAll = false }) {
            Column(
                Modifier.clip(RoundedCornerShape(24.dp)).background(Surface1).padding(20.dp)
            ) {
                Text(
                    Lang.t("Delete all files?", "تحذف كل الملفات؟"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextMain
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    Lang.t(
                        "The videos and photos go from the app list and the phone. This can't be undone.",
                        "الفيديوهات والصور هتتشال من التطبيق ومن الموبايل. مش هينفع ترجع تاني."
                    ),
                    color = TextMuted,
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { confirmAll = false }, modifier = Modifier.weight(1f)) {
                        Text(Lang.t("Cancel", "إلغاء"), color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { confirmAll = false; onDeleteAll() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB3233F)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(Lang.t("Delete", "احذف"), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistSheet(
    entries: List<Engine.PlaylistEntry>,
    picked: Set<String>,
    onToggle: (String) -> Unit,
    onAll: () -> Unit,
    onNone: () -> Unit,
    quality: String,
    onPickQuality: (String) -> Unit,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Surface1)
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Text(
                Lang.t("Playlist", "قائمة التشغيل"),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextMain
            )
            Spacer(Modifier.height(4.dp))
            Text(
                Lang.t(
                    entries.size.toString() + " videos · " + picked.size + " selected",
                    entries.size.toString() + " فيديو · اخترت " + picked.size
                ),
                fontSize = 11.sp,
                color = TextMuted,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(10.dp))
            Row {
                TextButton(onClick = onAll) {
                    Text(Lang.t("Select all", "تحديد الكل"), color = Violet, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onNone) {
                    Text(Lang.t("Clear", "إلغاء التحديد"), color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                listOf("1080", "720", "480", "mp3").forEach { q ->
                    val active = quality == q
                    Box(
                        Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) Violet else Color.White.copy(alpha = 0.07f))
                            .clickable { onPickQuality(q) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (q == "mp3") "MP3" else q + "p",
                            color = if (active) Color.White else TextMain,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            LazyColumn(Modifier.heightIn(max = 340.dp)) {
                items(entries.size) { i ->
                    val e = entries[i]
                    val on = picked.contains(e.url)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (on) Violet.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { onToggle(e.url) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (on) "✓" else "○",
                            color = if (on) Violet else TextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            e.title,
                            color = TextMain,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onDownload,
                enabled = picked.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Violet),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    Lang.t(
                        "Download selected (" + picked.size + ")",
                        "تحميل المختار (" + picked.size + ")"
                    ),
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun QualitySheet(
    info: MediaInfo,
    selected: MediaFormat?,
    audioOnly: Boolean,
    onPickFormat: (MediaFormat) -> Unit,
    onPickAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Surface1)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Box(
                Modifier
                    .width(44.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.25f))
                    .align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                Lang.t("Choose quality", "اختار الجودة"),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextMain
            )
            Spacer(Modifier.height(4.dp))
            Text(
                Repo.platformOf(info.url) + " · " + (info.durationSec / 60) + ":" +
                    (info.durationSec % 60).toString().padStart(2, '0') + " · " +
                    Lang.t("available formats", "الجودات المتاحة"),
                fontSize = 11.sp,
                color = TextMuted,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))

            Row(Modifier.fillMaxWidth()) {
                listOf(1080, 720, 480).forEach { height ->
                    val active = !audioOnly && selected?.id == "q:" + height
                    Box(
                        Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (active) Violet else Color.White.copy(alpha = 0.07f)
                            )
                            .clickable {
                                onPickFormat(
                                    MediaFormat("q:" + height, height.toString() + "p", "mp4", null, "fixed", false)
                                )
                            }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            height.toString() + "p",
                            color = if (active) Color.White else TextMain,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (audioOnly) Violet else Color.White.copy(alpha = 0.07f))
                        .clickable { onPickAudio() }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "MP3",
                        color = if (audioOnly) Color.White else TextMain,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                info.videoFormats.forEachIndexed { index, f ->
                    FormatRow(
                        title = f.label,
                        detail = listOf(f.ext.uppercase(), formatSize(f.sizeBytes), f.note)
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        active = !audioOnly && selected?.id == f.id,
                        badge = if (index == 0) "BEST" else null
                    ) { onPickFormat(f) }
                }
                info.audioFormats.take(2).forEach { f ->
                    FormatRow(
                        title = "Audio",
                        detail = listOf(f.ext.uppercase(), formatSize(f.sizeBytes)).filter { it.isNotBlank() }
                            .joinToString(" · "),
                        active = audioOnly,
                        badge = null
                    ) { onPickAudio() }
                }
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Violet),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    Lang.t("DONE", "تم"),
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun FormatRow(
    title: String,
    detail: String,
    active: Boolean,
    badge: String?,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) Violet.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f))
            .border(
                1.dp,
                if (active) Violet.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.07f),
                RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = TextMain)
                if (badge != null) {
                    Spacer(Modifier.width(7.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Violet.copy(alpha = 0.22f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            badge,
                            color = Violet,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(detail, fontSize = 10.5.sp, color = TextMuted, fontWeight = FontWeight.SemiBold)
        }
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (active) Violet else Color.Transparent)
                .border(1.5.dp, if (active) Violet else Color.White.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (active) Text("✓", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PlatformScreen(
    onBack: () -> Unit,
    engineVersion: String,
    connected: List<String>,
    onConnect: (String) -> Unit
) {
    val rows = listOf(
        Triple("TikTok", "Video · photo · audio", "WORKS"),
        Triple("Instagram", "Reels · photos · carousels", "WORKS"),
        Triple("Facebook", "Public videos only", "PARTLY"),
        Triple("YouTube", "Opens in YouTube", "VIEW ONLY"),
        Triple("X", "Public videos and GIFs", "WORKS"),
        Triple("1,000+ other sites", "Vimeo, SoundCloud, Twitch clips", "WORKS")
    )
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("< Back", color = TextMuted, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.weight(1f))
            Text(
                "ENGINE " + engineVersion,
                color = TextMuted,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
        Spacer(Modifier.height(6.dp))
        Text("Platform support", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = TextMain)
        Spacer(Modifier.height(4.dp))
        Text(
            "Public content only. Private accounts and logins are never bypassed.",
            fontSize = 11.sp,
            color = TextMuted
        )
        Spacer(Modifier.height(14.dp))
        rows.forEach { (name, detail, state) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 9.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Surface1)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(name, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = TextMain)
                    Spacer(Modifier.height(2.dp))
                    Text(detail, fontSize = 10.5.sp, color = TextMuted)
                }
                val tint = when (state) {
                    "WORKS" -> Green
                    "PARTLY" -> Color(0xFFFFC078)
                    else -> Color(0xFFFF9AAE)
                }
                if (name == "TikTok" || name == "Instagram" || name == "Facebook") {
                    val signedIn = connected.contains(name)
                    TextButton(onClick = { if (!signedIn) onConnect(name) }) {
                        Text(
                            if (signedIn) "Connected" else "Connect",
                            color = if (signedIn) Green else Violet,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(tint.copy(alpha = 0.15f))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(state, color = tint, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "YouTube does not allow other apps to download its videos. Premium saves them for offline.",
            fontSize = 10.5.sp,
            color = TextMuted,
            lineHeight = 16.sp
        )
        Spacer(Modifier.height(20.dp))
    }
}


/** Searches YouTube from inside the app and hands back what the user picks. */
@Composable
private fun SearchDialog(onClose: () -> Unit, onPick: (Engine.PlaylistEntry) -> Unit) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Engine.PlaylistEntry>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun run() {
        val q = query.trim()
        if (q.isBlank()) return
        busy = true
        message = null
        results = null
        scope.launch {
            val found = withContext(Dispatchers.IO) { runCatching { Engine.search(q) } }
            busy = false
            found.onSuccess { list ->
                results = list
                if (list.isEmpty()) message = Lang.t("Nothing came back.", "مفيش نتايج.")
            }
            found.onFailure {
                message = it.message ?: Lang.t("The search failed.", "البحث فشل.")
            }
        }
    }

    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(Surface1)
                .padding(18.dp)
        ) {
            Text(
                Lang.t("Search YouTube", "ابحث في يوتيوب"),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextMain
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = {
                    Text(
                        Lang.t("What are you looking for?", "بتدور على إيه؟"),
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Violet,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                    focusedContainerColor = Ink,
                    unfocusedContainerColor = Ink,
                    focusedTextColor = TextMain,
                    unfocusedTextColor = TextMain
                )
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onClose, modifier = Modifier.weight(1f)) {
                    Text(
                        Lang.t("Close", "إلغاء"),
                        color = TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Button(
                    onClick = { run() },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (busy) Lang.t("Searching...", "بيدور...") else Lang.t("Search", "ابحث"),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            val note = message
            if (note != null) {
                Spacer(Modifier.height(8.dp))
                Text(note, color = TextMuted, fontSize = 11.sp)
            }
            val list = results
            if (list != null && list.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(list) { entry ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .clickable { onPick(entry) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entry.title,
                                    color = TextMain,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    (entry.seconds / 60).toString() + ":" +
                                        (entry.seconds % 60).toString().padStart(2, '0'),
                                    color = TextMuted,
                                    fontSize = 10.sp
                                )
                            }
                            Text(
                                Lang.t("Download", "حمّل"),
                                color = Violet,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Takes an account name and lists that account's stories, using the saved session. */
@Composable
private fun StoriesDialog(onClose: () -> Unit, onGo: (String) -> Unit) {
    var typed by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(Surface1)
                .padding(18.dp)
        ) {
            Text(
                Lang.t("An account's stories", "ستوري حساب"),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextMain
            )
            Spacer(Modifier.height(6.dp))
            Text(
                Lang.t(
                    "Type the account name. The app lists its stories with the session you already signed in with.",
                    "اكتب اسم الحساب. التطبيق هيعرض ستوريه بالجلسة اللي مسجل بيها دخول."
                ),
                color = TextMuted,
                fontSize = 10.5.sp,
                lineHeight = 15.sp
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = typed,
                onValueChange = { typed = it },
                singleLine = true,
                placeholder = { Text("@account or the stories link", color = TextMuted, fontSize = 12.sp) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Violet,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                    focusedContainerColor = Ink,
                    unfocusedContainerColor = Ink,
                    focusedTextColor = TextMain,
                    unfocusedTextColor = TextMain
                )
            )
            val shownNote = note
            if (shownNote != null) {
                Spacer(Modifier.height(6.dp))
                Text(shownNote, color = Color(0xFFFF9AAE), fontSize = 10.5.sp)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onClose, modifier = Modifier.weight(1f)) {
                    Text(
                        Lang.t("Close", "إلغاء"),
                        color = TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Button(
                    onClick = {
                        val link = storyPage(typed)
                        if (link == null) {
                            note = Lang.t(
                                "That isn't an account name. Type it like muhamedbaraan.",
                                "ده مش اسم حساب. اكتبه زي muhamedbaraan."
                            )
                        } else {
                            note = null
                            onGo(typed)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        Lang.t("Show stories", "اعرض الستوري"),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
