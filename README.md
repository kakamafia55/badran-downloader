# Badran Downloader

Android app that takes a link shared from any app, shows what the post actually offers,
and downloads the video, the audio or the image.

- Engine: [youtubedl-android](https://github.com/yausername/youtubedl-android) (yt-dlp + ffmpeg bundled in the app, updatable from Settings)
- Share target: `ACTION_SEND` text/plain
- Downloads run in a foreground service, saved to `Android/data/com.badran.downloader/files/Badran`
- In-app updates: checks the latest GitHub release on launch, downloads the newer APK and hands it to Android's installer (the system confirmation is always shown)

## Platform support (honest list)

| Platform | State |
| --- | --- |
| TikTok | Public videos and photos work, no TikTok watermark |
| Instagram | Public reels and photos; some posts need the platform's own sign-in |
| Facebook | Public videos usually work; most posts need a session |
| YouTube | Not downloadable: YouTube's terms don't allow it, links open in YouTube |
| X and 1,000+ other sites | Public content the engine can read |

The app never bypasses logins or private accounts.

## Build

CI builds on every push (`Actions -> Build APK`). Tagging `v1.0.1` publishes a release with the APK asset.
