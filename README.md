<p align="center">
  <img src="app/src/main/res/drawable-nodpi/tv_banner.webp" alt="HaloDeck — Minimal Deck" width="420" />
</p>

<h1 align="center">HaloDeck — Android TV Launcher</h1>

<p align="center">
  <strong>Simple. Smart. Seamless.</strong><br/>
  A fast, lightweight, frosted-glass custom launcher for <strong>Android TV</strong> and <strong>Google TV</strong>, built with <strong>Kotlin</strong> and <strong>Jetpack Compose for TV</strong>.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Version-1.0-152038?style=for-the-badge" alt="Version 1.0" />
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-0E7490?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20TV-5B21B6?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin Compose TV" />
  <img src="https://img.shields.io/badge/APK%20Size-~4.0%20MB-15181E?style=for-the-badge" alt="APK Size" />
</p>

<p align="center">
  <a href="#-screenshots">📸 Screenshots</a> •
  <a href="#-themes--design-system">🎨 Themes</a> •
  <a href="#-key-features">✨ Features</a> •
  <a href="#-halo-connect--halo-remote">📱 Halo Remote</a> •
  <a href="#-build--install">⚡ Build & Install</a> •
  <a href="#-set-as-default-tv-launcher">📺 Default Launcher</a>
</p>

---

## 📸 Screenshots

| ☀️ **Home — Frosted Light** | 🎨 **Appearance & Theme Presets** |
| :---: | :---: |
| <img src="docs/screenshots/home_frosted_light.png" alt="HaloDeck Home — Frosted Light" width="100%" /> | <img src="docs/screenshots/appearance_themes.png" alt="HaloDeck Appearance & Themes" width="100%" /> |
| *Top bar navigation, Featured media/app card, full 16:9 app banners, and Recent row over pre-rendered blurred backdrop circles.* | *Instant theme switching between **Frosted Light** & **Smoked Glass**, plus built-in Dark, Bright & Custom wallpapers.* |

---

## 🎨 Themes & Design System

HaloDeck ships with a unified two-theme glassmorphism system shared across both the **TV Launcher** and the **Halo Remote** mobile web UI, using pre-rendered blurred backdrop circles for smooth performance on low-end TV boxes:

| Token | ☀️ **Frosted Light** | 🌙 **Smoked Glass** |
| :--- | :--- | :--- |
| **Background** | `#E8EEFC` | `#0B0B0F` |
| **Ambient Circles** | `#FFB3C7` / `#9ECBFF` | `#5B21B6` / `#0E7490` |
| **Surface / Raised** | `#D9FFFFFF` / `#F7FFFFFF` | `#CC16161E` / `#F21C1C26` |
| **Text / Muted** | `#152038` / `#C7152038` | `#FFFFFF` / `#C7FFFFFF` |
| **Focus Fill / Text** | `#152038` / `#FFFFFF` | `#FFFFFF` / `#0B0B0F` |
| **Typography** | **Inter** | **Space Grotesk** |

---

## ✨ Key Features

### 🏠 Home Dashboard & Navigation
- **Clean Top Bar**: Profile/Appearance button, **Search**, **Home**, **Apps** (All Apps), **Library** (Favorites), **Settings**, and live clock.
- **Featured Card**: Displays active media playback (`MediaSessionManager` with album art & *"Watch now"*) or automatically falls back to your most recently used app (*"Open"*).
- **App Rows**: Preserves native 16:9 TV banners (with clean centered icon + label cards when a banner isn't provided), plus a **Recent** row persisted across restarts via DataStore.
- **D-pad First**: Predictable 10-foot remote focus (`1.06x` scale + high-contrast focus fill) with zero focus traps.

### 🔍 Halo Spotlight (Universal Search)
- Instant local search across **installed TV & sideloaded apps**, **Settings**, **Widgets**, **Wallpapers**, and **Local Media**.
- Supports partial matching, keyword aliases, **Levenshtein fuzzy matching** for typos, voice search (where supported), and local search history.

### 🎛️ Halo Control Center
- Slide-over quick-settings panel for **Media Volume**, **Playback**, **Night Mode**, **Theme & Wallpaper Switcher**, **Navigation Speed**, **Sleep Timer** (`15`–`120` min), **Device Health**, **Speed Test**, and direct shortcuts to Android system settings.

### 🌤️ Weather, Clock & Widgets
- **Current Weather & 5-Day Forecast**: Powered by [Open-Meteo](https://open-meteo.com/) (no API key needed) with city search, sunrise/sunset, humidity, wind, pressure, UV index, and offline caching.
- **Automatic SNTP Time Sync**: Queries `time.google.com`, `time.cloudflare.com`, and `pool.ntp.org` to correct clocks on STBs without a battery-backed RTC, with 12h/24h and IANA timezone support (including `Asia/Kolkata`).
- **Widget Manager**: Enable, disable, resize, and reorder dashboard widgets.

### 🖼️ Halo Ambient, Device Health & Speed Test
- **Halo Ambient**: Full-screen idle mode & Android `DreamService` with digital/analog clocks, weather, wallpaper/photo slideshows, OLED clock, fireplace, aquarium, and now-playing presets.
- **Halo Device Health**: Live RAM & storage gauges, sparklines, CPU/uptime/network info, and recent speed test results.
- **Internet Speed Test**: Built-in Cloudflare download/upload/latency/jitter test with Lightweight & Standard modes.

---

## 📱 Halo Connect & Halo Remote

Control your TV directly from any phone browser — **no companion app install required**:

- 🔗 **QR Code Pairing**: Enable **Halo Connect** on TV, scan the QR code with your phone camera, and approve with **Allow** on your TV remote.
- 🔄 **Live Theme Sync**: Halo Remote mirrors your TV's active **Frosted Light** or **Smoked Glass** theme in real time.
- 🎮 **One-Thumb Layout**: Large D-pad/touchpad (with hold-to-repeat & haptics), **Back**, **Home**, **Volume/Mute**, **Media Controls**, **Phone Keyboard**, and a 3-column **Apps** grid (tap to launch, long-press to Favorite/Hide).
- 🛡️ **Private & Local**: Runs an embedded `NanoWSD` HTTP + WebSocket server inside the APK on your local network only — disabled by default, with single-use 5-minute QR tokens, `clientId` device deduplication, and 15 s heartbeat keep-alive.

---

## ⚡ Build & Install

Requires **JDK 17** and **Android SDK Platform 36** (no Android Studio needed):

```powershell
# Run unit tests & build release APK (R8 minified, ~4 MB)
.\gradlew.bat testDebugUnitTest assembleRelease --no-daemon
```

Install onto your Android TV / STB over ADB:

```powershell
adb connect <YOUR_TV_IP>:5555
adb install -r app\build\outputs\apk\release\app-release.apk
```

---

## 📺 Set as Default TV Launcher

1. **Standard Android TV**: Press the **Home** button on your remote and select **HaloDeck** → **Always** (or use **Settings → Set HaloDeck as Default Home**).
2. **Operator STBs (via ADB)**: If the stock launcher overrides `HOME` with a higher intent priority, you can disable it for user 0 and set HaloDeck as default:
   ```powershell
   adb shell pm disable-user --user 0 <STOCK_LAUNCHER_PACKAGE>
   adb shell cmd package set-home-activity com.auratv.launcher/.MainActivity
   adb shell cmd role add-role-holder android.app.role.HOME com.auratv.launcher
   ```
   *(Re-enable anytime with `adb shell pm enable <STOCK_LAUNCHER_PACKAGE>`.)*

---

## 📦 Open-Source Dependencies

| Library | Purpose | License |
| :--- | :--- | :--- |
| **Jetpack Compose for TV & AndroidX** | UI, DataStore, Lifecycle, Baseline Profile | Apache-2.0 |
| **NanoHTTPD / NanoWSD** (`2.3.1`) | Embedded Halo Connect HTTP & WebSocket server | BSD-3-Clause |
| **ZXing Core** (`3.5.3`) | QR code generation | Apache-2.0 |
| **Coil Compose** (`2.7.0`) | Async image loading | Apache-2.0 |
