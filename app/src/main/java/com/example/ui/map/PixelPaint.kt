package com.example.ui.map

import android.graphics.Paint

/**
 * Shared nearest-neighbor pixel Paint builders for DS crisp sprite, tile, and bitmap rendering.
 * Keeps anti-aliasing, bitmap filtering, and dithering off for all pixelated geometry/bitmaps.
 */
object PixelPaint {

    fun bitmap(alpha: Int = 255): Paint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
        isDither = false
        this.alpha = alpha
    }

    fun fill(color: Int): Paint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
        isDither = false
        style = Paint.Style.FILL
        this.color = color
    }

    fun stroke(color: Int, widthPx: Float): Paint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
        isDither = false
        style = Paint.Style.STROKE
        strokeWidth = widthPx
        this.color = color
    }
}
