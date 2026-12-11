package com.badran.downloader

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Keeps a small on-device log so a freeze or crash can be read without a cable:
 * uncaught exceptions and main-thread stalls (with the stack that was blocking it).
 */
object Diag {

    private val lock = Any()

    private fun file(ctx: Context) = File(ctx.filesDir, "diag.log")

    fun write(ctx: Context, tag: String, text: String) {
        runCatching {
            synchronized(lock) {
                val f = file(ctx)
                if (f.exists() && f.length() > 200_000L) f.delete()
                val stamp = SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(Date())
                f.appendText(stamp + "  " + tag + "  " + text + "\n")
            }
        }
    }

    fun tail(ctx: Context, maxLines: Int = 60): String = runCatching {
        val f = file(ctx)
        if (!f.exists()) "" else f.readLines().takeLast(maxLines).joinToString("\n")
    }.getOrDefault("")

    fun clear(ctx: Context) {
        runCatching { file(ctx).delete() }
    }

    fun install(ctx: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            write(
                ctx,
                "CRASH",
                thread.name + ": " + error.toString() + "\n" + error.stackTraceToString()
            )
            previous?.uncaughtException(thread, error)
        }
    }

    /** Samples the main thread; when it stalls, records the frames that were blocking it. */
    fun watchMainThread(ctx: Context) {
        val main = Looper.getMainLooper()
        Thread({
            while (true) {
                val latch = CountDownLatch(1)
                runCatching { Handler(main).post { latch.countDown() } }
                val answered = runCatching { latch.await(4, TimeUnit.SECONDS) }.getOrDefault(true)
                if (!answered) {
                    val stack = main.thread.stackTrace.take(26).joinToString("\n") { "  at " + it }
                    write(ctx, "STALL", "main thread blocked over 4s\n" + stack)
                    runCatching { latch.await(15, TimeUnit.SECONDS) }
                }
                runCatching { Thread.sleep(2500) }
            }
        }, "badran-anr-watch").apply { isDaemon = true }.start()
    }
}
