package com.example.ioslauncher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private val processedIconCache = mutableMapOf<String, ImageBitmap>()

fun getAutoTintedIcon(packageName: String, drawable: Drawable, accentColor: Color): ImageBitmap {
    val cacheKey = "${packageName}_${accentColor.toArgb()}"
    processedIconCache[cacheKey]?.let { return it }

    val size = 128
    val rawBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(rawBitmap)

    // 1. Если это современная адаптивная иконка (Android 8+), берем ТОЛЬКО передний слой (логотип без фона)
    var hasSeparateForeground = false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
        drawable.foreground?.let { fg ->
            // Увеличиваем масштаб переднего слоя, так как в AdaptiveIcon он занимает центральные 66%
            val pad = -(size * 0.22f).toInt()
            fg.setBounds(pad, pad, size - pad, size - pad)
            fg.draw(canvas)
            hasSeparateForeground = true
        }
    }

    if (!hasSeparateForeground) {
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
    }

    // 2. Попиксельный анализ и перекраска в единый акцентный тон
    val pixels = IntArray(size * size)
    rawBitmap.getPixels(pixels, 0, size, 0, 0, size, size)

    // Определяем цвет фона по углам иконки (если фон не прозрачный)
    val cornerPixel = pixels[size * 4 + 4]
    val cornerAlpha = (cornerPixel ushr 24) and 0xFF
    val bgR = (cornerPixel shr 16) and 0xFF
    val bgG = (cornerPixel shr 8) and 0xFF
    val bgB = cornerPixel and 0xFF
    val removeSolidBg = !hasSeparateForeground && cornerAlpha > 200

    val targetR = (accentColor.red * 255).toInt()
    val targetG = (accentColor.green * 255).toInt()
    val targetB = (accentColor.blue * 255).toInt()

    var minLum = 255f
    var maxLum = 0f
    val luminances = FloatArray(pixels.size)

    for (i in pixels.indices) {
        val c = pixels[i]
        val a = (c ushr 24) and 0xFF
        if (a < 20) {
            luminances[i] = -1f
            continue
        }
        val r = (c shr 16) and 0xFF
        val g = (c shr 8) and 0xFF
        val b = c and 0xFF

        // Если фон сплошной (как у старых игр), вырезаем пиксели, близкие по цвету к углам
        if (removeSolidBg) {
            val diff = abs(r - bgR) + abs(g - bgG) + abs(b - bgB)
            if (diff < 65) {
                luminances[i] = -1f
                continue
            }
        }

        val lum = 0.299f * r + 0.587f * g + 0.114f * b
        luminances[i] = lum
        if (lum < minLum) minLum = lum
        if (lum > maxLum) maxLum = lum
    }

    val lumRange = max(1f, maxLum - minLum)

    for (i in pixels.indices) {
        val lum = luminances[i]
        if (lum < 0f) {
            pixels[i] = 0x00000000 // Прозрачный фон
        } else {
            val origAlpha = (pixels[i] ushr 24) and 0xFF
            // Сохраняем объем и детали рисунка (глаза кубика Geometry Dash, линии Spotify и т.д.)
            val normalized = (lum - minLum) / lumRange
            val shadeFactor = 0.35f + 0.65f * normalized
            val finalAlpha = min(255, (origAlpha * shadeFactor).toInt())
            pixels[i] = (finalAlpha shl 24) or (targetR shl 16) or (targetG shl 8) or targetB
        }
    }

    val resultBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    resultBitmap.setPixels(pixels, 0, size, 0, 0, size, size)

    val imageBitmap = resultBitmap.asImageBitmap()
    processedIconCache[cacheKey] = imageBitmap
    return imageBitmap
}
