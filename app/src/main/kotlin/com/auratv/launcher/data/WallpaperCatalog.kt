package com.auratv.launcher.data

import androidx.annotation.DrawableRes
import com.auratv.launcher.R
import java.time.LocalTime

data class WallpaperAsset(
    val info: BuiltInWallpaper,
    @DrawableRes val fullResId: Int,
)

object WallpaperCatalog {
    val all: List<WallpaperAsset> = listOf(
        // Dark Category
        WallpaperAsset(
            info = BuiltInWallpaper("midnight_lake", "Midnight Lake", WallpaperCategory.DARK, isBright = false),
            fullResId = R.drawable.wp_midnight_lake,
        ),
        WallpaperAsset(
            info = BuiltInWallpaper("obsidian_waves", "Obsidian Waves", WallpaperCategory.DARK, isBright = false),
            fullResId = R.drawable.wp_obsidian_waves,
        ),
        WallpaperAsset(
            info = BuiltInWallpaper("aurora_night", "Aurora Night", WallpaperCategory.DARK, isBright = false),
            fullResId = R.drawable.wp_aurora_night,
        ),
        WallpaperAsset(
            info = BuiltInWallpaper("deep_ocean", "Deep Ocean", WallpaperCategory.DARK, isBright = false),
            fullResId = R.drawable.wp_deep_ocean,
        ),
        // Bright Category
        WallpaperAsset(
            info = BuiltInWallpaper("ocean_reef", "Ocean Reef", WallpaperCategory.BRIGHT, isBright = true),
            fullResId = R.drawable.ocean_reef_wallpaper,
        ),
        WallpaperAsset(
            info = BuiltInWallpaper("tropical_escape", "Tropical Escape", WallpaperCategory.BRIGHT, isBright = true),
            fullResId = R.drawable.wp_tropical_escape,
        ),
        WallpaperAsset(
            info = BuiltInWallpaper("pastel_sunrise", "Pastel Sunrise", WallpaperCategory.BRIGHT, isBright = true),
            fullResId = R.drawable.wp_pastel_sunrise,
        ),
        WallpaperAsset(
            info = BuiltInWallpaper("emerald_hills", "Emerald Hills", WallpaperCategory.BRIGHT, isBright = true),
            fullResId = R.drawable.wp_emerald_hills,
        ),
        WallpaperAsset(
            info = BuiltInWallpaper("liquid_sky", "Liquid Sky", WallpaperCategory.BRIGHT, isBright = true),
            fullResId = R.drawable.wp_liquid_sky,
        ),
    )

    fun findById(id: String): WallpaperAsset = all.firstOrNull { it.info.id == id } ?: findById("ocean_reef")

    fun resolveActiveWallpaper(prefs: LauncherPreferences, themeIsLight: Boolean): WallpaperAsset {
        val id = when (prefs.autoWallpaperMode) {
            AutoWallpaperMode.OFF -> prefs.selectedBuiltInWallpaperId
            AutoWallpaperMode.BY_THEME -> if (themeIsLight) prefs.brightThemeWallpaperId else prefs.darkThemeWallpaperId
            AutoWallpaperMode.DAY_NIGHT -> {
                val hour = LocalTime.now().hour
                if (hour in 6..18) prefs.brightThemeWallpaperId else prefs.darkThemeWallpaperId
            }
        }
        return findById(id)
    }
}
