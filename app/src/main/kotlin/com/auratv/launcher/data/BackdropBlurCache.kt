package com.auratv.launcher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Generates and caches a pre-blurred copy of the active background (at 0.5x scale = 480x270,
 * with ~24dp equivalent blur radius) on a background thread so every glass card can draw
 * the exact aligned blurred backdrop behind it on all Android versions (API 26+).
 */
object BackdropBlurCache {
    private const val WIDTH = 480
    private const val HEIGHT = 270
    private const val SCALE = 0.5f
    private const val BLUR_RADIUS_HALF = 12 // 12px at 0.5x == 24dp on 960x540

    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    fun cacheKey(theme: ThemePreset, preferences: LauncherPreferences): String {
        return when (preferences.wallpaperMode) {
            WallpaperMode.IMAGE -> "img_${preferences.customWallpaperUri.orEmpty()}"
            WallpaperMode.BUILT_IN -> "builtin_${preferences.selectedBuiltInWallpaperId}_${theme.isLight}"
            else -> "theme_${theme.id}"
        }
    }

    fun getCached(key: String): ImageBitmap? = cache[key]

    suspend fun getOrCreateAsync(
        context: Context,
        theme: ThemePreset,
        preferences: LauncherPreferences,
    ): ImageBitmap {
        val key = cacheKey(theme, preferences)
        cache[key]?.let { return it }
        return withContext(Dispatchers.Default) {
            cache[key]?.let { return@withContext it }
            val bmp = when (preferences.wallpaperMode) {
                WallpaperMode.IMAGE -> decodeAndScaleUri(context, preferences.customWallpaperUri)
                WallpaperMode.BUILT_IN -> {
                    val asset = WallpaperCatalog.resolveActiveWallpaper(preferences, theme.isLight)
                    decodeAndScaleResource(context, asset.fullResId)
                }
                else -> null
            } ?: renderThemeCircles(theme)

            boxBlur(bmp, BLUR_RADIUS_HALF)
            boxBlur(bmp, BLUR_RADIUS_HALF)
            val img = bmp.asImageBitmap()
            cache[key] = img
            img
        }
    }

    fun clear() {
        cache.clear()
    }

    private fun decodeAndScaleUri(context: Context, uriStr: String?): Bitmap? {
        if (uriStr.isNullOrBlank()) return null
        return runCatching {
            val uri = Uri.parse(uriStr)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, WIDTH, HEIGHT)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null
            scaleCenterCrop(decoded)
        }.getOrNull()
    }

    private fun decodeAndScaleResource(context: Context, resId: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, WIDTH, HEIGHT)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return null
            scaleCenterCrop(decoded)
        }.getOrNull()
    }

    private fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (srcH > reqH || srcW > reqW) {
            val halfH = srcH / 2
            val halfW = srcW / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleCenterCrop(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val scale = maxOf(WIDTH.toFloat() / src.width, HEIGHT.toFloat() / src.height)
        val dw = src.width * scale
        val dh = src.height * scale
        val left = (WIDTH - dw) * 0.5f
        val top = (HEIGHT - dh) * 0.5f
        canvas.drawBitmap(
            src,
            null,
            android.graphics.RectF(left, top, left + dw, top + dh),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
        if (src != out) src.recycle()
        return out
    }

    private fun renderThemeCircles(theme: ThemePreset): Bitmap {
        val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(theme.backgroundColor.toArgb())

        // Softened circles (~60% opacity) with wide blur so they never cut a hard edge behind text
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = theme.circle1Color.copy(alpha = 0.60f).toArgb()
        val r1 = (300f * SCALE) * 0.5f
        canvas.drawCircle(570f * SCALE + r1, 60f * SCALE + r1, r1, paint)

        paint.color = theme.circle2Color.copy(alpha = 0.60f).toArgb()
        val r2 = (330f * SCALE) * 0.5f
        canvas.drawCircle(-60f * SCALE + r2, 270f * SCALE + r2, r2, paint)
        return bmp
    }

    private fun boxBlur(bmp: Bitmap, radius: Int) {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        val temp = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        val div = radius * 2 + 1

        for (y in 0 until h) {
            val rowOffset = y * w
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (i in -radius..radius) {
                val p = pixels[rowOffset + i.coerceIn(0, w - 1)]
                rSum += (p shr 16) and 0xFF
                gSum += (p shr 8) and 0xFF
                bSum += p and 0xFF
            }
            for (x in 0 until w) {
                temp[rowOffset + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val addIdx = (x + radius + 1).coerceIn(0, w - 1)
                val remIdx = (x - radius).coerceIn(0, w - 1)
                val pAdd = pixels[rowOffset + addIdx]
                val pRem = pixels[rowOffset + remIdx]
                rSum += ((pAdd shr 16) and 0xFF) - ((pRem shr 16) and 0xFF)
                gSum += ((pAdd shr 8) and 0xFF) - ((pRem shr 8) and 0xFF)
                bSum += (pAdd and 0xFF) - (pRem and 0xFF)
            }
        }

        for (x in 0 until w) {
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (i in -radius..radius) {
                val p = temp[i.coerceIn(0, h - 1) * w + x]
                rSum += (p shr 16) and 0xFF
                gSum += (p shr 8) and 0xFF
                bSum += p and 0xFF
            }
            for (y in 0 until h) {
                pixels[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val addY = (y + radius + 1).coerceIn(0, h - 1)
                val remY = (y - radius).coerceIn(0, h - 1)
                val pAdd = temp[addY * w + x]
                val pRem = temp[remY * w + x]
                rSum += ((pAdd shr 16) and 0xFF) - ((pRem shr 16) and 0xFF)
                gSum += ((pAdd shr 8) and 0xFF) - ((pRem shr 8) and 0xFF)
                bSum += (pAdd and 0xFF) - (pRem and 0xFF)
            }
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    }
}
