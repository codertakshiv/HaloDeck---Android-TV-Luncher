# Contributing to HaloDeck

Thank you for your interest in contributing to **HaloDeck**!

## Project Structure

Source code lives under `app/src/main/kotlin/com/auratv/launcher/`:
- `MainActivity.kt` — Activity entry point, overlay hosting, and D-pad / Back / focus restoration coordination
- `data/` — Repositories, preferences (`DataStore`), `AppIconCache`, `WallpaperCatalog`, `ThemePresets`, `SpotlightSearchEngine`, `TimeSyncRepository`, `WeatherRepository`, `MediaSessionRepository`, `DeviceHealthRepository`, `SpeedTestRepository`, `FeatureDiagnostics`
- `connect/` — `HaloConnectServer` (NanoHTTPD + WebSocket), `HaloConnectAuthManager`, `QrCodeGenerator`, `NetworkAddressResolver`
- `ui/home/`, `ui/apps/`, `ui/widgets/`, `ui/settings/` — Core screens
- `ui/spotlight/`, `ui/controlcenter/`, `ui/ambient/`, `ui/health/`, `ui/speedtest/`, `ui/connect/` — Feature overlays
- `ui/components/` — Reusable glass surfaces (`GlassBox`, `LiquidGlassBox`), `AppCard`, `SideNavRail`, `DashboardHeader`, `BentoWidgetsRow`, `AmbientWallpaper`
- `app/src/main/assets/haloremote/` — Self-contained Halo Remote mobile web/PWA frontend (vanilla HTML/CSS/JS, zero external CDNs)

## Coding Conventions

- Keep Android TV 10-foot D-pad navigation first: every interactive control must be focusable, reachable with directional keys, and never trap focus.
- Avoid blocking the main UI thread with PackageManager scans, image decoding, or network calls; use `Dispatchers.IO` and lazy initialization.
- Keep optional features (`HaloConnectServer`, `DeviceHealth`, `SpeedTest`, `HaloAmbient`) inactive until enabled or opened.
- Do not add analytics, telemetry, external CDNs, or mandatory accounts.

## Testing Before Submitting

Run the unit test suite and verify both debug and release builds:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug assembleRelease
```
