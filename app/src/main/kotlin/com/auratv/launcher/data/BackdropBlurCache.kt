package com.auratv.launcher.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import java.util.concurrent.ConcurrentHashMap

/**
 * Generates and caches a pre-blurred copy of the active theme's 960x540 background
 * (at 0.5x scale = 480x270, with ~24dp equivalent blur radius) so every glass card
 * can draw the exact aligned blurred backdrop behind it on all Android versions (API 26+).
 */
object BackdropBlurCache {
    private const val WIDTH = 480
    private const val HEIGHT = 270
    private const val SCALE = 0.5f
    private const val BLUR_RADIUS_HALF = 12 // 12px at 0.5x == 24dp on 960x540

    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    fun getOrCreate(theme: ThemePreset): ImageBitmap {
        return cache.getOrPut(theme.id) {
            renderAndBlur(theme).asImageBitmap()
        }
    }

    fun clear() {
        cache.clear()
    }

    private fun renderAndBlur(theme: ThemePreset): Bitmap {
        val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(theme.backgroundColor.toArgb())

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        // Circle 1: 300 wide, left 570, top 60
        paint.color = theme.circle1Color.toArgb()
        val r1 = (300f * SCALE) * 0.5f
        canvas.drawCircle(570f * SCALE + r1, 60f * SCALE + r1, r1, paint)

        // Circle 2: 330 wide, left -60, top 270
        paint.color = theme.circle2Color.toArgb()
        val r2 = (330f * SCALE) * 0.5f
        canvas.drawCircle(-60f * SCALE + r2, 270f * SCALE + r2, r2, paint)

        boxBlur(bmp, BLUR_RADIUS_HALF)
        boxBlur(bmp, BLUR_RADIUS_HALF)
        return bmp
    }

    private fun boxBlur(bmp: Bitmap, radius: Int) {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        val temp = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        val div = radius * 2 + 1

        // Horizontal pass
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

        // Vertical pass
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
