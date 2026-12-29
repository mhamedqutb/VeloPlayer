<p align="center">
  <img src="docs/icon.png" width="120" height="120" alt="VeloPlayer Icon" />
</p>

<h1 align="center">VeloPlayer — Universal Video Player &amp; Live Streamer</h1>

<p align="center">
  <strong>مشغل فيديو أوفلاين وبث مباشر • بدون إعلانات 100% • يعمل على جميع هواتف أندرويد (7.0 إلى 15+)</strong>
</p>

<p align="center">
  Ad-free, lightweight, open-source Android video player inspired by LPlayer-VistaWave — built with <strong>Kotlin, Jetpack Compose &amp; Media3 (ExoPlayer)</strong>.
</p>

---

## ✨ Features / المميزات

### 1. Offline Local Library / مكتبة الفيديو المحلية (أوفلاين)
- Automatic MediaStore scan across **Android 7.0 – 15** (supports full & partial media access)
- **Open Any File** picker (SAF) for videos stored anywhere (`MP4`, `MKV`, `AVI`, `WEBM`, `TS`, `MOV`, `FLV`, `3GP`)
- **Continue Watching** carousel with auto-resume progress bars
- **Folders browser** grouped automatically by directory
- **Smart sorting & filtering**: Newest, Name, Duration, File Size, Most Watched
- **Custom Labels / Categories** (Movies, Series, Sports, Documentaries, Clips, or your own tags)
- **Grid / List** view toggle & instant search
- **Private Space (PIN Vault)**: Hide sensitive videos behind a SHA-256 hashed 4-digit PIN

### 2. Online & Live Streaming / البث المباشر والروابط (أونلاين)
- Supports **HLS (`.m3u8`)**, **MPEG-DASH (`.mpd`)**, **RTSP (`rtsp://`)**, **RTMP/RTMPS (`rtmp://`)**, **SmoothStreaming (`.ism`)**, and direct **HTTP/HTTPS** video links (`.mp4`, `.mkv`, `.ts`, `.webm`, `.flv`, `.mov`, `.avi`)
- **Custom HTTP Headers**: `User-Agent` (with VLC / Chrome / IPTV presets), `Referer`, `Origin`, `Cookie`, `Authorization`, and arbitrary `Key: Value` headers
- **M3U / IPTV Playlist Support**: Import from URL or local `.m3u/.m3u8` file with `#EXTINF` logos, groups, and `#EXTVLCOPT` header parsing
- **Open Links Directly** from Chrome, Telegram, WhatsApp, or File Managers (`ACTION_VIEW` & `ACTION_SEND`)
- **Built-in Public Test Streams** (Big Buck Bunny HLS, Tears of Steel DASH, Sintel HLS, Direct MP4)
- **HTTP Cleartext Enabled** for local LAN & IPTV live links

### 3. Pro Playback & LPlayer-Style Enhancements / تحكم احترافي وتحسين الصورة
- **Real-Time Picture Enhancement** (GPU hardware `ColorMatrix` on `TextureView`): Brightness, Contrast, Saturation, Warmth Filter + 6 one-tap presets (`Normal`, `Vivid`, `Cinema`, `Classic Boost`, `HDR Pop`, `Night`)
- **Audio Boost**: Hardware `LoudnessEnhancer` up to **200% (+1000 mB)**
- **Variable Playback Speed**: `0.25×` – `4.0×` + **Long-press anywhere for 2× hold**
- **Touch Gestures**: Vertical swipe left (brightness) / right (volume), horizontal swipe (seek preview), double-tap (`±10s`), screen lock
- **Adaptive Quality & Audio Track Selector** (`Auto`, `1080p`, `720p`, `480p`, multi-audio)
- **Subtitles**: Embedded tracks + load external `.srt`, `.vtt`, `.ass`/`.ssa` files
- **Picture-in-Picture (PiP)**, **Sleep Timer**, **Aspect Ratio toggle** (`FIT` / `FILL` / `ZOOM`), **LIVE badge & GO LIVE button**, **Playlist Next / Previous**
- **Bilingual UI**: Full **Arabic (RTL)** & **English (LTR)** with instant in-app switch

### 4. Privacy & Compatibility / الخصوصية والتوافق
- **0% Ads • 0 Trackers • 0 In-App Purchases**
- **Universal APK**: Works on `arm64-v8a`, `armeabi-v7a`, `x86_64`, and `x86`
- **Min SDK**: Android 7.0 (API 24) • **Target SDK**: Android 15 (API 35)

---

## 📥 Download / التحميل
Grab the latest universal signed APK (`VeloPlayer-v1.0.0-universal.apk`) from the **Releases** tab of this repository.

## 🛠️ Build from Source
```bash
git clone https://github.com/mhamedqutb/VeloPlayer.git
cd VeloPlayer
gradle assembleRelease
```
The built universal APK is located at `app/build/outputs/apk/release/app-release.apk`.

## 📄 License
MIT License — free to use, modify, and share with zero ads forever.
