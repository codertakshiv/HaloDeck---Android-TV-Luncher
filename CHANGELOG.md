# Changelog

## [1.0] - Initial Open-Source Release & Optimization

### Features
- **Glassmorphism Themes**: Crystal Glass, Liquid Glass (Android 13+ AGSL `RuntimeShader` with Lite/Balanced/Ultra presets and pre-13 fallback), Glass, AMOLED Black, Minimal, Dark Slate, Light Frost, and Dynamic Color.
- **Wallpapers**: 9 bundled 16:9 wallpapers (Dark & Bright categories), custom local image & video wallpapers, full-screen preview, and automatic light/dark wallpaper switching.
- **Bento Dashboard & Widgets**: Now Playing (`MediaSessionManager`), Current Weather & 5-Day Forecast (Open-Meteo), Digital Clock, System Info, Device Health, Network Status, and Storage Info.
- **Halo Spotlight**: Fuzzy local search across apps, settings, widgets, wallpapers, and media with voice search support.
- **Halo Control Center**: Quick-settings drawer for volume, media, night mode, theme/wallpaper switching, navigation mode, sleep timer, and system shortcuts.
- **Halo Ambient Mode**: 9 ambient presets with OLED pixel shifting and `DreamService` integration.
- **Halo Device Health & Internet Speed Test**: Live RAM/storage/network gauges and Cloudflare-backed throughput/latency/jitter testing.
- **SNTP Date & Time Sync**: Network time offset calculation for devices without a battery-backed RTC.
- **Halo Connect & Halo Remote**: Embedded local HTTP/WebSocket companion remote with QR pairing, TV-side approval, remembered devices, and mobile PWA support.

### Optimization Phases
- **Phase 01 (D-pad Navigation & Focus)**: Zero-reflow `SideNavRail` overlay, deduplicated key/click handling on `AppCard` and `RailNavItem`, per-tab focus restoration, incomplete-row vertical navigation, and bounded Halo Remote key buffering.
- **Phase 02 (Lazy Initialization)**: Lazy Spotlight indexing, widget-gated weather & MediaSession observers, conditional TV channel & ambient timer activation, and debug-only `FeatureDiagnostics`.
- **Phase 03 (Runtime, Graphics & Memory)**: Merged wallpaper dim/night overdraw, `ColorFilter` fast-path, downsampled custom image loading, `VideoView` release cleanup, `AUTO` hardware-tier resolution, event-driven `MediaSessionManager` callbacks, 30s hardware-stats caching, `AppIconCache` package invalidation, and duplicate cold-start scan removal.
- **Phase 04 (Build & Release Prep)**: Removed unused `navigation3`, `kotlinx.serialization`, and `ui-tooling-preview` dependencies, tightened R8 keep rules, excluded `DebugProbesKt.bin`, audited security/permissions, and added open-source documentation.
