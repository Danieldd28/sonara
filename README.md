# Sonara

A lean Android music player: YouTube Music, your local files, lyrics, playlists.

## Features

- YouTube Music: browse home, albums and artists; search tracks, albums, artists and playlists; stream through Innertube and Media3.
- Queue: play now, play next, add to queue, reorder, remove, clear, shuffle, repeat; the last queue is restored on launch.
- Lyrics: synced and plain, tap a line to seek (LRCLIB, YouTube Music, BetterLyrics).
- Local audio: scan the device, pick a file, or open one from another app.
- Playback speed: 0.5x to 2.0x, presets and a fine slider.
- Playlists: create, rename, reorder, delete; YouTube and local tracks mix freely.

## Build

```
./gradlew testDevDebugUnitTest
./gradlew assembleDevDebug
./gradlew assembleProdRelease
```

Requires JDK 17+ and the Android SDK (compileSdk 37). Release signing reads `keystore.properties` (see `keystore.properties.example`).

## Layout

One module, `app`, organised by domain under `com.sonara.app`: `innertube`, `lyrics`, `localfiles`, `playlist`, `playback`, `model`, `ui`.

## Disclaimer

Sonara is not affiliated with YouTube or Google. Use it in accordance with the terms of the services it talks to.

