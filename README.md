<p align="center">
  <img src="branding/svg/halodeck-wordmark-horizontal.svg" alt="HaloDeck — Minimal Deck" width="320" />
</p>

# HaloDeck — Custom Android TV Launcher

**HaloDeck** is a modern, lightweight, frosted-glass custom launcher for **Android TV** and **Google TV**, built with **Kotlin** and **Jetpack Compose for TV** (`androidx.tv:tv-material`). Designed for 10-foot D-pad navigation, low-end set-top boxes, and 4K televisions alike.

---

## Key Features

### Glassmorphism & Theme Engine
- **Crystal Glass**: Clean translucent frosted-glass panels (`12%` opacity, `1.dp` illuminated border, adaptive tinting for bright/dark wallpapers, zero heavy bevels or drop-shadow artifacts).
- **Liquid Glass**: Optional Android 13+ AGSL `RuntimeShader` optical edge curvature & specular highlights with **Lite**, **Balanced**, and **Ultra** quality presets (and lightweight gradient fallback on Android < 13).
- **Additional Presets**: `Glass`, `AMOLED Black`, `Minimal`, `Dark Slate`, `Light Frost`, and `Dynamic Color` (Material You on Android 12+).
- **9 Built-in 16:9 Wallpapers**:
  - **Dark**: *Midnight Lake*, *Obsidian Waves*, *Aurora Night*, *Deep Ocean*
  - **Bright**: *Ocean Reef*, *Tropical Escape*, *Pastel Sunrise*, *Emerald Hills*, *Liquid Sky*
  - Plus local static image & looping video wallpapers, full-screen preview, and automatic theme/day-night switching.

### Bento Dashboard & Widgets
- **Now Playing**: `MediaSessionManager` integration (`HaloMediaListenerService`) with album art, track/artist/album, and Play/Pause/Next/Prev controls (with `AudioManager` media key fallback).
- **Current Weather & 5-Day Forecast**: Powered by [Open-Meteo](https://open-meteo.com/) (no API key required) with city geocoding search, sunrise/sunset, humidity, wind, pressure, UV index, and offline caching.
- **Widget Manager**: Enable, disable, resize (`Compact`, `Standard`, `Wide`), and reorder widgets (including Clock, System Info, Network, and Storage).

### Halo Spotlight (Universal Search)
- Instant local search across **Applications** (TV & sideloaded), **Settings**, **Widgets**, **Wallpapers**, and **Local Media**.
- Supports partial matching, keyword aliases, and **Levenshtein fuzzy matching** for typos (e.g., `netflx` → *Netflix*).
- Supports TV remote **Search** key shortcut, Android Speech Recognition voice search, and local recent search history.

### Halo Control Center
- Right-side frosted glass quick-settings drawer (`92%` opaque with background dim).
- **Direct Controls**: Media Volume, Media Playback, Night Mode, Theme Switcher, Wallpaper Switcher, Navigation Speed, Performance Mode, Sleep Timer (`15`–`120` min standby screen), and Internet Speed Test.
- **System Shortcuts**: Clearly labeled shortcuts to Android Wi-Fi, Bluetooth, Display, Sound, and System Settings.
- Customizable and reorderable tiles.

### Built-in Internet Speed Test
- Asynchronous network measurement via Cloudflare Speed Test endpoints (`speed.cloudflare.com`).
- Measures real **Download (Mbps)**, **Upload (Mbps)**, **Latency (ms)**, and **Jitter (ms)** with immediate cancellation, **Lightweight (~7 MB)** vs **Standard (~28 MB)** modes, and local test history.

### Automatic SNTP Date & Time Sync
- Queries `time.google.com`, `time.cloudflare.com`, and `pool.ntp.org` over UDP port 123 to calculate and cache a network time offset when a TV/STB lacks a battery-backed RTC.
- Supports automatic or manual IANA time zones (including `Asia/Kolkata`), 12h/24h formats, seconds display, and custom date formats without recomposing the app grid.

### Halo Ambient Display Mode
- Full-screen ambient mode with 9 presets: **Minimal Digital**, **Analog Clock**, **Clock & Weather**, **Wallpaper Slideshow**, **OLED Black Clock**, **Photo Slideshow**, **Fireplace Scene**, **Aquarium Scene**, and **Now Playing**.
- Configurable inactivity auto-activation (`1`–`30` min, active only while HaloDeck is in foreground), OLED pixel shifting, and native Android `DreamService` registration.

### Halo Device Health
- Live system monitoring dashboard (and optional Home widget) showing Manufacturer/Model, Android version, processor cores, circular RAM & Storage gauges, live 3s RAM & Network traffic sparklines, uptime, thermal zone temperature (or `Not Available` when restricted), and latest Speed Test results.

### Startup Animation
- Cold-start-only cinematic **HaloDeck** logo reveal with **Classic Halo**, **Liquid Reveal**, **Crystal Pulse**, **Minimal Fade**, and **Disabled** presets (automatically skipped in Performance Mode or when system animator scale is `0`).

### Halo Connect & Halo Remote (Smartphone Companion)
- **Zero App Install Needed**: Open **Halo Connect** on your TV, scan the QR code with your phone camera, and approve the connection on your TV remote.
- **Halo Remote Web/PWA Interface**: Responsive glassmorphic remote served directly from your TV over your local Wi-Fi/Ethernet:
  - Circular **D-Pad** (with hold-to-repeat & optional haptics), **Back**, **Halo Home**, **Search**, **Volume / Mute**, **Media Playback**, and **Phone Keyboard** → **Halo Spotlight**.
  - **Apps** tab: Search, launch, pin/unpin favorites, hide/unhide, and reorder favorites.
  - **Customize** tab: Switch themes, wallpapers, card styles, and upload custom wallpapers (`JPEG`/`PNG`/`WebP`, max 10 MB) directly from your phone gallery.
  - **My Televisions**: Save, rename, and switch between multiple paired HaloDeck TVs.
- **Security**: Disabled by default; requires explicit TV-side Allow/Deny approval, single-use 5-minute pairing tokens, per-IP rate limiting, local host validation, and revocable session tokens. Local HTTP is used on private networks only.

---

## Open-Source Dependencies & Licenses
- **NanoHTTPD & NanoHTTPD-WebSocket** (`2.3.1`) — BSD-3-Clause
- **ZXing Core** (`3.5.3`) — Apache-2.0
- **Coil Compose** (`2.7.0`) — Apache-2.0
- **AndroidX / Jetpack Compose for TV / DataStore** — Apache-2.0

### Navigation & Performance
- **Navigation Performance Modes**: `Instant` (`0ms`), `Smooth` (default, `110ms` / `1.025x` GPU scale), and `Cinematic`.
- Floating overlay **Sidebar** (*Home*, *All Apps*, *Favorites*, *Widgets*, *Appearance*, *Settings*) that expands smoothly on focus without shifting the app grid.
- Native full-width **TV Banners** preserved by default (`Original Banners` vs `Glass Cards` toggle).

---

## Build & Install (Lightweight CLI Setup)

Requires **JDK 17** and Android SDK Platform 36 (no Android Studio required):

```powershell
.\gradlew.bat assembleDebug
```

Run unit tests:

```powershell
.\gradlew.bat testDebugUnitTest
```

Sideload onto your Android TV / STB via `adb`:

```powershell
adb connect <YOUR_TV_IP>:5555
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Press **Home** on your TV remote or open **Appearance → Set HaloDeck as Default Home** to set HaloDeck as your default launcher.

---

## Beginner-Friendly Installation & Setup (No ADB / Root Required)

1. **Install the APK**: Download the latest `HaloDeck-*.apk` onto a USB drive (or send it via a local file-transfer app), open it with any Android TV file manager, and allow **Install unknown apps** when prompted.
2. **Open HaloDeck**: Launch **HaloDeck** from your TV's app drawer.
3. **Set as Default Home (Where Supported)**: Open **Appearance → Set HaloDeck as Default Home** or press the **Home** button on your remote and select **HaloDeck**.
   - *Note*: Some TV/STB manufacturers (including certain operator set-top boxes) restrict third-party default launchers and may automatically return to the stock home screen.
4. **Choose a Performance Mode**: Go to **Appearance → Performance Mode** and pick **Auto** (recommended), **Lite** (best for 1–2 GB RAM sticks/boxes), **Balanced**, or **Ultra** (API 33+ Liquid Glass shaders).
5. **Customize Wallpapers, Favorites & Widgets**:
   - Long-press (or press **Menu**) on any app card to **Pin/Unpin Favorite**, reorder, hide, or open App Info.
   - Open **Widgets** from the sidebar or top bar to enable/disable, resize, or reorder dashboard widgets.
6. **Connect Your Phone with Halo Connect**:
   - Ensure your phone and TV are on the same local Wi-Fi/Ethernet network.
   - Open **Halo Connect** in the sidebar and enable it.
   - Scan the QR code with your phone camera, then select **Allow** on your TV remote.
   - On Android Chrome / iPhone Safari, use **Add to Home Screen** to install **Halo Remote** as a web app shortcut.
   - To revoke a phone, open **Halo Connect** on your TV and select **Revoke** or **Forget All Devices**.

### Offline & Privacy Behavior
- **Works Offline**: Home, All Apps, Favorites, app launching, local wallpapers, themes, settings, clock (using cached SNTP offset), and **Halo Remote** over local Wi-Fi/Ethernet.
- **Requires Internet**: Live Weather & 5-Day Forecast (Open-Meteo), SNTP time sync (`time.google.com` / `time.cloudflare.com` / `pool.ntp.org`), and the opt-in **Internet Speed Test** (Cloudflare).
- **Zero Telemetry**: HaloDeck has no analytics, ads, accounts, or cloud servers. Personal wallpapers stay on your TV.

## Permissions & Platform Notes
- `QUERY_ALL_PACKAGES`: Required on Android 11+ to discover installed TV and sideloaded applications.
- `BIND_NOTIFICATION_LISTENER_SERVICE`: Optional user opt-in in Android **Notification Access** to read third-party `MediaSession` metadata/artwork.
- `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `INTERNET`: Used for connectivity status, Open-Meteo weather, SNTP time sync, and Cloudflare speed tests.
- **Sleep Timer**: Non-system launchers cannot hardware-power-off a TV without `DEVICE_POWER`; HaloDeck dims the screen into a wake-on-keypress standby overlay.
