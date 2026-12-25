package com.auratv.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(name = "auratv_prefs")

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val PINNED_PACKAGES = stringPreferencesKey("pinned_packages_ordered")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val THEME_PRESET_ID = stringPreferencesKey("theme_preset_id")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val BLUR_AMOUNT = floatPreferencesKey("blur_amount")
        val DIM_AMOUNT = floatPreferencesKey("dim_amount")
        val USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
        val SHOW_WATCH_NEXT = booleanPreferencesKey("show_watch_next")
        val SHOW_DEMO_CHANNELS = booleanPreferencesKey("show_demo_channels")
    }

    val preferences: Flow<LauncherPreferences> = context.launcherDataStore.data.map { prefs ->
        val pinnedRaw = prefs[Keys.PINNED_PACKAGES].orEmpty()
        val pinnedList = if (pinnedRaw.isBlank()) {
            emptyList()
        } else {
            pinnedRaw.split("|").filter { it.isNotBlank() }
        }
        LauncherPreferences(
            pinnedPackages = pinnedList,
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            themePresetId = prefs[Keys.THEME_PRESET_ID] ?: "midnight_aurora",
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI]?.takeIf { it.isNotBlank() },
            blurAmount = prefs[Keys.BLUR_AMOUNT] ?: 0.35f,
            dimAmount = prefs[Keys.DIM_AMOUNT] ?: 0.40f,
            use24HourClock = prefs[Keys.USE_24H_CLOCK] ?: false,
            showWatchNext = prefs[Keys.SHOW_WATCH_NEXT] ?: true,
            showDemoChannels = prefs[Keys.SHOW_DEMO_CHANNELS] ?: true,
        )
    }

    suspend fun togglePin(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PACKAGES]
                ?.split("|")
                ?.filter { it.isNotBlank() }
                ?.toMutableList()
                ?: mutableListOf()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                current.add(packageName)
            }
            prefs[Keys.PINNED_PACKAGES] = current.joinToString("|")
        }
    }

    suspend fun movePinnedApp(packageName: String, delta: Int) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PACKAGES]
                ?.split("|")
                ?.filter { it.isNotBlank() }
                ?.toMutableList()
                ?: return@edit
            val index = current.indexOf(packageName)
            if (index == -1) return@edit
            val newIndex = (index + delta).coerceIn(0, current.lastIndex)
            if (newIndex != index) {
                current.removeAt(index)
                current.add(newIndex, packageName)
                prefs[Keys.PINNED_PACKAGES] = current.joinToString("|")
            }
        }
    }

    suspend fun setInitialPinnedIfEmpty(defaultPackages: List<String>) {
        context.launcherDataStore.edit { prefs ->
            if (!prefs.contains(Keys.PINNED_PACKAGES) && defaultPackages.isNotEmpty()) {
                prefs[Keys.PINNED_PACKAGES] = defaultPackages.joinToString("|")
            }
        }
    }

    suspend fun toggleHidden(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = (prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()).toMutableSet()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                current.add(packageName)
            }
            prefs[Keys.HIDDEN_PACKAGES] = current
        }
    }

    suspend fun setThemePreset(presetId: String) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET_ID] = presetId
        }
    }

    suspend fun setCustomWallpaperUri(uri: String?) {
        context.launcherDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(Keys.CUSTOM_WALLPAPER_URI)
            } else {
                prefs[Keys.CUSTOM_WALLPAPER_URI] = uri
            }
        }
    }

    suspend fun setBlurAmount(amount: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.BLUR_AMOUNT] = amount.coerceIn(0f, 1f)
        }
    }

    suspend fun setDimAmount(amount: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.DIM_AMOUNT] = amount.coerceIn(0.1f, 0.85f)
        }
    }

    suspend fun setUse24HourClock(use24h: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.USE_24H_CLOCK] = use24h
        }
    }

    suspend fun setShowWatchNext(show: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SHOW_WATCH_NEXT] = show
        }
    }

    suspend fun setShowDemoChannels(show: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SHOW_DEMO_CHANNELS] = show
        }
    }
}
