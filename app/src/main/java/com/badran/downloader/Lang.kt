package com.badran.downloader

import android.content.Context
import androidx.compose.runtime.mutableStateOf

/** Small settings store: language, theme mode and the default audio quality. */
object Prefs {
    private fun p(ctx: Context) = ctx.getSharedPreferences("badran", 0)

    fun language(ctx: Context): String = p(ctx).getString("lang", "ar") ?: "ar"
    fun setLanguage(ctx: Context, value: String) = p(ctx).edit().putString("lang", value).apply()

    fun themeMode(ctx: Context): String = p(ctx).getString("theme", "system") ?: "system"
    fun setThemeMode(ctx: Context, value: String) = p(ctx).edit().putString("theme", value).apply()

    fun appLock(ctx: Context): Boolean = p(ctx).getBoolean("app_lock", false)
    fun setAppLock(ctx: Context, value: Boolean) = p(ctx).edit().putBoolean("app_lock", value).apply()

    fun lockTimeout(ctx: Context): Long = p(ctx).getLong("lock_timeout", 60L)
    fun setLockTimeout(ctx: Context, seconds: Long) = p(ctx).edit().putLong("lock_timeout", seconds).apply()

    fun statusTree(ctx: Context): String? = p(ctx).getString("status_tree", null)
    fun setStatusTree(ctx: Context, value: String?) =
        p(ctx).edit().putString("status_tree", value).apply()

    fun audioQuality(ctx: Context): String = p(ctx).getString("audio_quality", "Best") ?: "Best"
    fun setAudioQuality(ctx: Context, value: String) =
        p(ctx).edit().putString("audio_quality", value).apply()
}

/** Two-language UI: Arabic is the default, English is one switch away. */
object AppTheme {
    val mode = mutableStateOf("system")
}

object Lang {
    val current = mutableStateOf("ar")

    fun t(english: String, arabic: String): String = if (current.value == "ar") arabic else english

    val isArabic: Boolean get() = current.value == "ar"
}
