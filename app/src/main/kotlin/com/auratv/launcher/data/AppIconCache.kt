package com.auratv.launcher.data

import android.content.ComponentCallbacks2
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AppIconCache {
    private val cache = LruCache<String, ImageBitmap>(96)

    fun getCached(key: String): ImageBitmap? = cache.get(key)

    fun invalidatePackage(packageName: String) {
        cache.remove("b_$packageName")
        cache.remove("i_$packageName")
    }

    fun onTrimMemory(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE -> cache.evictAll()
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> cache.trimToSize(32)
        }
    }

    suspend fun getOrLoad(
        key: String,
        drawable: Drawable?,
        width: Int,
        height: Int,
    ): ImageBitmap? {
        if (drawable == null) return null
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            cache.get(key)?.let { return@withContext it }
            val bitmap = runCatching {
                drawable.toBitmap(width = width, height = height).asImageBitmap()
            }.getOrNull()
            if (bitmap != null) {
                cache.put(key, bitmap)
            }
            bitmap
        }
    }
}
