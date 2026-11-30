# Wavefy

A Spotify-style, **ad-free, legal** online music streaming app for Android.

Search any song and stream it online — **no files are stored on the device**.

## Legal music sources (no keys needed)
- **Audius** — full tracks from independent / Creative Commons artists.
- **Deezer** — official **30-second previews** of the commercial catalog.

> Wavefy never downloads, rips, or re-hosts copyrighted audio. It only plays
> the stream/preview URLs that each source officially exposes. No ads, because
> the app is ours.

## App
- Kotlin + Jetpack Compose (Material 3, dark theme)
- Media3 ExoPlayer playback
- OkHttp + Gson networking
- `com.wavefy.app`

## Build the APK (GitHub Actions)
Push to `main` (or run the **Build & Release APK** workflow manually):

1. **Actions → Build & Release APK → Run workflow**, or `git push`.
2. Download the APK from the run's **Artifacts** (`wavefy-apk`).
3. Tag a release to publish it under **Releases**:
   ```bash
   git tag v1.0.0 && git push origin v1.0.0
   ```

## Local build
```bash
cd android
gradle assembleDebug
# output: app/build/outputs/apk/debug/app-debug.apk
```

## Optional backend
`backend/` contains the same Audius + Deezer aggregation as an Express server
(useful if you later want a server-side proxy). The Android app works
standalone without it.

```bash
cd backend && npm install && npm start   # http://localhost:8080/api/search?q=coldplay
```
