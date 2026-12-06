# VOID MUSIC — Offline Android Music Player

A production-quality native Android offline audio player built with **Kotlin**, **Jetpack Compose**, **Material 3**, **AndroidX Media3 (ExoPlayer + MediaSessionService)**, **Room Database**, **Jetpack DataStore**, and **Android AudioEffect DSP**.

## Implemented Features

- **Futuristic AMOLED & Phonk Visual Identity**: Deep `#080808` AMOLED black, dark charcoal surfaces, neon purple & electric violet accents, Phonk crimson reactive aura, custom adaptive vector icon, and Android 12+ SplashScreen API.
- **Home Dashboard**: Time-of-day personalized greeting, quick resume active track banner, featured spotlight mix, and horizontal carousels for Recently Played, Most Played, Recently Added, Favorites, and Custom Playlists.
- **6-Tab Music Library**: Songs (with A–Z Alphabetical Fast Scroller), Albums (+ Album Detail), Artists (+ Artist Detail), Folders (+ Folder Detail), Playlists (+ Playlist Detail), and Genres (+ Genre Detail).
- **Library Power Tools**: Instant search across metadata, 5 sort modes (Title, Artist, Duration, Date Added, File Size) ascending/descending, multi-select batch actions (add to playlist, add to queue, delete), real audio metadata inspector (`MediaMetadataRetriever`: format, bitrate, sample rate, size, path), and real device file deletion (`MediaStore.createDeleteRequest` on API 30+).
- **Full-Screen Now Playing**: Dynamic album artwork Palette lighting, toggleable Rotating Vinyl Disc Mode, live `Visualizer` FFT / beat-reactive Waveform visualization, elapsed & remaining time seek bar, shuffle, repeat (Off/All/One), favorites, queue management (jump/reorder/remove), playback speed control (0.5x–2.0x + 0.85x slowed preset), sleep timer (minutes & End of Track), and synced `.lrc` / embedded ID3 `USLT` lyrics viewer.
- **Real Audio Engine & Background Playback**: `VoidPlaybackService` extending `MediaSessionService` with foreground media notification, lock-screen controls, headset unplug & Bluetooth handling, audio focus, gapless playback, volume-ramped crossfade (0–12s), and real hardware `Equalizer`, `BassBoost`, and `Virtualizer` with 8 profiles (Phonk, Bass Boost, Deep Bass, Electronic, Rock, Pop, Classical, Custom).
- **Customization & Settings**: Persisted via Jetpack DataStore Preferences — 6 themes (AMOLED Black, Purple Neon, Crimson Night, Midnight Blue, Dynamic Artwork, Light Mode), custom RGB accent picker, scan duration filter, per-app language selector (English, Spanish, French, Arabic), privacy info, and about page.

## Build Instructions

### Requirements
- JDK 17
- Android SDK 35 (`compileSdk = 35`, `minSdk = 26`)

### Build Debug APK
```bash
./gradlew assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

### Build Release APK
```bash
./gradlew assembleRelease
```
Output: `app/build/outputs/apk/release/app-release-unsigned.apk` (or signed `app-release.apk` if `keystore.properties` is configured).
