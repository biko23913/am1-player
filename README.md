# Prism Music

An offline music player for Android with an **Apple Music–inspired "Liquid Glass" design** —
frosted floating tab bar, blurred artwork backdrop, springy iOS-style animations, artwork-adaptive
accent color, queue management and synced lyrics. Built with Kotlin + Jetpack Compose + Media3.

> Unofficial project. Inspired by Apple Music's visual language; not affiliated with Apple Inc.

## Features

| | |
|---|---|
| 🎨 **Liquid Glass UI** | Floating frosted-glass tab bar and mini player (Haze backdrop blur, scrim fallback below Android 12), translucent sheets, pill buttons, iOS segmented controls |
| 🌈 **Artwork-adaptive accent** | Palette extracts a dominant color from the current album art and tints the whole app (toggle in Settings) |
| 🌓 **Light/Dark** | Follows the system setting end-to-end |
| 🧭 **Full app** | Home (Listen Now shelves), Library (Songs / Albums / Artists / Playlists / Favorites), Search, Settings |
| 📚 **Auto-scan library** | Reads MediaStore, groups albums & artists, no manual folder picking |
| ⏯ **Real playback service** | Media3/ExoPlayer foreground service: background audio, notification controls, audio-focus handling, Bluetooth/headphone unplug pause |
| 🔀 **Queue + shuffle + repeat** | Play next / add to queue / remove, shuffle mode, repeat one / all |
| 🎤 **Lyrics** | Synced `.lrc` lyrics with Apple-style highlighted line, spring scale animations, tap-to-seek; plain-text lyrics supported too |
| ⏱ **Remember playback** | Restores your last queue & position on next launch |
| ❤️ **Playlists & favorites** | Create/rename/delete playlists, favorites, play counts, recently played — stored locally |
| ✨ **Animations** | Spring tab bounces, press-in scale on rows/cards, play/pause icon morph, sliding segments, animated Now Playing sheet, marquee titles, haptic ticks |

## Requirements

- **Android Studio** Ladybug (2024.2) or newer — Jellyfish/Koala also work; any IDE with AGP 8.13 support
- **JDK 17** (bundled with recent Android Studio)
- **Android 8.0+** (API 26) device or emulator; **Android 12+ (API 31)** recommended for real backdrop blur
- compileSdk 36 / minSdk 26 / targetSdk 36 (already configured)

## Build & run

### Android Studio (recommended)
1. `File → Open` and select this **PrismMusic** folder.
2. Let Gradle sync (the included wrapper pulls Gradle 8.14.3 and all dependencies automatically).
3. Pick a device and press **Run ▶**.

### Command line
```bash
./gradlew :app:assembleDebug        # APK at app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:installDebug         # installs on a connected device
```

The gradle wrapper jar is included, so `./gradlew` works out of the box.

## Permissions

| Permission | Why |
|---|---|
| `READ_MEDIA_AUDIO` (Android 13+) / `READ_EXTERNAL_STORAGE` (≤ Android 12) | Read your music files via MediaStore |
| `POST_NOTIFICATIONS` (Android 13+) | Show the playback notification |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep audio playing in the background |

Grant **Music and audio** access when prompted. You can change it any time under
*Settings → Apps → Prism → Permissions*.

## Lyrics setup

Synced lyrics load from an `.lrc` file with the **same base name** as the audio file:

```
/Music/Thriller/Beat It.mp3
/Music/Thriller/Beat It.lrc     ← [00:12.34] line text...
```

Lookup order:
1. Sibling `.lrc` / `.txt` next to the audio file
2. A `Lyrics` subfolder next to the audio file
3. `Android/data/com.prism.music/files/Lyrics/` — always accessible, handy on
   Android 11+ where shared-storage path access is restricted

## Project structure

```
app/src/main/java/com/prism/music/
├── MainActivity.kt            Permission flow + edge-to-edge setup
├── PrismApp.kt                Application + manual DI container
├── data/
│   ├── model/Models.kt        Song / Album / Artist / Playlist / Lyrics
│   ├── MusicRepository.kt     MediaStore scan + grouping + sorting
│   ├── SettingsStore.kt       DataStore prefs + favorites/playlists/stats (JSON)
│   └── lyrics/                LrcParser + LyricsProvider (.lrc/.txt lookup)
├── playback/
│   ├── PlaybackService.kt     Media3 MediaSessionService (ExoPlayer)
│   └── PlayerConnection.kt    MediaController wrapper → StateFlows for Compose
└── ui/
    ├── theme/                 Apple-style colors, type scale, adaptive accent theme
    ├── glass/                 Haze glass surfaces, tab bar, mini player, sliders, segments
    ├── components/            Song rows, album cards, context menu, empty states
    ├── navigation/            AppRoot: NavHost + overlays wiring
    ├── home|library|search|settings|detail/
    └── player/                Now Playing: seek bar, transport, lyrics, queue
```

## Troubleshooting

- **"No music found"** — grant *Music and audio* permission, then Settings → Library → **Rescan library**. Songs shorter than 30 s are hidden by design.
- **Blur looks flat (no frosted effect)** — on Android ≤ 11 Haze draws a scrim fallback instead of a real blur; frosted glass requires Android 12+. The gradient scrim still looks clean.
- **Lyrics missing** — check the lookup locations above; the file name must match (case-insensitive) and timestamps must be standard LRC.
- **Build fails on sync** — make sure you're on Android Studio with AGP 8.13 support and JDK 17; delete `.gradle/` in the project root and re-sync if caches are stale.

## Credits

- [Haze](https://github.com/chrisbanes/haze) by Chris Banes — backdrop blur
- [Media3 / ExoPlayer](https://developer.android.com/media/media3), [Coil](https://coil-kt.github.io/coil/), [Palette](https://developer.android.com/develop/ui/views/graphics/palette-colors), [DataStore](https://developer.android.com/topic/libraries/architecture/datastore)
- Design language inspired by Apple Music (iOS 26 "Liquid Glass")
