package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import java.util.concurrent.ConcurrentHashMap

/**
 * High-performance, 3 GB RAM friendly textural modifiers.
 * Each modifier renders using a tiny lazily-cached tileable ImageBitmap + ShaderBrush
 * (1-2 GPU draw calls per card, zero per-card point/line list allocations).
 */

private val cremeTileCache = ConcurrentHashMap<Int, ShaderBrush>()
private val brushTileCache = ConcurrentHashMap<Int, ShaderBrush>()
private var velvetTileBrush: ShaderBrush? = null

private fun getCremeTileBrush(speckleColor: Color): ShaderBrush {
    val key = speckleColor.hashCode()
    cremeTileCache[key]?.let { return it }

    val size = 96
    val bitmap = ImageBitmap(size, size)
    val canvas = Canvas(bitmap)
    val paint = Paint().apply { isAntiAlias = true }

    var x = 4f
    var seed = 42
    while (x < size) {
        var y = 4f
        while (y < size) {
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val alpha = (seed % 10) / 175f
            if (alpha > 0.004f) {
                val radius = 0.9f + (seed % 3) * 0.35f
                paint.color = speckleColor.copy(alpha = alpha)
                canvas.drawCircle(
                    center = Offset(x + (seed % 5), y + ((seed / 7) % 5)),
                    radius = radius,
                    paint = paint
                )
            }
            y += 16f
        }
        x += 16f
    }

    val brush = ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))
    if (cremeTileCache.size < 8) {
        cremeTileCache[key] = brush
    }
    return brush
}

private fun getBrushStrokeTile(accentColor: Color): ShaderBrush {
    val key = accentColor.hashCode()
    brushTileCache[key]?.let { return it }

    val size = 128
    val bitmap = ImageBitmap(size, size)
    val canvas = Canvas(bitmap)
    val paint = Paint().apply { isAntiAlias = true }

    var y = 6f
    var seed = 101
    while (y < size) {
        seed = (seed * 1103515245 + 12345) and 0x7fffffff
        val xStart = (seed % 18).toFloat()
        val xEnd = size - (seed % 14).toFloat()
        val strokeAlpha = 0.03f + (seed % 5) * 0.015f
        paint.color = accentColor.copy(alpha = strokeAlpha)
        paint.strokeWidth = 1.4f + (seed % 3) * 0.7f
        canvas.drawLine(
            p1 = Offset(xStart, y),
            p2 = Offset(xEnd, y + ((seed % 7) - 3)),
            paint = paint
        )
        y += 22f
    }

    val brush = ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))
    if (brushTileCache.size < 8) {
        brushTileCache[key] = brush
    }
    return brush
}

private fun getVelvetTileBrush(): ShaderBrush {
    velvetTileBrush?.let { return it }

    val size = 96
    val bitmap = ImageBitmap(size, size)
    val canvas = Canvas(bitmap)
    val paint = Paint().apply {
        isAntiAlias = true
        strokeWidth = 0.8f
    }

    var x = 8f
    var seed = 888
    while (x < size) {
        var y = 8f
        while (y < size) {
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val len = 3f + (seed % 3)
            val alpha = 0.02f + (seed % 4) * 0.01f
            paint.color = Color.White.copy(alpha = alpha)
            canvas.drawLine(
                p1 = Offset(x, y),
                p2 = Offset(x + len, y + len * 0.6f),
                paint = paint
            )
            y += 18f
        }
        x += 18f
    }

    val brush = ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))
    velvetTileBrush = brush
    return brush
}

/**
 * Wall-Textured Light Crème:
 * Soft plaster gradient + cached tileable speckle shader (2 draw calls total).
 */
fun Modifier.wallTexturedCreme(
    baseColor: Color = CremeSurface,
    speckleColor: Color = Color(0xFFDCCDB7)
): Modifier = this
    .background(baseColor)
    .drawWithCache {
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) {
            onDrawBehind {}
        } else {
            val gradient = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.35f),
                    Color(0xFFEBE0CE).copy(alpha = 0.20f)
                ),
                start = Offset.Zero,
                end = Offset(width, height)
            )
            val tileBrush = getCremeTileBrush(speckleColor)
            onDrawBehind {
                drawRect(brush = gradient)
                drawRect(brush = tileBrush)
            }
        }
    }

/**
 * Brush Texture:
 * Cached directional artistic bristle strokes via repeated ShaderBrush (1 draw call).
 */
fun Modifier.brushTextured(
    accentColor: Color = RoyalGold.copy(alpha = 0.09f),
    strokeStep: Float = 22f
): Modifier = this.drawWithCache {
    if (size.width <= 0f || size.height <= 0f) {
        onDrawBehind {}
    } else {
        val tileBrush = getBrushStrokeTile(accentColor)
        onDrawBehind {
            drawRect(brush = tileBrush)
        }
    }
}

/**
 * Royal Fur / Velvet Micro-Texture:
 * Cached plush royal velvet sheen + repeated fiber nap shader (2 draw calls total).
 */
fun Modifier.furVelvetTexture(
    baseColor: Color = RoyalNavy,
    sheenColor: Color = RoyalGold.copy(alpha = 0.12f)
): Modifier = this
    .background(baseColor)
    .drawWithCache {
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) {
            onDrawBehind {}
        } else {
            val radialSheen = Brush.radialGradient(
                colors = listOf(
                    sheenColor,
                    Color.Transparent
                ),
                center = Offset(width * 0.7f, height * 0.3f),
                radius = width.coerceAtLeast(height) * 0.85f
            )
            val tileBrush = getVelvetTileBrush()
            onDrawBehind {
                drawRect(brush = radialSheen)
                drawRect(brush = tileBrush)
            }
        }
    }
