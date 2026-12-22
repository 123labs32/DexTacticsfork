package com.example.domain

/**
 * Pure Kotlin chunked tile coordinate math for viewport-culled map rendering.
 * Splits large regions into fixed 16x16-tile square chunks so peak bitmap memory
 * stays tightly bounded even on Huge (84x60+) worlds and Android 6 devices.
 */
data class ChunkCoord(val cx: Int, val cy: Int)

data class ChunkTileBounds(
    val startX: Int,
    val startY: Int,
    val endX: Int, // exclusive
    val endY: Int  // exclusive
) {
    val tileWidth: Int get() = (endX - startX).coerceAtLeast(0)
    val tileHeight: Int get() = (endY - startY).coerceAtLeast(0)
}

object ChunkGridMath {
    fun chunkCountX(regionWidth: Int, chunkTiles: Int): Int =
        ((regionWidth + chunkTiles - 1) / chunkTiles).coerceAtLeast(1)

    fun chunkCountY(regionHeight: Int, chunkTiles: Int): Int =
        ((regionHeight + chunkTiles - 1) / chunkTiles).coerceAtLeast(1)

    fun chunkBounds(coord: ChunkCoord, regionWidth: Int, regionHeight: Int, chunkTiles: Int): ChunkTileBounds {
        val sx = (coord.cx * chunkTiles).coerceIn(0, regionWidth)
        val sy = (coord.cy * chunkTiles).coerceIn(0, regionHeight)
        val ex = (sx + chunkTiles).coerceIn(sx, regionWidth)
        val ey = (sy + chunkTiles).coerceIn(sy, regionHeight)
        return ChunkTileBounds(sx, sy, ex, ey)
    }

    /**
     * Returns all chunk coordinates intersecting the normalized viewport [0..1],
     * optionally expanded by [prefetchRing] chunks in each direction.
     */
    fun visibleChunks(
        regionWidth: Int,
        regionHeight: Int,
        chunkTiles: Int,
        normLeft: Float,
        normTop: Float,
        normRight: Float,
        normBottom: Float,
        prefetchRing: Int = 1
    ): List<ChunkCoord> {
        val maxCx = chunkCountX(regionWidth, chunkTiles) - 1
        val maxCy = chunkCountY(regionHeight, chunkTiles) - 1

        val tLeft = (normLeft.coerceIn(0f, 1f) * regionWidth).toInt()
        val tTop = (normTop.coerceIn(0f, 1f) * regionHeight).toInt()
        val tRight = ((normRight.coerceIn(0f, 1f) * regionWidth).toInt()).coerceAtLeast(tLeft)
        val tBottom = ((normBottom.coerceIn(0f, 1f) * regionHeight).toInt()).coerceAtLeast(tTop)

        val cx0 = ((tLeft / chunkTiles) - prefetchRing).coerceIn(0, maxCx)
        val cy0 = ((tTop / chunkTiles) - prefetchRing).coerceIn(0, maxCy)
        val cx1 = ((tRight / chunkTiles) + prefetchRing).coerceIn(0, maxCx)
        val cy1 = ((tBottom / chunkTiles) + prefetchRing).coerceIn(0, maxCy)

        val out = ArrayList<ChunkCoord>((cx1 - cx0 + 1) * (cy1 - cy0 + 1))
        for (cy in cy0..cy1) {
            for (cx in cx0..cx1) {
                out.add(ChunkCoord(cx, cy))
            }
        }
        return out
    }
}
