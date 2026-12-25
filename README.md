# HaloDeck — Custom Android TV Launcher

**HaloDeck** is a minimalist, glassmorphic custom launcher for Android TV built with **Jetpack Compose for TV** (`androidx.tv:tv-material`).

## Features
- **Minimalist Home Screen**: Time-aware greeting, **Favorites** row, **Watch Next** row, **TV Channels** rows, and **Installed Apps** row.
- **10-Foot App Drawer**: Adaptive grid with *All Apps*, *TV Apps*, *Other Apps*, and *Hidden* filters.
- **App Management**: Long-press (or press `Menu`) on any app to open, pin/unpin to Favorites, reorder left/right, hide/unhide, view App Info, or uninstall.
- **Ambient Themes & Custom Wallpapers**: 5 built-in animated aurora presets, custom image wallpaper picker, adjustable background blur and dimming.
- **Top Status Bar**: Live clock (12h/24h), date, network status (Wi-Fi/Ethernet), Bluetooth indicator, weather chip, and quick System Settings access.
- **Watch Next & Channels**: Integrates with Android TV `TvContractCompat` Watch Next and Preview Channels (with an optional preview fallback).

## Build & Install (Lightweight CLI Setup)
Requires **JDK 17** and Android SDK Platform 36 (no Android Studio needed):

```powershell
.\gradlew.bat assembleDebug
```

Sideload to your Android TV via `adb`:

```powershell
adb connect <YOUR_TV_IP>:5555
adb install -r app\build\outputs\apk\debug\app-debug.apk
```
