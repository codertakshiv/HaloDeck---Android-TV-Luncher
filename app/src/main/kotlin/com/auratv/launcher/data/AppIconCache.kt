package com.auratv.launcher.data

import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AppIconCache {
    private val cache = LruCache<String, ImageBitmap>(120)

    fun getCached(key: String): ImageBitmap? = cache.get(key)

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
